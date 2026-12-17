import AuthenticationServices
import CryptoKit
import FirebaseCore
import FirebaseAppCheck
import FirebaseAuth
import GoogleSignIn
import UIKit
import ComposeApp

/// Firebase Auth + App Check for iOS. Sign in with Apple or Google links the anonymous account, so a seeker
/// who moves between iPhone and Android keeps the same account (Android offers both as well).
final class IosAuth: NSObject, NativeAuth {
    private var appleFlow: AppleSignInFlow?

    func currentUserId() -> String? { Auth.auth().currentUser?.uid }

    func currentProvider() -> String? {
        guard let user = Auth.auth().currentUser else { return nil }
        if user.isAnonymous { return "anonymous" }
        return user.providerData.map(\.providerID).first { $0 == "apple.com" || $0 == "google.com" } ?? "anonymous"
    }

    func currentEmail() -> String? { Auth.auth().currentUser?.email }

    func signInAnonymously(callback: ResultCallback) {
        if let uid = Auth.auth().currentUser?.uid {
            callback.onResult(value: uid, error: nil)
            return
        }
        Auth.auth().signInAnonymously { result, error in
            callback.onResult(value: result?.user.uid, error: result == nil ? (error?.localizedDescription ?? "sign-in failed") : nil)
        }
    }

    func idToken(forceRefresh: Bool, callback: ResultCallback) {
        guard let user = Auth.auth().currentUser else {
            callback.onResult(value: nil, error: "not signed in")
            return
        }
        user.getIDTokenForcingRefresh(forceRefresh) { token, error in
            callback.onResult(value: token, error: token == nil ? (error?.localizedDescription ?? "no token") : nil)
        }
    }

    func appCheckToken(callback: ResultCallback) {
        AppCheck.appCheck().token(forcingRefresh: false) { token, error in
            callback.onResult(value: token?.token, error: token == nil ? (error?.localizedDescription ?? "app check failed") : nil)
        }
    }

    func supportsApple() -> Bool { true }
    // Sign in with Apple stays the first choice (App Store guideline 4.8); Google is for people coming from Android.
    func supportsGoogle() -> Bool { FirebaseApp.app()?.options.clientID != nil }

    func linkGoogle(callback: ResultCallback) {
        guard let clientID = FirebaseApp.app()?.options.clientID else {
            callback.onResult(value: nil, error: "CLIENT_ID missing from GoogleService-Info.plist")
            return
        }
        guard let presenter = Self.topViewController() else {
            callback.onResult(value: nil, error: "no window")
            return
        }
        GIDSignIn.sharedInstance.configuration = GIDConfiguration(clientID: clientID)
        GIDSignIn.sharedInstance.signIn(withPresenting: presenter) { result, error in
            if let error = error as NSError? {
                let cancelled = error.domain == kGIDSignInErrorDomain && error.code == GIDSignInError.canceled.rawValue
                callback.onResult(value: nil, error: cancelled ? "cancelled" : error.localizedDescription)
                return
            }
            guard let user = result?.user, let idToken = user.idToken?.tokenString else {
                callback.onResult(value: nil, error: "No Google ID token")
                return
            }
            Self.linkOrSignIn(
                GoogleAuthProvider.credential(withIDToken: idToken, accessToken: user.accessToken.tokenString),
                callback: callback
            )
        }
    }

    private static func topViewController() -> UIViewController? {
        let root = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap(\.windows)
            .first { $0.isKeyWindow }?.rootViewController
        var top = root
        while let presented = top?.presentedViewController { top = presented }
        return top
    }

    func linkApple(callback: ResultCallback) {
        runAppleFlow(callback: callback) { apple, nonce in
            guard let tokenData = apple.identityToken, let token = String(data: tokenData, encoding: .utf8) else {
                callback.onResult(value: nil, error: "No identity token")
                return
            }
            Self.linkOrSignIn(
                OAuthProvider.appleCredential(withIDToken: token, rawNonce: nonce, fullName: apple.fullName),
                callback: callback
            )
        }
    }

    /// App Store 5.1.1(v): deleting the account must revoke Sign in with Apple. Apple only hands out
    /// the authorization code Firebase needs at sign-in, so ask once more, then revoke while still signed in.
    func revokeAppleAccess(callback: ResultCallback) {
        runAppleFlow(callback: callback) { apple, _ in
            guard let codeData = apple.authorizationCode, let code = String(data: codeData, encoding: .utf8) else {
                callback.onResult(value: nil, error: "No authorization code")
                return
            }
            Auth.auth().revokeToken(withAuthorizationCode: code) { error in
                callback.onResult(value: error == nil ? "ok" : nil, error: error?.localizedDescription)
            }
        }
    }

