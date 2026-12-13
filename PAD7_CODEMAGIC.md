# PadOS Lab — Codemagic build

## Workflow
- Workflow ID: `pados_lab_pad7_apk`
- Branch: `pad7-launcher`
- Machine: Apple Silicon Mac mini M2
- Xcode: latest (Codemagic currently resolves this to Xcode 27.2)
- Android NDK: 29.0.14206865
- Output: `out/PadOS-Lab-<commit>.apk` and its SHA-256 file

The pipeline follows the repository's full APK build sequence: kernel, camera, audio, installer, DNS, GPU library, Metal bundle, Android GPU host, Turnip driver, Android firmware-preparation helper, then APK packaging.

## Add the repository to Codemagic
1. Open Codemagic and choose **Add application**.
2. Connect GitHub and select `balabalaji15/iDroid`.
3. Select branch `pad7-launcher`.
4. In the app page, use **Check for configuration file** and select the root `codemagic.yaml`.
5. Select workflow **PadOS Lab - Xiaomi Pad 7 APK** and start a build.

A GitHub webhook is required for automatic push-triggered builds. Manual builds can be started from Codemagic's **Start new build** flow.

## Signing
For the first test build, if `PAD7_KEYSTORE_BASE64` is not configured, the build script creates a temporary debug key. That APK can be installed for testing, but a later build signed with a different temporary key cannot update it in place.

For repeatable updates, create a keystore using the same credentials expected by `scripts/build-apk.sh` (alias `debug`, store/key password `android`), base64-encode it, then add the result in Codemagic as a secret environment variable named `PAD7_KEYSTORE_BASE64`. Do not commit the keystore or its base64 value to Git.

## Notes
- The workflow is restricted to `pad7-launcher`; it does not replace the GitHub Actions workflow.
- The Mac build is resource-intensive. GPU sources and Turnip are built as part of the full package.
- A successful APK build does not certify the Xiaomi Pad 7 GPU/kernel combination. Device setup diagnostics and real-device testing are still required.
