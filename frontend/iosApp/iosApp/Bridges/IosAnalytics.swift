import FirebaseAnalytics
import FirebaseCrashlytics
import Foundation
import ComposeApp

/// Firebase Analytics events and user properties; errors go to Crashlytics.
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
