# Release setup

## Configure GitHub once

1. Host the repository on GitHub and enable Actions. Both workflows are manual. To build a debug APK and run tests and lint, open **Actions → Android CI → Run workflow**.
2. Create a GitHub Actions environment named `release`. Restrict deployment to the `main` branch and require a trusted reviewer if your GitHub plan supports it. Protect version tags from unauthorized creation or changes.
3. Create an Android release signing key and keep a secure backup. Use the same key to sign future APKs so Android can update the app without removing user data. Add these secrets to the `release` environment:

   | Secret | Value |
   | --- | --- |
   | `RELEASE_KEYSTORE_BASE64` | Release keystore file encoded as base64. Base64 is not encryption. |
   | `RELEASE_KEYSTORE_PASSWORD` | Keystore password |
   | `RELEASE_KEY_ALIAS` | Signing key alias |
   | `RELEASE_KEY_PASSWORD` | Signing key password |

   Never commit a keystore or print its contents or passwords in a workflow.

## Publish a version

1. Set `versionName` and, for subsequent releases, increment `versionCode` in [`app/build.gradle.kts`](../app/build.gradle.kts).
2. Tag the approved commit on `main` as `vX.Y.Z`, matching `versionName`, and push the tag. This does not start any workflow.

   ```sh
   git tag v0.1.0
   git push origin v0.1.0
   ```

3. Open **Actions → Android Release → Run workflow**. Select `main`, enter the existing tag, and run the workflow. Use the tag exactly as pushed, including the `v` prefix. It runs tests and lint against the tagged source, then signs and verifies the APK in the protected job. GitHub Releases gets the APK and its SHA-256 checksum.
4. Verify the downloaded APK and try an in-place update from a previous release on a physical Android device. A release signed with a different key cannot replace a debug or F-Droid installation with the same package name. Uninstalling deletes local data, so use a separate test device or profile when checking a different signing channel.
