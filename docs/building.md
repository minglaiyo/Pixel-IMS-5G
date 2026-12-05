# Build Pixel IMS 5G

The current release is **2.2.6**, version code **38**, with application ID `com.nirmala.pixel5gims`.

## Requirements

- JDK 17, matching GitHub CI.
- Android SDK platform 36 and build tools 36.0.0.
- The full Android 36 API jar used by this project's workflows: [Reginer/aosp-android-jar](https://github.com/Reginer/aosp-android-jar/blob/main/android-36/android.jar).

Replace the SDK's `platforms/android-36/android.jar` with the full API jar. The stock SDK jar does not expose the hidden telephony APIs used by the app. Keep a copy of the stock jar if this SDK is shared with other projects.

Set your SDK location in an untracked `local.properties` file:

```properties
sdk.dir=C:/path/to/android-sdk
```

## Validate and build

On Windows:

```powershell
.\gradlew.bat --no-daemon ktlintCheck :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
```

On Linux or macOS:

```sh
./gradlew --no-daemon ktlintCheck :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
```

Outputs:

| Variant | Output | Purpose |
| --- | --- | --- |
| Debug | `app/build/outputs/apk/debug/app-debug.apk` | Local development; uses the local debug signing identity |
| Release | `app/build/outputs/apk/release/app-release-unsigned.apk` | Optimized with R8 and resource shrinking; requires signing before installation |

The configured root `ktlintCheck` task currently has no Kotlin script sources; passing it does not establish app-wide Kotlin formatting coverage. Unit tests exercise report warnings, root-request handling, Binder identity, patch readiness and the generated boot script's validation and rollback paths.

## Release signing (community fork)

This fork signs its official release APK with its own release key, not the upstream public release key. The [release workflow](../.github/workflows/release.yml) restores the keystore from GitHub Secrets, builds the signed release APK and verifies the certificate before publication. A `v*` tag triggers publication with notes from `.github/release-notes/<tag>.md`.

Community fork certificate SHA-256:

```text
B6:C7:93:32:51:F8:9D:25:1D:E1:35:52:F3:B1:52:B1:72:58:23:87:F2:35:BD:83:07:B3:38:A4:23:E4:2E:1E
```

Required repository Secrets for the release workflow:

| Secret | Value |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | Base64 (single line) of the release JKS keystore |
| `RELEASE_STORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_ALIAS` | Key alias (e.g. `pixelims5g`) |
| `RELEASE_KEY_PASSWORD` | Key password |

Keep signing keys out of the repository — the `signing/` directory is git-ignored. Because this fork uses a different certificate from the upstream public release, an in-place update over an APK signed with the upstream key is rejected by Android; uninstall the old app or install this build as a new app. See the [update guide](release-guide.md).
