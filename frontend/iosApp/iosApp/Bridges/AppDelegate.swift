import FirebaseAnalytics
import UIKit
import UserNotifications
import ComposeApp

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
        let info = response.notification.request.content.userInfo
        let type = info["type"] as? String
        if type == "wish" {
            Analytics.logEvent("push_open", parameters: ["type": "wish"])
            if let id = (info["journalId"] as? NSNumber)?.int64Value, id > 0 {
                PendingNavigation.shared.requestWish(journalId: id)
            }
        } else if type == "campaign" {
            Analytics.logEvent("push_open", parameters: ["type": "campaign"])
            PendingNavigation.shared.requestYear()
        } else if type == "daily" {
            Analytics.logEvent("push_open", parameters: nil)
            PendingNavigation.shared.requestDaily()
        }
        completionHandler()
    }
}
