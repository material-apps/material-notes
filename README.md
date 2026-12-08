<p align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" width="112" alt="Material Notes icon">
</p>

<h1 align="center">Material Notes</h1>

<p align="center"><em>A small, private, offline notes app for Android.</em></p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0--or--later-blue.svg" alt="License: GPL-3.0-or-later"></a>
  <a href="https://developer.android.com"><img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&amp;logoColor=white" alt="Android 8.0+"></a>
  <a href="https://github.com/sponsors/potatameister"><img src="https://img.shields.io/badge/Sponsor-Material%20Notes-EA4AAA" alt="Sponsor Material Notes"></a>
</p>

Built with Kotlin and Jetpack Compose using Material 3 Expressive, with adaptive
Dynamic Color and a `#FFC107` fallback seed. Package: `com.materialapps.notes`.

---

## Install

- **GitHub Releases** — signed APK: [github.com/material-apps/material-notes/releases](https://github.com/material-apps/material-notes/releases)
- **F-Droid** and **IzzyOnDroid** — planned. Links will be added once the listings are live.
- Requires **Android 8.0 or newer**.
- Release APKs are signed. The SHA-256 is published with each release.

The first public release is being prepared. Until it is published, CI artifacts
are available from the Actions tab.

## Why Material Notes

- **Private by default.** No accounts, ads, analytics, tracking, cloud sync, or
  background services.
- **No permissions.** The app does not request `INTERNET` or any other Android
  permission.
- **Local data.** Notes and attached photos live in the app's private storage.
  `android:allowBackup` is disabled; uninstalling removes the data.
- **Small and fast.** Release builds use R8 full mode and resource shrinking.
  The APK is about 2.6 MB.

## Features

- Material 3 Expressive UI with Dynamic Color on Android 12+ and a selectable
  seed palette when Material You is off
- Notes with labels, pinning, note colors, and photo attachments
- Keep-style search pill that expands into full-screen search
- Single-column list or two-column staggered grid, with custom ordering and
  sorting by created or modified date
- Reader and editor modes with headings, bold, italic, strikethrough, bullet and
  numbered lists, checklists, and quotes
- Autosave with undo and redo; deleted notes can be restored
- Manual ZIP/JSON export and import through the system file picker
- Text size from 14 to 20sp, system/light/dark theme, twelve theme colors, and
  an in-app language picker
- 15 locales, including RTL Arabic

## Privacy

Material Notes is designed to work without a server:

- Zero permissions, including no internet access
- No accounts, ads, analytics, or tracking
- No cloud sync or background services
- No data leaves the device unless you explicitly export a backup
- The camera button opens the system camera app; photos are added through the
  system photo picker

Read the full policy: [material-apps.github.io/privacy/material-notes](https://material-apps.github.io/privacy/material-notes/).

## Translations

The app ships with 15 locales. Most non-English translations are
machine-generated, so some wording may be imperfect. Corrections are welcome via
[issues](https://github.com/material-apps/material-notes/issues). License bodies
and legal copyright lines remain in English; only the UI around them is
translated.

## Build

Requirements: JDK 17, Android SDK 37, and Gradle 9.6.

Official release builds are produced only in GitHub Actions. For local
development, use a debug build; do not distribute locally built release
artifacts.

```bash
./gradlew assembleDebug
```

The release workflow builds both:

- a signed **APK** for direct installation, and
- a signed **AAB** for Google Play (available as a workflow artifact).

Publishing a GitHub Release is explicit: run the release workflow from the
version tag with `publish=true`. A tag push alone builds artifacts only.
Signing credentials come from GitHub Secrets and are never committed.

See [`.github/workflows/release.yml`](.github/workflows/release.yml) for the
full release process.

## Status

Material Notes is stable for daily use. Remaining launch work:

- native-speaker review of the machine translations
- F-Droid and IzzyOnDroid listings
- phone screenshots for the stores and this README

## Contributing

Issues and pull requests are welcome. Keep changes focused, preserve the
zero-permission and offline-first design, and avoid adding analytics,
advertising, tracking, or unnecessary dependencies. Translation fixes should
edit the matching `app/src/main/res/values-*` files; keep `values-id` and
`values-in` in sync.

## Security

Please report vulnerabilities privately to [potata@tuta.io](mailto:potata@tuta.io)
instead of opening a public issue. Include the app version, Android version,
reproduction steps, and impact. This is a small volunteer project, so responses
are best effort; there is no bug bounty.

## Support

Material Notes is free and open source. If it helps you:

- [Buy Me a Coffee](https://buymeacoffee.com/potatameister)
- [GitHub Sponsors](https://github.com/sponsors/potatameister)
- [Star the repository](https://github.com/material-apps/material-notes)

## License

GPL-3.0-or-later. See [LICENSE](LICENSE). Copyright (C) 2026 Material Apps
contributors. Third-party components and brand marks are listed in
[THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) and in the app's
Libraries & licenses screen.
