# RetroDesk
Offline landscape desk clock (Kotlin + Compose). Package com.azeezaerodev.retrodesk, minSdk 26 (Android 8+, runs on 11).

## Build APK
- Android Studio: open folder -> Build > Build APK(s). (Sync once; it generates the Gradle wrapper.)
- Or CLI with Gradle 8.9 + JDK17 + Android SDK 34: `gradle assembleDebug assembleRelease`
- Or push to GitHub: Actions tab builds both APKs (artifact "RetroDesk-APKs").
Output: app/build/outputs/apk/{debug,release}/. Release is signed with the debug key; swap in your own signingConfig for distribution.

## Use
Double-tap / long-press / Back = control panel (Look, Display, Timer, Exit). Single tap outside closes it. Exit needs confirmation.

## Notes / honest limits
- 312 presets = 26 palettes x 4 fonts x 3 effects (procedural, no duplicate assets). Fonts are system families (no bundled files).
- Clock styles: Digital, Flip, Terminal. Timers use elapsedRealtime. Timers live in-process (no service): they stop if Android kills the app; alert fires only while process is alive.
- Permissions: VIBRATE only. No INTERNET, no services, no analytics. Settings in SharedPreferences.
- Not implemented from the long spec: widget drag/resize, import/export, custom fonts, multiple profiles, calendar/quotes/reminders widgets.
