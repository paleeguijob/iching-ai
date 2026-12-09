import AppTrackingTransparency
import FirebaseAnalytics
import FirebaseCrashlytics
import FirebaseMessaging
import GoogleMobileAds
import UIKit
import UserMessagingPlatform
import UserNotifications
import ComposeApp

/// AdMob rewarded ads (Google Mobile Ads SDK 12 Swift names). Order before any ad request:
/// UMP consent form (EEA/UK only) → App Tracking Transparency prompt → start the SDK.
final class IosAds: NSObject, NativeAds, FullScreenContentDelegate {
    static let shared = IosAds()

    private var ad: RewardedAd?
    private var loading = false
    private var started = false
    private var pending: ResultCallback?
    private var earned = false

    private var adUnitId: String {
        (Bundle.main.object(forInfoDictionaryKey: "AdMobRewardedUnitId") as? String) ?? ""
    }

    /// Call once the first screen is visible.
    func gatherConsentAndStart() {
        ConsentInformation.shared.requestConsentInfoUpdate(with: RequestParameters()) { [weak self] _ in
            ConsentForm.loadAndPresentIfRequired(from: nil) { _ in
                self?.requestTrackingThenStart()
            }
        }
    }

    private func requestTrackingThenStart() {
        guard ConsentInformation.shared.canRequestAds else { return }
        if #available(iOS 14.5, *) {
            ATTrackingManager.requestTrackingAuthorization { [weak self] _ in
                DispatchQueue.main.async { self?.start() }
            }
        } else {
            start()
        }
    }

    private func start() {
        guard !started else { return }
        started = true
        MobileAds.shared.start { [weak self] _ in self?.preload() }
    }

    func preload() {
        DispatchQueue.main.async { [self] in
            guard started, ad == nil, !loading, !adUnitId.isEmpty else { return }
            loading = true
            RewardedAd.load(with: adUnitId, request: Request()) { [weak self] loaded, _ in
                self?.loading = false
                self?.ad = loaded
                self?.ad?.fullScreenContentDelegate = self
            }
        }
    }

    func showRewarded(callback: ResultCallback) {
        DispatchQueue.main.async { [self] in
            guard let ad, let root = Self.topViewController() else {
                preload()
                callback.onResult(value: nil, error: "no ad loaded")
                return
            }
            self.ad = nil
            earned = false
            pending = callback
            ad.present(from: root) { [weak self] in self?.earned = true }
        }
    }

    func adDidDismissFullScreenContent(_ ad: FullScreenPresentingAd) {
        pending?.onResult(value: earned ? "rewarded" : "dismissed", error: nil)
        pending = nil
        preload()
    }

    func ad(_ ad: FullScreenPresentingAd, didFailToPresentFullScreenContentWithError error: Error) {
        pending?.onResult(value: nil, error: error.localizedDescription)
        pending = nil
        preload()
    }

    private static func topViewController() -> UIViewController? {
        let window = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap(\.windows)
            .first { $0.isKeyWindow }
        var top = window?.rootViewController
        while let presented = top?.presentedViewController { top = presented }
        return top
    }
}

final class IosAnalytics: NSObject, NativeAnalytics {
    func logEvent(name: String, params: [String: String]) {
        Analytics.logEvent(name, parameters: params.mapValues { String($0.prefix(100)) })
    }

    func setUserId(uid: String?) {
        Analytics.setUserID(uid)
        Crashlytics.crashlytics().setUserID(uid ?? "")
    }

    func setUserProperty(name: String, value: String) {
        Analytics.setUserProperty(value, forName: name)
    }

    func recordError(message: String) {
        Crashlytics.crashlytics().record(error: NSError(domain: "IChing", code: 0, userInfo: [NSLocalizedDescriptionKey: message]))
    }
}

/// The daily push through Firebase Cloud Messaging topics, as on Android (topics are in DailyTopic.kt).
/// Delivery needs the APNs key uploaded in Firebase (docs/RELEASE.md section 9); without it the topic
/// calls still answer, so the switch works, but nothing arrives.
final class IosNotifications: NSObject, NativeNotifications {
    static let shared = IosNotifications()

    /// iOS only answers asynchronously; kept fresh at launch, on return to the app and after asking.
    private var authorized = false
    /// Topic calls waiting for iOS to hand over the APNs token (FCM refuses them until then).
    private var apnsWaiters: [(String?) -> Void] = []

    private override init() {
        super.init()
        refreshPermission()
        NotificationCenter.default.addObserver(
            forName: UIApplication.didBecomeActiveNotification, object: nil, queue: .main
        ) { [weak self] _ in self?.refreshPermission() }
    }

