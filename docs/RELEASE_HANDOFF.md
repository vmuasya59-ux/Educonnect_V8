# EDUCONNECT V8 RC1 — release handoff

## Included in this source package

- Native Kotlin/Jetpack Compose Android project.
- Room local persistence and WorkManager outbound sync client.
- Local Admin, Teacher, Learner, and Guardian role views.
- Assignment creation/submission/marking flows on one device.
- Grade 4–9 resource metadata screens with a few sample placeholders.
- Teacher Mbithi HTTPS proxy client with offline fallback.
- Jitsi browser-room launch links for voice/video modes.
- Local-device summary reports.
- GitHub Actions workflow to compile a debug APK in CI.
- Offline structural verification script and backend integration contract.

## Not included / not verified

- No production backend or user identity service is included.
- Local role switching is not secure login or server-enforced authorization.
- No verified guardian-child account binding.
- No configured or tested Gemini proxy.
- No complete KICD-verified Grade 4–9 curriculum content library.
- Sync is outbound-only and has no tested authentication, pull, conflict resolution, or multi-device replication.
- Jitsi links are a browser handoff, not an in-app/native meeting implementation; no device call test has passed.
- Reports are local-device reports, not cloud-aggregated reports.
- No signed release APK, install test, or Play Store release is included.

## Build in Android Studio

1. Open this folder in Android Studio (Jellyfish or newer).
2. Let Android Studio install the Android SDK platform/build tools for API 35.
3. Create `local.properties` from `local.properties.example` and set the local `sdk.dir`.
4. Only after backend services are deployed, set their public HTTPS endpoint URLs as `GEMINI_PROXY_URL` and `CLOUD_SYNC_URL`. Do not add credentials.
5. Run the `verifySource` check with `python3 scripts/verify_source.py`.
6. Sync Gradle and run the app on a test device.
7. For a debug APK, run `gradle assembleDebug` from the project root (or use Android Studio's Build > Build Bundle(s) / APK(s) > Build APK(s)).
8. Complete the release gates in `IMPLEMENTATION_STATUS.md` before production use.

## CI

The included GitHub Actions workflow runs structural checks and `assembleDebug`, then uploads the debug APK as a workflow artifact. A successful CI build proves compilation only; it does not prove backend, curriculum, security, or device functionality.
