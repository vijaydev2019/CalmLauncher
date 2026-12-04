# Calm Launcher

A minimalist, fast, privacy-first Android launcher (Niagara-style home, Smart-Launcher-style drawer, offline fuzzy search).
Kotlin · Jetpack Compose · Hilt · Room · DataStore · Coroutines/Flow. minSdk 26, target/compile 35.

## Build with GitHub (no local Android Studio needed)
1. Create a repo, push this folder to `main`.
2. Open **Actions → Android build**. When it finishes, download the artifacts:
   - `calm-debug-apk` – installs as `com.calm.launcher.debug`
   - `calm-release-apk` – optimised (R8) build, `com.calm.launcher`
   - `unit-test-reports`
3. Install the APK, press Home, choose **Calm → Always** (or Settings → Set as default launcher).

### Stable signing (recommended)
Without it, every CI run gets a different debug key, so you must uninstall before installing the next build.
```
keytool -genkey -v -keystore calm.jks -alias calm -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 calm.jks        # macOS: base64 -i calm.jks
```
Add repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Never commit the `.jks`.

## What it contains
- **Home:** pinned / frequent / recent apps, clock, widgets, notification previews, drag-to-reorder pinned editor, first-run pins of your real default dialer/SMS/camera/browser.
- **Drawer:** chips (list or grid), expandable sections, alphabetical with fast-scroll rail; recent; counts; multi-category apps; custom categories (create, rename, icon, color, reorder, delete, restore defaults); hidden apps.
- **Search:** apps (fuzzy, abbreviations, typos), system settings, contacts (opt-in runtime permission), optional web via your browser, history.
- **Notifications (opt-in):** previews, unread dots, expand, dismiss, action buttons, inline reply (RemoteInput), per-app mute. Memory only; Android visibility respected; revocation handled.
- **Widgets:** add, configure, resize (height presets), reorder, remove; lifecycle only while visible.
- **Appearance:** pure black / dark grey / white / system, Material You, accents, fonts, text size, icon packs (ADW/Nova), adaptive icon shapes.
- **Gestures:** swipe up/down/left/right, double-tap, long-press, sensitivity, edge guard for system back gesture.
- **Backup:** JSON export/import of settings, pins, categories, overrides.
- **Quality:** unit tests (categorizer, resolver, search, home rules, notification grouping), Compose UI tests (androidTest), baseline profile rules.

Not included on purpose: **weather** (needs INTERNET + location, which conflicts with the privacy goals). See `docs/ARCHITECTURE.md`.