    func refreshPermission() {
        UNUserNotificationCenter.current().getNotificationSettings { settings in
            let granted = [.authorized, .provisional, .ephemeral].contains(settings.authorizationStatus)
            DispatchQueue.main.async {
                self.authorized = granted
                // The APNs token changes rarely, but iOS wants it asked for on every launch.
                if granted { UIApplication.shared.registerForRemoteNotifications() }
            }
        }
    }

    func apnsTokenArrived(_ token: Data) {
        Messaging.messaging().apnsToken = token
        flushApnsWaiters(error: nil)
    }

    func apnsTokenFailed(_ error: Error) {
        NSLog("IosNotifications: APNs registration failed: %@", error.localizedDescription)
        flushApnsWaiters(error: error.localizedDescription)
    }

    private func flushApnsWaiters(error: String?) {
        let waiters = apnsWaiters
        apnsWaiters = []
        waiters.forEach { $0(error) }
    }

    private func whenApnsReady(_ run: @escaping (String?) -> Void) {
        if Messaging.messaging().apnsToken != nil {
            run(nil)
            return
        }
        apnsWaiters.append(run)
        UIApplication.shared.registerForRemoteNotifications()
    }

    func isSupported() -> Bool { true }

    func permissionGranted() -> Bool { authorized }

    func requestPermission(callback: ResultCallback) {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge]) { granted, _ in
            DispatchQueue.main.async {
                self.authorized = granted
                if granted { UIApplication.shared.registerForRemoteNotifications() }
                callback.onResult(value: granted ? "granted" : "denied", error: nil)
            }
        }
    }

    func setDailySubscribed(enabled: Bool, topic: String, otherTopic: String, callback: ResultCallback) {
        let messaging = Messaging.messaging()
        // Auto-init is off in Info.plist so nobody gets an FCM token before opting in.
        if enabled { messaging.isAutoInitEnabled = true }

        // Never leave the switch spinning: iOS may never hand over an APNs token (no network, no APNs entitlement).
        var done = false
        let finish: (String?) -> Void = { error in
            DispatchQueue.main.async {
                guard !done else { return }
                done = true
                callback.onResult(value: error == nil ? "ok" : nil, error: error)
            }
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + 20) { finish("FCM topic change timed out") }

        // Nothing was ever subscribed on a device that never allowed notifications.
        if !enabled && !authorized && messaging.apnsToken == nil {
            finish(nil)
            return
        }
        whenApnsReady { error in
            if let error {
                finish(error)
                return
            }
            Self.changeTopics(messaging, enabled: enabled, topic: topic, otherTopic: otherTopic, finish: finish)
        }
    }

    private static func changeTopics(
        _ messaging: Messaging, enabled: Bool, topic: String, otherTopic: String, finish: @escaping (String?) -> Void
    ) {
        // Always leave the other language's topic; when switching off, leave both.
        let group = DispatchGroup()
        var firstError: Error?
        group.enter()
        let first: (Error?) -> Void = { error in
            if firstError == nil { firstError = error }
            group.leave()
        }
        if enabled { messaging.subscribe(toTopic: topic, completion: first) } else { messaging.unsubscribe(fromTopic: topic, completion: first) }
        group.enter()
        messaging.unsubscribe(fromTopic: otherTopic) { error in
            if firstError == nil { firstError = error }
            group.leave()
        }
        group.notify(queue: .main) { finish(firstError.map { $0.localizedDescription }) }
    }

    func openSystemSettings() {
        let raw: String
        if #available(iOS 16.0, *) {
            raw = UIApplication.openNotificationSettingsURLString
        } else {
            raw = UIApplication.openSettingsURLString
        }
        if let url = URL(string: raw) { UIApplication.shared.open(url) }
    }
}

/// Hands the APNs token to FCM and opens the right screen when a push is tapped (MainActivity.openFromPush on Android).
final class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        return true
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        IosNotifications.shared.apnsTokenArrived(deviceToken)
    }

    func application(_ application: UIApplication, didFailToRegisterForRemoteNotificationsWithError error: Error) {
        IosNotifications.shared.apnsTokenFailed(error)
    }

    /// The daily card is worth seeing even with the app open.
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .list, .sound])
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        let type = response.notification.request.content.userInfo["type"] as? String
        if type == "campaign" {
            Analytics.logEvent("push_open", parameters: ["type": "campaign"])
            PendingNavigation.shared.requestYear()
        } else if type == "daily" {
            Analytics.logEvent("push_open", parameters: nil)
            PendingNavigation.shared.requestDaily()
        }
        completionHandler()
    }
}
