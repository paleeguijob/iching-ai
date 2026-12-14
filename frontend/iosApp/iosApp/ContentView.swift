import UIKit
import SwiftUI
import ComposeApp

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

/// A clear view over the whole window that tells the shared code where the screen folds and where the side bar is.
/// UIKit tracks both reads, so it calls back by itself when the phone folds, unfolds or turns.
private final class PostureView: UIView {
    /// The width of the side strip the app draws its buttons in (`STRIP_WIDTH` in WindowLayout.kt).
    private static let stripWidth: CGFloat = 84

    override init(frame: CGRect) {
        super.init(frame: frame)
        isUserInteractionEnabled = false
        if #available(iOS 27.1, *) {
            registerForTraitChanges(UITraitCollection.systemTraitsAffectingVerticalBarEdge) { (view: PostureView, _: UITraitCollection) in
                view.report()
            }
        }
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) { fatalError("not used from a storyboard") }

    override func updateConstraints() {
        super.updateConstraints()
        if #available(iOS 27.1, *) { report() }
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        if #available(iOS 27.1, *) { report() }
    }

    @available(iOS 27.1, *)
    private func report() {
        let rightToLeft = effectiveUserInterfaceLayoutDirection == .rightToLeft
        var edge: String?
        switch traitCollection.verticalBarEdge {
        case .leading: edge = rightToLeft ? "right" : "left"
        case .trailing: edge = rightToLeft ? "left" : "right"
        default: edge = nil
        }
        // Where the strip is free of the clock and the camera.
        var barTop: CGFloat = 0
        if let edge {
            let side: UIRectEdge = edge == "left" ? .left : .right
            barTop = edgeInsets(for: .bar(onEdge: side, extent: Self.stripWidth)).top
        }
        guard let region = reservedRegions(kind: .division, options: .includeInactive).first else {
            PostureBridge.shared.updateWithoutFold(barEdge: edge, barTop: Double(barTop))
            return
        }
        // The region comes with room to breathe on each side; the app keeps its own distance from the bare fold.
        let fold = region.frame.inset(by: region.margins)
        let vertical = region.frame.height > region.frame.width
        PostureBridge.shared.update(
            foldVertical: vertical,
            foldStart: Double(vertical ? fold.minX : fold.minY),
            foldEnd: Double(vertical ? fold.maxX : fold.maxY),
            halfOpen: region.isActive,
            barEdge: edge,
            barTop: Double(barTop)
        )
    }
}

private struct PostureReader: UIViewRepresentable {
    func makeUIView(context: Context) -> PostureView { PostureView() }

    func updateUIView(_ uiView: PostureView, context: Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
            .overlay(PostureReader().ignoresSafeArea().allowsHitTesting(false).accessibilityHidden(true))
    }
}
