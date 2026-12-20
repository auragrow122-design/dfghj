# ASXAR BRAWL STARS

Android companion app built with Kotlin, Jetpack Compose, Material 3 and Coil.

## Included functionality

- Animated ASXAR loading screen and dark neon UI.
- Brawler roster from BrawlAPI, with Brawlify portrait artwork.
- All-skins feed loaded dynamically from the current public game-data snapshot at `https://api.brawlapi.com/game/csv_logic/skins`.
- Brawler names and skin display names are localized using the public `characters` and `localization/texts` game-data tables when those fields are present; internal names are used as a fallback.
- Skin search includes both skin name and brawler name.
- Select any returned skin and open the local preview.
- Selected skin ID/name are saved in Android SharedPreferences and restored after reopening the app.
- Skin artwork is requested from the documented BSInfo CDN path `https://cdn.bsinfox.com/brawlers/skins/{id}.png`; a Brawlify CDN path is tried as a secondary source. If neither host has an asset, a designed image placeholder is shown rather than an empty card.
- Character catalogue, search, rarity filters, favorites and local preview.
- Launch original installed Brawl Stars, with Play Store fallback if the game is not installed.

## Skin selection boundary

The selected skin is saved and previewed locally inside ASXAR. It does not unlock cosmetics, modify the Brawl Stars client, change account inventory, or change the appearance seen by other players in an online match. Brawl Stars does not expose a supported public interface for a third-party app to apply a skin to a live match.

## Data and image sources

- BrawlAPI game-data mirror: https://brawlapi.com/ and https://api.brawlapi.com
- Brawlify public asset CDN: https://github.com/Brawlify/CDN
- BSInfo CDN: https://github.com/lot-xq/BSInfo-CDN

These are third-party/community resources and are not affiliated with or endorsed by Supercell. Their contents can change after game updates. The app requests the current dataset and image assets at runtime; the complete set of image binaries is not bundled into this ZIP. An internet connection is required to load the current skin database and artwork.

## Build APK with GitHub Actions

1. Create a GitHub repository and upload the contents of this ZIP to its root.
2. Push the files to the `main` branch (or `master`).
3. Open the repository's **Actions** tab.
4. Select **ASXAR Android APK** and run it, or let a push trigger the workflow.
5. Open the completed run and download `ASXAR-BRAWL-STARS-debug-apk` from **Artifacts**.

The workflow uses JDK 17 and Gradle 8.9 and runs `:app:assembleDebug`.

## Build locally

Open the project in Android Studio with JDK 17 and Android SDK 35 installed, sync Gradle, then run `:app:assembleDebug`.

## Verification notes

- Project structure and Kotlin source syntax were inspected in the packaging environment.
- This environment did not have Android SDK/Gradle build tooling or outbound network access, so a real APK build and live CDN image-by-image verification could not be performed here. GitHub Actions is configured to perform the Android build after upload.
- The catalog is data-driven; the exact record count follows the game-data snapshot served by BrawlAPI at runtime rather than a hardcoded sample list.
