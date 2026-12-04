package com.calm.launcher.domain.usecase

import com.calm.launcher.domain.model.SettingsShortcut

/** Real Android settings intents (strings match android.provider.Settings.ACTION_*). */
object SettingsShortcuts {
    val all: List<SettingsShortcut> = listOf(
        s("wifi", "Wi-Fi", "wifi wireless network internet", "android.settings.WIFI_SETTINGS"),
        s("bluetooth", "Bluetooth", "pair devices headphones", "android.settings.BLUETOOTH_SETTINGS"),
        s("airplane", "Airplane mode", "flight offline", "android.settings.AIRPLANE_MODE_SETTINGS"),
        s("mobile", "Mobile network", "cellular data sim roaming", "android.settings.DATA_ROAMING_SETTINGS"),
        s("display", "Display", "brightness screen dark mode font size", "android.settings.DISPLAY_SETTINGS"),
        s("sound", "Sound", "volume ringtone vibration", "android.settings.SOUND_SETTINGS"),
        s("battery", "Battery saver", "power battery", "android.settings.BATTERY_SAVER_SETTINGS"),
        s("storage", "Storage", "space memory files", "android.settings.INTERNAL_STORAGE_SETTINGS"),
        s("apps", "Apps", "applications permissions manage", "android.settings.APPLICATION_SETTINGS"),
        s("location", "Location", "gps position", "android.settings.LOCATION_SOURCE_SETTINGS"),
        s("security", "Security", "lock screen password fingerprint", "android.settings.SECURITY_SETTINGS"),
        s("privacy", "Privacy", "permissions data", "android.settings.PRIVACY_SETTINGS"),
        s("accessibility", "Accessibility", "talkback magnification", "android.settings.ACCESSIBILITY_SETTINGS"),
        s("date", "Date & time", "clock timezone", "android.settings.DATE_SETTINGS"),
        s("language", "Language", "locale region", "android.settings.LOCALE_SETTINGS"),
        s("nfc", "NFC", "tap pay contactless", "android.settings.NFC_SETTINGS"),
        s("keyboard", "Keyboard", "input method typing", "android.settings.INPUT_METHOD_SETTINGS"),
        s("home", "Default home app", "launcher", "android.settings.HOME_SETTINGS"),
        s("cast", "Cast", "screen mirror", "android.settings.CAST_SETTINGS"),
        s("notif_access", "Notification access", "notification listener", "android.settings.NOTIFICATION_LISTENER_SETTINGS"),
        s("settings", "Settings", "system preferences", "android.settings.SETTINGS"),
    )

    private fun s(id: String, title: String, keywords: String, action: String) =
        SettingsShortcut(id, title, keywords, action)
}
