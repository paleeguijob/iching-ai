import FirebaseAppCheck
import FirebaseCore
import GoogleSignIn
import RevenueCat
import SwiftUI
import ComposeApp

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate

    init() {
        // App Check must be set up before FirebaseApp.configure().
        AppCheck.setAppCheckProviderFactory(IchingAppCheckFactory())
        FirebaseApp.configure()

        let revenueCatKey = Self.revenueCatKey()
        let hasRevenueCat = !revenueCatKey.isEmpty
        if hasRevenueCat {
            Purchases.configure(withAPIKey: revenueCatKey)
        }

        let bridges = NativeBridges(
            auth: IosAuth(),
            purchases: IosPurchases(configured: hasRevenueCat),
            ads: IosAds.shared,
            analytics: IosAnalytics(),
            notifications: IosNotifications.shared,
            review: IosReview()
        )
        MainViewControllerKt.doInitKoin(bridges: bridges)
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .onAppear { IosAds.shared.gatherConsentAndStart() }
                .onOpenURL { GIDSignIn.sharedInstance.handle($0) }
        }
    }

    /// Debug builds prefer RevenueCat's Test Store key; Release never carries one (Info.plist leaves it empty).
    private static func revenueCatKey() -> String {
        func value(_ key: String) -> String {
            let raw = (Bundle.main.object(forInfoDictionaryKey: key) as? String) ?? ""
            return raw.hasPrefix("$(") ? "" : raw
        }
        #if DEBUG
        let testKey = value("RevenueCatTestAPIKey")
        if !testKey.isEmpty { return testKey }
        #endif
        return value("RevenueCatAPIKey")
    }
}
