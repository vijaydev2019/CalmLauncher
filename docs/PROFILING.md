# Measuring performance (nothing here has been measured yet)

No performance numbers are claimed. To get real ones on a real mid-range device:

1. **Cold start:** `adb shell am force-stop com.calm.launcher && adb shell am start -W -n com.calm.launcher/.MainActivity` (look at TotalTime), repeat 10x on the *release* APK.
2. **Memory:** `adb shell dumpsys meminfo com.calm.launcher` after startup and after scrolling the drawer.
3. **Jank:** Android Studio Profiler or `adb shell dumpsys gfxinfo com.calm.launcher framestats` while scrolling.
4. **Recomposition:** Layout Inspector -> recomposition counts on Home and Drawer.
5. **Battery:** `adb shell dumpsys batterystats` over a day; the launcher has no polling, but verify.
6. **Baseline profile:** `app/src/main/baseline-prof.txt` holds broad hand-written rules (installed by `profileinstaller`). For a measured profile, add a Macrobenchmark module with `BaselineProfileRule` and replace the file.

Design choices that already target these: event-driven app list (no polling), `WhileSubscribed(5s)` flows, byte-bounded icon cache, lazy lists with stable keys, clock tick registered only while visible.