    private func runAppleFlow(
        callback: ResultCallback,
        onSuccess: @escaping (ASAuthorizationAppleIDCredential, String) -> Void
    ) {
        let flow = AppleSignInFlow { [weak self] result in
            self?.appleFlow = nil
            switch result {
            case .failure(let error):
                let cancelled = (error as? ASAuthorizationError)?.code == .canceled
                callback.onResult(value: nil, error: cancelled ? "cancelled" : error.localizedDescription)
            case .success(let (credential, nonce)):
                onSuccess(credential, nonce)
            }
        }
        appleFlow = flow
        flow.start()
    }

    /// Keeps the anonymous user's data by linking; if this Apple ID or Google account is already a user, switch to it.
    private static func linkOrSignIn(_ credential: AuthCredential, callback: ResultCallback) {
        let finish: (AuthDataResult?, Error?) -> Void = { result, error in
            callback.onResult(value: result?.user.uid, error: result == nil ? (error?.localizedDescription ?? "sign-in failed") : nil)
        }
        guard let user = Auth.auth().currentUser, user.isAnonymous else {
            Auth.auth().signIn(with: credential, completion: finish)
            return
        }
        user.link(with: credential) { result, error in
            if let nsError = error as NSError?, nsError.code == AuthErrorCode.credentialAlreadyInUse.rawValue {
                let updated = nsError.userInfo[AuthErrorUserInfoUpdatedCredentialKey] as? AuthCredential ?? credential
                Auth.auth().signIn(with: updated, completion: finish)
            } else {
                finish(result, error)
            }
        }
    }

    func signOut() {
        GIDSignIn.sharedInstance.signOut()
        try? Auth.auth().signOut()
    }

    func deviceId() -> String { UIDevice.current.identifierForVendor?.uuidString ?? "unknown-ios" }

    func appVersion() -> String {
        Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "1.0"
    }
}

/// One Sign in with Apple request; succeeds with Apple's credential and the raw nonce Firebase needs.
private final class AppleSignInFlow: NSObject, ASAuthorizationControllerDelegate, ASAuthorizationControllerPresentationContextProviding {
    private let completion: (Result<(ASAuthorizationAppleIDCredential, String), Error>) -> Void
    private let nonce = AppleSignInFlow.randomNonce()

    init(completion: @escaping (Result<(ASAuthorizationAppleIDCredential, String), Error>) -> Void) {
        self.completion = completion
    }

    func start() {
        let request = ASAuthorizationAppleIDProvider().createRequest()
        request.requestedScopes = [.email]
        request.nonce = SHA256.hash(data: Data(nonce.utf8)).map { String(format: "%02x", $0) }.joined()
        let controller = ASAuthorizationController(authorizationRequests: [request])
        controller.delegate = self
        controller.presentationContextProvider = self
        controller.performRequests()
    }

    func authorizationController(controller: ASAuthorizationController, didCompleteWithAuthorization authorization: ASAuthorization) {
        guard let apple = authorization.credential as? ASAuthorizationAppleIDCredential else {
            completion(.failure(NSError(domain: "AppleSignIn", code: 1, userInfo: [NSLocalizedDescriptionKey: "No Apple ID credential"])))
            return
        }
        completion(.success((apple, nonce)))
    }

    func authorizationController(controller: ASAuthorizationController, didCompleteWithError error: Error) {
        completion(.failure(error))
    }

    func presentationAnchor(for controller: ASAuthorizationController) -> ASPresentationAnchor {
        UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap(\.windows)
            .first { $0.isKeyWindow } ?? ASPresentationAnchor()
    }

    private static func randomNonce(length: Int = 32) -> String {
        let charset = Array("0123456789ABCDEFGHIJKLMNOPQRSTUVXYZabcdefghijklmnopqrstuvwxyz-._")
        var generator = SystemRandomNumberGenerator()
        return String((0..<length).map { _ in charset[Int(generator.next() % UInt64(charset.count))] })
    }
}

/// App Attest on real devices (iOS 14+), DeviceCheck before that; debug provider in debug builds.
final class IchingAppCheckFactory: NSObject, AppCheckProviderFactory {
    func createProvider(with app: FirebaseApp) -> AppCheckProvider? {
        #if DEBUG
        // One registered token for every Debug run (APPCHECK_DEBUG_TOKEN in Secrets.xcconfig). The SDK keeps its
        // own token under this defaults key and reuses it; setting the env var from code comes too late (the SDK
        // reads a copy of the environment). Empty = the SDK makes a random token, as before.
        let token = (Bundle.main.object(forInfoDictionaryKey: "AppCheckDebugToken") as? String) ?? ""
        if !token.isEmpty, !token.hasPrefix("$(") {
            UserDefaults.standard.set(token, forKey: "GACAppCheckDebugToken")
        }
        return AppCheckDebugProvider(app: app)
        #else
        if #available(iOS 14.0, *) {
            return AppAttestProvider(app: app)
        }
        return DeviceCheckProvider(app: app)
        #endif
    }
}
