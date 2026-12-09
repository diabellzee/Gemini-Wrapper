# Gemini Shell

An independent Android WebView wrapper for the official Gemini website. It does not use the Gemini API, Google Sign-In SDK, Firebase, analytics, or a backend. It is not affiliated with Google.

> **Authentication compatibility is not guaranteed.** Google may reject sign-in from embedded WebViews (for example, with `disallowed_useragent`). This project does not spoof a browser identity, extract credentials/cookies, or bypass Google's controls. If embedded sign-in is rejected, use the system browser.

## Design and security

- Android System WebView loads `https://gemini.google.com/`; JavaScript and DOM storage are enabled because the site requires them.
- The native app uses Android `DayNight`; WebView receives the matching `prefers-color-scheme` from the app theme. Algorithmic darkening is enabled only as a fallback for content without its own dark styles.
- Unused favicon downloads are disabled when supported by the installed WebView provider.
- WebView owns its cookies and web storage. The app never reads or exports session cookies.
- HTTPS/TLS validation, Safe Browsing, no mixed content, no JavaScript bridge, and no cleartext traffic.
- Top-level navigation is restricted to HTTPS Google-controlled hosts; other HTTP(S) links open externally.
- File selection uses AndroidX Activity Result APIs and the system picker; camera, microphone, and geolocation requests are denied.
- App backup and device-transfer extraction are disabled to avoid copying local session data.
- No background service, analytics, Firebase, or unnecessary Android permissions.
- WebView renderer termination cancels pending file selection and recreates the renderer.
- Back navigation uses AndroidX `OnBackPressedDispatcher`, including modern system back integration.

## Build and test

Requirements: JDK 17, Android SDK Platform 36, Build Tools 36.0.0, and Gradle 9.8.1.

```bash
gradle --no-daemon :app:testDebugUnitTest :app:lint :app:assembleDebug :app:assembleRelease
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

Without signing configuration, Gradle intentionally emits `app-release-unsigned.apk`. CI labels that artifact as unsigned.

## Configure signed release builds

Never commit a keystore or put passwords in source control. Create and retain the release keystore securely, with an offline backup. For example:

```bash
keytool -genkeypair -v -keystore gemini-shell-release.jks \
  -alias gemini-shell -keyalg RSA -keysize 4096 -validity 10000
base64 -w 0 gemini-shell-release.jks > gemini-shell-release.jks.base64
```

Add these four **GitHub Actions repository secrets**:

- `ANDROID_KEYSTORE_BASE64`: the one-line Base64 output
- `ANDROID_KEY_ALIAS`: the alias (for the example, `gemini-shell`)
- `ANDROID_KEYSTORE_PASSWORD`: keystore password
- `ANDROID_KEY_PASSWORD`: private-key password

Then run the workflow manually with **workflow_dispatch**. The signing key is deliberately not made available to pull-request builds. CI verifies the signed APK and uploads it as `gemini-shell-release-signed`; if no key is configured, it clearly labels the output `gemini-shell-release-unsigned`.

**Keep the keystore and passwords backed up.** Losing the signing key prevents future APK updates from being signed as the same app identity. Never share the keystore or passwords in chat or commit them to Git.

## Compatibility

- Minimum Android: Android 12 (API 31).
- Compile SDK: 36; target SDK: 35 (kept unchanged to avoid opting into new runtime behavior without device validation).
- Requires Android System WebView (or a compatible WebView provider) and internet access.
- Gemini availability, account eligibility, regional restrictions, and Google authentication policy are controlled by Google.

## Manual validation still required

Test Google sign-in, session persistence after force-stop/reboot, image/file upload, external links, Back/predictive Back navigation, network loss/recovery, and WebView renderer recovery on real Android 12+ devices before release.
