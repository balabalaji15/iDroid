# PadOS Lab — Xiaomi Pad 7 build

This is an independent community fork based on [iDroid](https://github.com/tiann/iDroid).

## Tablet-specific changes
- Registers the app as an Android Home candidate with `MAIN`, `HOME`, and `DEFAULT`.
- Uses `singleTask` for the Home activity to avoid duplicate launcher instances.
- Enables full-sensor orientation only when the iPad profile is selected; phone, watch, and Mac behavior remain unchanged.
- Gives the fork its own Android package ID (`dev.balabalaji.padoslab`), display name, launcher icon, shortcut target, provider authority, and release-update repository.
- Retains the upstream Java namespace internally and generates its resource class with `aapt2 --extra-packages`.

## Build
The existing `.github/workflows/apk.yml` workflow builds the complete APK on its macOS/Xcode runner. Opening this change as a pull request triggers a build; download the `PadOS-Lab-*` artifact from the Actions run.

## Device verification required
The Xiaomi Pad 7 is not an upstream-certified device. The iPad mini profile is a firmware profile, not a Pad 7 hardware profile. The setup guide's CPU/kernel/memory/storage checks and GPU probe must be reviewed on the actual tablet. Do not force Turnip or assume hardware rendering is supported; CPU rendering is the fallback.

The upstream baseline lists arm64 with required instruction support, Linux 5.13 or later (5.10 on some devices), 8 GB RAM, and 50 GB free storage. See upstream `KNOWN-ISSUES.md` and `docs/building.md`.
