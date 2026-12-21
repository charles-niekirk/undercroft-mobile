import ComposeApp
import SwiftUI

/// The native tab bar (Liquid Glass on iOS 26 and later). Each tab hosts its own Compose
/// root, and the selection stays in step with the shared Kotlin `TabRouter`.
struct RootTabView: View {
    @StateObject private var router = TabSelection(router: IosEntryPoint.shared.tabRouter)

    var body: some View {
        TabView(selection: $router.selection) {
            Tab("Search", systemImage: "magnifyingglass", value: AppTab.search) {
                ComposeTab(makeController: IosEntryPoint.shared.searchTabViewController)
                    .ignoresSafeArea()
            }
            Tab("Saved", systemImage: "bookmark", value: AppTab.saved) {
                ComposeTab(makeController: IosEntryPoint.shared.savedTabViewController)
                    .ignoresSafeArea()
            }
            Tab("Settings", systemImage: "gearshape", value: AppTab.settings) {
                ComposeTab(makeController: IosEntryPoint.shared.settingsTabViewController)
                    .ignoresSafeArea()
            }
        }
    }
}

/// Mirrors `TabRouter.selected` for SwiftUI, and reports the user's taps back to it.
@MainActor
final class TabSelection: ObservableObject {
    private let router: TabRouter
    // Written once in init, read in deinit. Cancelling a coroutine scope is thread-safe.
    nonisolated(unsafe) private var subscription: TabRouterSubscription?

    @Published var selection: AppTab {
        didSet {
            if selection != oldValue { router.select(tab: selection) }
        }
    }

    init(router: TabRouter) {
        self.router = router
        selection = router.current
        subscription = router.observe { [weak self] tab in
            guard let self, self.selection != tab else { return }
            self.selection = tab
        }
    }

    deinit {
        subscription?.cancel()
    }
}

/// Hosts one tab's `ComposeUIViewController`.
struct ComposeTab: UIViewControllerRepresentable {
    let makeController: () -> UIViewController

    func makeUIViewController(context: Context) -> UIViewController {
        makeController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
