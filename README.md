# Gemini Shell

A minimal Android wrapper for the official Gemini website. The app does not use the Gemini API, Google Sign-In SDK, Firebase, analytics, or a backend.

> **Authentication compatibility is not guaranteed.** Google may reject sign-in from embedded WebViews (for example, with `disallowed_useragent`). This project does not spoof a browser identity, extract credentials/cookies, or bypass Google's controls. If embedded sign-in is rejected, use the system browser.

## Design goals

- Small native Kotlin application; classic Android Views, no Compose.
- Android System WebView renders `https://gemini.google.com/`.
- WebView owns its own cookies and web storage. The app never reads or exports session cookies.
- HTTPS only, strict TLS error handling, Safe Browsing, no mixed content, no JavaScript bridge.
- Only Google-controlled HTTPS destinations remain inside the WebView; other web links open in the system browser.
- No background service, analytics, Firebase, or unnecessary Android permissions.
- File upload is delegated to Android's system picker. Camera/microphone/geolocation permissions are not granted by this first version.

## Build

The GitHub Actions workflow builds a debug APK and uploads it as an artifact.

Locally, install JDK 17, Android SDK Platform 35 and Build Tools 35.0.0, then use Gradle 8.9:

```bash
gradle --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Compatibility

- Minimum Android version: **Android 12 (API 31)**.
- Compile/target SDK: 35.
- Requires Android System WebView (or a compatible WebView provider) and internet access.
- Gemini availability, account eligibility, regional restrictions, and Google authentication policy are controlled by Google.

## Security notes

- App backup is disabled to reduce accidental transfer of local WebView session data.
- TLS certificate errors are always cancelled; cleartext traffic is disabled.
- The app does not change the WebView User-Agent.
- Third-party cookies are disabled.
- The app does not expose `addJavascriptInterface`.
- Do not add cookie-export, token-scraping, certificate-bypass, or authentication-workaround code.

This is an independent wrapper and is not affiliated with Google.

CI actions are pinned to immutable commit SHAs and the workflow builds from the pull request head commit.
