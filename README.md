# CLICK
Four-button, landscape tactile toy for Android. Local game stays offline.
Version 0.8 is a developer-only demo using Google's public sample App ID and fixed-size test banner unit. Tap Load test ad to start the consent check and request a demo banner. No real ads or revenue. If consent or network is unavailable, gameplay remains usable. An empty 24dp strip separates the banner from the game. No interstitials.
Before release: configure your own AdMob app/unit IDs, consent messages and privacy policy, complete data safety and audience declarations, and test on real devices. Do not publish this demo as a production build.
Build with JDK 17, Android SDK 35 and Gradle 8.9: gradle :app:assembleDebug.
The GitHub Actions workflow uploads a debug APK. Debug signing keys can differ between runners; uninstall the older demo if an update cannot be installed. No game data is stored.
