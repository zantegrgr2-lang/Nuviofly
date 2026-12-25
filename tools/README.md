# Nuviofy Build & Install Tools

Helper scripts for building, verifying, and installing Nuviofy Android APKs.

## Scripts

- `build-apk.sh [all|debug|release]`  
  Builds signed Debug and/or Release APKs into `dist-apks/` (`Nuviofy-debug.apk` and `Nuviofy-release.apk`), verifies APK signatures with `apksigner`, and prints SHA-256 checksums.

- `install-apk.sh [--release|--debug] [--host <ip[:port]>]`  
  Installs the APK to a connected Android phone or Android TV via `adb` (automatically building first if `dist-apks/` does not yet exist).

## GitHub Actions

Pushing to `main`/`master` or triggering **Build Android APK** manually in the GitHub Actions tab runs the same Gradle build and uploads `Nuviofy-debug-apk` and `Nuviofy-release-apk` artifacts. Pushing a `v*` tag also attaches both APKs to the GitHub Release.
