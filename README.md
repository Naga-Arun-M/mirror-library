# The Mirror Library

Offline-first personal library and reader for Android (Kotlin + Jetpack Compose). No Google Play Services, no analytics, no permissions.

**Milestone 1 (this commit):** Blue Moon theme as data, procedural ink-wash scenes (drifting stars, moving mist, swell, parallax), three-level navigation with shared-element transitions, the ten areas seeded from the Atlas (roles, "why it sits here", key terms, faces), the through-line table, and a basic (i) card per book.

## Build and release (GitHub Actions + Obtainium)

1. Create a keystore once and keep it safe (losing it breaks Obtainium updates):
   `keytool -genkeypair -v -keystore release.jks -alias mirror -keyalg RSA -keysize 4096 -validity 36500`
2. In the repo: Settings, Secrets and variables, Actions. Add `KEYSTORE_BASE64` (`base64 -w0 release.jks`), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
3. Tag a release: `git tag v0.1.0 && git push --tags`. The workflow builds and attaches `MirrorLibrary-v0.1.0.apk`.
4. In Obtainium add the repo URL. Updates follow new tags.

Do not install an unsigned-secret build and then switch keys later; Android will refuse the update.

## Local build
Android Studio (Ladybug or newer) opens the project directly. Command line: Gradle 8.10+, JDK 17, `gradle :app:assembleDebug`.

## Fonts
Cinzel, Crimson Pro, Shippori Mincho (subset): SIL Open Font License, from google/fonts.
