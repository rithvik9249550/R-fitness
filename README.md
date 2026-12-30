# R fitness — EVOLVE EVERY DAY

An offline-first, privacy-focused native Android personal fitness and self-care ecosystem built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room SQLite**, and **Preferences DataStore**.

## Key Features
- **Zero Login / Zero Cloud / Zero Ads**: 100% of personal data stays locally on your device.
- **Custom Ultra Instinct Branding**: Adaptive launcher icon (square & round masked fallbacks) plus cinematic particle splash screen (`R fitness` / `EVOLVE EVERY DAY`).
- **Liquid Glass UI Component Library**: Frosted translucent glass cards, glowing specular borders, animated circular progress rings, smooth bar/line charts, and a scrollable 7-item floating glass emoji navigation bar (`🏠` `🏋️` `📅` `📊` `👤` `🥗` `🏃`).
- **Live Liquid Glass Studio**: Built-in gradients, local gallery wallpaper via zero-permission Android Photo Picker, blur/darkness/transparency/glow sliders, accent colors, animation toggle, and gyroscope parallax toggle with graceful fallback.
- **Exact Predefined 6-Day Split + Day 7 Recovery Dashboard**: All 60 exact exercises pre-seeded verbatim with per-date immutable snapshots, previous-session recall, PR badges, quick notes, add/remove sets, custom exercises, stopwatch, built-in rest timer, and MET-based calorie estimation.
- **Full Wellness Suite**: Monthly Calendar (Green/Yellow/Red/Blue indicators), Nutrition tracker & custom food database, Water hydration ring, Cardio logger, Progress analytics, Habits (with Cigarette `<2`, Alcohol-free, Screen-time, Study special trackers), customizable Self-Care windows (12 default rituals), and unified XP/Level/Achievements.
- **Export for ChatGPT & Backup/Restore**: Generate structured JSON or readable Markdown summaries by Today / Week / Month / Custom Range / Complete History and share directly via Android's native share sheet.

## Building an APK
- **From AI Studio**: Open the **Settings / Export** menu in AI Studio and select **Generate APK / AAB** or export the project ZIP.
- **Locally via Gradle**:
  ```bash
  ./gradlew assembleDebug
  # Output: app/build/outputs/apk/debug/app-debug.apk
  ```
  For a signed release APK, configure your release keystore environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and run `./gradlew assembleRelease`.
