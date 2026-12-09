import StoreKit
import UIKit
import ComposeApp

/// The App Store's own rating sheet. iOS shows it at most three times a year and never says whether it showed.
final class IosReview: NSObject, NativeReview {
    func requestReview(callback: ResultCallback) {
        DispatchQueue.main.async {
            let scene = UIApplication.shared.connectedScenes
                .compactMap { $0 as? UIWindowScene }
                .first { $0.activationState == .foregroundActive }
            guard let scene else {
                callback.onResult(value: nil, error: "no active window scene")
                return
            }
            if #available(iOS 16.0, *) {
                AppStore.requestReview(in: scene)
            } else {
                SKStoreReviewController.requestReview(in: scene)
            }
            callback.onResult(value: "ok", error: nil)
        }
    }

    /// The App Store page, best first: the review form, then the web page that "Share the app" sends.
    /// APP_STORE_ID in Config.xcconfig is App Store Connect → App Information → Apple ID. Empty hides both rows.
    /// Compose's openUri on iOS never fails, so the shared fallback never reaches the web page: the review
    /// form is only offered where the App Store app can take it (the Simulator has none).
    func storeUrls() -> [String] {
        let id = (Bundle.main.object(forInfoDictionaryKey: "AppStoreId") as? String) ?? ""
        guard !id.isEmpty, !id.hasPrefix("$("), id.allSatisfy(\.isNumber) else { return [] }
        let web = "https://apps.apple.com/app/id\(id)"
        let review = "itms-apps://apps.apple.com/app/id\(id)?action=write-review"
        guard let url = URL(string: review), UIApplication.shared.canOpenURL(url) else { return [web] }
        return [review, web]
    }

    func platform() -> String { "ios" }
}
