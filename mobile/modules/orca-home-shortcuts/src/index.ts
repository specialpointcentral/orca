import { requireOptionalNativeModule, type NativeModule } from 'expo-modules-core'

type ShortcutTab = 'activity' | 'agents' | 'bots'

declare class OrcaHomeShortcutsModule extends NativeModule<{ onShortcut: () => void }> {
  publish(labels: Record<ShortcutTab, string>): Promise<void>
  takeShortcut(): Promise<ShortcutTab | null>
}

export const OrcaHomeShortcuts =
  requireOptionalNativeModule<OrcaHomeShortcutsModule>('OrcaHomeShortcuts')
