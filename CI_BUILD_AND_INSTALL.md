# EDUCONNECT V8 RC1 — CI build and emulator installation

The GitHub Actions workflow at `.github/workflows/android.yml` performs:

1. Source-structure and secret-pattern checks.
2. JDK 17, Android SDK API 35 and Gradle 8.9 setup.
3. `gradle clean assembleDebug` compilation.
4. Upload of `app-debug.apk` as the `EDUCONNECT-V8-RC1-debug-apk` workflow artifact.
5. Installation of that APK on an API 35 Android emulator, launch of `com.educonnect.v8`, and basic package/activity checks.

## Triggering CI

Push this project to a GitHub repository's `main` branch, open a pull request to `main`, or use Actions → EDUCONNECT V8 RC1 Android CI → Run workflow.

## Retrieving the APK

After a successful run, open the workflow run's Artifacts section and download `EDUCONNECT-V8-RC1-debug-apk`. The APK is a debug build for QA, not a Play Store release-signed APK.

## Physical Android installation

After downloading the artifact, transfer `app-debug.apk` to the Android device and open it to install. If installing with Android platform tools:

```bash
adb install -r app-debug.apk
adb shell monkey -p com.educonnect.v8 1
```

The emulator job is not a substitute for physical-device testing of camera, microphone, calls, network behavior or Android-version compatibility. The CI run also cannot certify the Gemini proxy, cloud backend, authenticated roles, or complete curriculum data.

### Emulator launch assertion

The CI job installs the generated APK, explicitly starts `com.educonnect.v8/.MainActivity`, checks that Android reports `Status: ok`, and confirms the application process is running. This is a smoke test only.
