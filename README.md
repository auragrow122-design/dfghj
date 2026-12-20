# ASXAR BRAWL STARS

Kotlin + Jetpack Compose Android companion app.

## Visual update
- Redesigned dark neon interface, ASXAR gradient brand mark, hero banner, stat cards, icon-led navigation and rounded character cards.
- Brawler roster loads from BrawlAPI (`/v1/brawlers`) with portrait URLs from Brawlify CDN.
- Skin rows are read from the public BrawlAPI game-data mirror (`/game/csv_logic/skins`); artwork URLs are resolved against the BSInfo CDN. If a particular artwork is unavailable, the app shows a styled placeholder instead of a broken image.
- Coil handles asynchronous image loading and crossfade.
- Offline fallback roster is included.

## Existing functionality retained
- Animated loading screen.
- Launch original installed Brawl Stars; Play Store fallback if missing.
- Character catalogue, search, rarity filters, favorites and local preview.
- All Skins catalogue and local preview navigation.

## GitHub Actions APK build
The workflow at `.github/workflows/android-build.yml` runs on pushes to `main`/`master`, pull requests, and manual dispatch. It builds `:app:assembleDebug` and uploads `app-debug.apk` as the workflow artifact named `ASXAR-BRAWL-STARS-debug-apk`.

To use it: push this project to a GitHub repository, open **Actions**, select **ASXAR Android APK**, and run it (or push to main). Download the APK from the completed run's **Artifacts** section.

## Local build
Open the project in Android Studio with JDK 17 and Android SDK 35 installed. Sync Gradle, then run `:app:assembleDebug`.

## Notes
- BrawlAPI is a third-party, static game-data mirror and is not affiliated with Supercell. Asset availability can vary by game version and CDN coverage.
- The BrawlAPI brawler endpoint documents brawler portraits and rarity. The skin game-data feed may not expose a usable rendered image for every skin; unavailable assets intentionally use a fallback.
- The visual preview is local to ASXAR. It does not change Brawl Stars files, account inventory, server state, or live match appearance.
- A prebuilt APK is not attached because this environment does not include Android SDK/Gradle build tooling. GitHub Actions is configured to build it.
