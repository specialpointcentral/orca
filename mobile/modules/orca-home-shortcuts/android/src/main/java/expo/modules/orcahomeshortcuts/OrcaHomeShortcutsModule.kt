package expo.modules.orcahomeshortcuts

import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Build
import expo.modules.kotlin.functions.Queues
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition

private const val PREFIX = "orca.home."
private val shortcuts = listOf(
  "activity" to R.drawable.orca_shortcut_activity,
  "agents" to R.drawable.orca_shortcut_threads,
  "bots" to R.drawable.orca_shortcut_bots
)

private fun shortcutTab(intent: Intent): String? =
  shortcuts.firstOrNull { intent.action == PREFIX + it.first }?.first

class OrcaHomeShortcutsModule : Module() {
  override fun definition() = ModuleDefinition {
    Name("OrcaHomeShortcuts")
    Events("onShortcut")

    OnNewIntent { intent ->
      if (shortcutTab(intent) != null) sendEvent("onShortcut")
    }

    // Android can recreate the activity while the JS runtime stays alive.
    OnActivityEntersForeground {
      if (appContext.currentActivity?.intent?.let(::shortcutTab) != null) sendEvent("onShortcut")
    }

    // android-launch-link keeps the latest intent on MainActivity even before JS starts.
    AsyncFunction("takeShortcut") {
      val intent = appContext.currentActivity?.intent ?: return@AsyncFunction null
      val tab = shortcutTab(intent) ?: return@AsyncFunction null
      intent.action = Intent.ACTION_MAIN
      tab
    }.runOnQueue(Queues.MAIN)

    AsyncFunction("publish") { labels: Map<String, String> ->
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@AsyncFunction
      val context = appContext.reactContext ?: return@AsyncFunction
      val manager = context.getSystemService(ShortcutManager::class.java) ?: return@AsyncFunction
      val activity = context.packageManager.getLaunchIntentForPackage(context.packageName)?.component
        ?: return@AsyncFunction
      val existing = manager.dynamicShortcuts.associateBy { it.id }
      val items = shortcuts.take(manager.maxShortcutCountPerActivity).mapIndexedNotNull { rank, (tab, icon) ->
        val label = labels[tab] ?: return@mapIndexedNotNull null
        val id = PREFIX + tab
        if (existing[id]?.shortLabel?.toString() == label && existing[id]?.rank == rank) {
          return@mapIndexedNotNull null
        }
        ShortcutInfo.Builder(context, id)
          .setRank(rank)
          .setShortLabel(label)
          .setIcon(Icon.createWithResource(context, icon))
          .setIntent(Intent(id).setComponent(activity).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
          .build()
      }
      if (items.isNotEmpty()) manager.addDynamicShortcuts(items)
    }
  }
}
