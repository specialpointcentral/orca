import ExpoModulesCore
import UIKit

private let shortcuts = [
  ("activity", "bell"),
  ("agents", "bubble.left.and.bubble.right"),
  ("bots", "face.smiling")
]
private let shortcutReady = Notification.Name("OrcaHomeShortcutReady")

// UIKit can deliver the shortcut before the React root exists. Read and clear it on the main queue.
private var pendingTab: String?

public class OrcaHomeShortcutsSubscriber: ExpoAppDelegateSubscriber {
  public func application(
    _ application: UIApplication,
    performActionFor shortcutItem: UIApplicationShortcutItem,
    completionHandler: @escaping (Bool) -> Void
  ) {
    guard let (tab, _) = shortcuts.first(where: { shortcutItem.type == "orca.home." + $0.0 }) else {
      completionHandler(false)
      return
    }
    pendingTab = tab
    NotificationCenter.default.post(name: shortcutReady, object: nil)
    completionHandler(true)
  }
}

public class OrcaHomeShortcutsModule: Module {
  private var observer: NSObjectProtocol?

  public func definition() -> ModuleDefinition {
    Name("OrcaHomeShortcuts")
    Events("onShortcut")

    OnCreate {
      observer = NotificationCenter.default.addObserver(
        forName: shortcutReady, object: nil, queue: .main
      ) { [weak self] _ in self?.sendEvent("onShortcut") }
    }

    OnDestroy {
      if let observer {
        NotificationCenter.default.removeObserver(observer)
      }
    }

    AsyncFunction("takeShortcut") { () -> String? in
      defer { pendingTab = nil }
      return pendingTab
    }.runOnQueue(.main)

    AsyncFunction("publish") { (labels: [String: String]) in
      UIApplication.shared.shortcutItems = shortcuts.compactMap { tab, symbol in
        guard let label = labels[tab] else { return nil }
        return UIApplicationShortcutItem(
          type: "orca.home." + tab,
          localizedTitle: label,
          localizedSubtitle: nil,
          icon: UIApplicationShortcutIcon(systemImageName: symbol),
          userInfo: nil
        )
      }
    }.runOnQueue(.main)
  }
}
