# SMART KUTU Release Signing Preparation

This branch prepares a separate, manually triggered signed Release APK workflow. It does not replace the Build #59 baseline or change the existing Debug APK workflow.

## Required GitHub Actions repository secrets

Create these four Actions secrets under the repository settings:

- `SMART_KUTU_KEYSTORE_BASE64`: Base64 encoding of the release keystore file.
- `SMART_KUTU_KEYSTORE_PASSWORD`: Keystore password.
- `SMART_KUTU_KEY_ALIAS`: Key alias.
- `SMART_KUTU_KEY_PASSWORD`: Private-key password.

Never commit the keystore, passwords, or their Base64 content to the repository.

## Create a release keystore securely

Generate a new Android upload/release keystore locally and keep a protected offline backup. Example command:

```bash
keytool -genkeypair -v -keystore smart-kutu-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias smart-kutu
```

Encode it for the GitHub secret (Linux/macOS):

```bash
base64 -w 0 smart-kutu-release.jks
```

On macOS, use `base64 < smart-kutu-release.jks | tr -d '\\n'`.

Copy the output directly into the `SMART_KUTU_KEYSTORE_BASE64` secret. Do not paste the keystore or passwords into chat, issues, commits, or logs.

## Build

After all four secrets are configured, run the workflow named **Build SMART KUTU signed Release APK** manually from the Actions tab. It builds version 1.7.0 (versionCode 13), verifies the APK signature, and uploads the APK as a 30-day artifact.

## Critical Build #59 migration warning

Build #59 is a Debug APK. Its signing certificate fingerprint was inspected from the supplied APK. A newly generated Release keystore will have a different certificate and Android will not install that APK over the currently installed Build #59 app.

Do not uninstall Build #59 until its in-app JSON backup has been exported and verified. Before the one-time migration, compare the new Release APK certificate with the installed Build #59 certificate and test backup/restore. This branch does not change the official baseline and does not trigger a Release build automatically.
