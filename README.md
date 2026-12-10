# APEX X 2.0 AIR
Native Android launcher for BGMI Air (com.krafton.bgmilite). No root, Shizuku, overlays, internet permission, or background services. Telemetry polling stops when the activity pauses. Xiaomi Security shortcut opens its main activity if exposed; Game Turbo setup is manual. Checklist entries are user confirmations, not verified system settings. Battery saver and thermal status are measured. Display refresh is the launcher display, not game FPS. Optional DND needs permission; return to APEX to clear its session rule (or use system DND settings if APEX is killed). Android 15+ uses an app-specific DND rule. No game files, CPU clocks or thermal limits are modified.

## Build
Run Build APEX APK under Actions, download APEX-debug artifact and install app-debug.apk. Alternatively use Gradle 8.11.1, JDK 17 and Android SDK 35: gradle assembleDebug.
