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

## Xiaomi Pad 7 runtime defaults

- Use the normal iPhone/iOS guest profile (PHONE), not the iPadOS profile. The Android tablet is the host device; it does not change the guest into iPadOS.
- The normal iOS profile defaults to a stable 60 Hz guest refresh cap on high-refresh Android tablets. This is a conservative baseline for sustained app testing, thermals, and frame pacing.
- The existing Settings switch can disable the cap for 120 Hz / high-refresh testing; the choice takes effect on the next boot.
- GPU selection remains automatic: try the system Vulkan driver first, then the bundled Turnip driver when available. Do not force either driver or disable the CPU fallback.
- Keep the upstream GPU probe and logs as the source of truth. Vulkan feature screenshots alone do not certify the complete Metal-to-Vulkan renderer.

## Device verification required
The Xiaomi Pad 7 is not an upstream-certified device. The iPad mini profile is a firmware profile, not a Pad 7 hardware profile. The setup guide's CPU/kernel/memory/storage checks and GPU probe must be reviewed on the actual tablet. Do not force Turnip or assume hardware rendering is supported; CPU rendering is the fallback.

The upstream baseline lists arm64 with required instruction support, Linux 5.13 or later (5.10 on some devices), 8 GB RAM, and 50 GB free storage. See upstream `KNOWN-ISSUES.md` and `docs/building.md`.
