import SwiftUI
import UIKit

// Back: docs/decisions/2026-12-22-bottom-bar-back-and-tab-stacks.md

private struct HomeTabResetKey: EnvironmentKey {
    static let defaultValue = 0
}

extension EnvironmentValues {
    var homeTabReset: Int {
        get { self[HomeTabResetKey.self] }
        set { self[HomeTabResetKey.self] = newValue }
    }
}

struct TabBarReselectHook: UIViewRepresentable {
    var onReselect: () -> Void

    func makeCoordinator() -> Coordinator {
        Coordinator()
    }

    func makeUIView(context: Context) -> UIView {
        let view = UIView()
        view.isUserInteractionEnabled = false
        view.backgroundColor = .clear
        return view
    }

    func updateUIView(_ uiView: UIView, context: Context) {
        context.coordinator.onReselect = onReselect
        DispatchQueue.main.async {
            context.coordinator.attach(from: uiView)
        }
    }

    final class Coordinator: NSObject, UIGestureRecognizerDelegate {
        var onReselect: () -> Void = {}
        private weak var tabBar: UITabBar?
        private weak var selectedBeforeTap: UITabBarItem?

        func attach(from view: UIView) {
            guard let tabBar = view.nearestTabBar() else { return }
            if self.tabBar === tabBar {
                return
            }
            self.tabBar = tabBar
            let tap = UITapGestureRecognizer(target: self, action: #selector(tapped(_:)))
            tap.cancelsTouchesInView = false
            tap.delegate = self
            tabBar.addGestureRecognizer(tap)
        }

        func gestureRecognizer(
            _ gestureRecognizer: UIGestureRecognizer,
            shouldReceive touch: UITouch,
        ) -> Bool {
            selectedBeforeTap = tabBar?.selectedItem
            return true
        }

        @objc
        private func tapped(_ gesture: UITapGestureRecognizer) {
            guard let tabBar, let items = tabBar.items, let selectedBeforeTap else {
                return
            }
            let location = gesture.location(in: tabBar)
            let width = tabBar.bounds.width / CGFloat(max(items.count, 1))
            let index = min(max(Int(location.x / width), 0), items.count - 1)
            guard items[index] == selectedBeforeTap else { return }
            onReselect()
        }

        func gestureRecognizer(
            _ gestureRecognizer: UIGestureRecognizer,
            shouldRecognizeSimultaneouslyWith otherGestureRecognizer: UIGestureRecognizer,
        ) -> Bool {
            true
        }
    }
}

private extension UIView {
    func nearestTabBar() -> UITabBar? {
        var responder: UIResponder? = self
        while let current = responder {
            if let controller = current as? UITabBarController {
                return controller.tabBar
            }
            responder = current.next
        }
        return window?.rootViewController?.findTabBar()
    }
}

private extension UIViewController {
    func findTabBar() -> UITabBar? {
        if let tab = self as? UITabBarController {
            return tab.tabBar
        }
        for child in children {
            if let tabBar = child.findTabBar() {
                return tabBar
            }
        }
        return presentedViewController?.findTabBar()
    }
}
