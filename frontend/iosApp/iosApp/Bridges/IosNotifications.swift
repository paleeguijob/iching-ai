import FirebaseMessaging
import UIKit
import UserNotifications
import ComposeApp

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

    /// A local notification for one wish at its reminder time, under "wish-{readingId}" so a new time replaces it.
    /// Local notifications need no APNs, only the permission.
    func scheduleWishReminder(readingId: String, journalId: Int64, atMillis: Int64, title: String, body: String) {
        let content = UNMutableNotificationContent()
        content.title = title
        content.body = body
        content.sound = .default
        content.userInfo = ["type": "wish", "journalId": NSNumber(value: journalId)]
        let date = Date(timeIntervalSince1970: TimeInterval(atMillis) / 1000)
        let parts = Calendar.current.dateComponents([.year, .month, .day, .hour, .minute], from: date)
        let trigger = UNCalendarNotificationTrigger(dateMatching: parts, repeats: false)
        let request = UNNotificationRequest(identifier: "wish-\(readingId)", content: content, trigger: trigger)
        UNUserNotificationCenter.current().add(request) { error in
            if let error { NSLog("IosNotifications: wish reminder failed: %@", error.localizedDescription) }
        }
    }

    func cancelWishReminder(readingId: String) {
        let id = "wish-\(readingId)"
        UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: [id])
        UNUserNotificationCenter.current().removeDeliveredNotifications(withIdentifiers: [id])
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
