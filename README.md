<p align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" width="96" alt="Material Notes icon">
</p>

<h1 align="center">Material Notes</h1>

<p align="center"><em>A small, private, offline notes app for Android, built with Material 3 Expressive.</em></p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0--or--later-blue.svg" alt="License: GPL-3.0-or-later"></a>
  <a href="https://developer.android.com"><img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&amp;logoColor=white" alt="Android 8.0+"></a>
  <a href="https://github.com/sponsors/potatameister"><img src="https://img.shields.io/badge/Sponsor-Material%20Notes-EA4AAA" alt="Sponsor Material Notes"></a>
</p>

## Preview

<!-- Add four screenshots to fastlane/metadata/android/en-US/images/phoneScreenshots/ and replace this note with a 2x2 grid. -->

*Screenshots are being prepared for the first public release.*

## Download

| **Latest release** | **Other stores** |
| --- | --- |
| [Signed APK on GitHub Releases](https://github.com/material-apps/material-notes/releases) | F-Droid and IzzyOnDroid — coming soon |

Requires **Android 8.0 or newer**. Release APKs are signed; the SHA-256 is published with each release.

## Privacy

- **No permissions**, including no internet access.
- **No accounts, ads, analytics, tracking, cloud sync, or background services.**
- Notes and photos stay in the app's private storage. Backups happen only when you export them.

Read the full policy: [material-apps.github.io/privacy/material-notes](https://material-apps.github.io/privacy/material-notes/).

## Features

- Material 3 Expressive UI with Dynamic Color and a selectable fallback palette
- Notes with labels, pinning, note colors, and photo attachments
- Search, sorting, custom ordering, single-column list, or two-column grid
- Rich text editor with headings, lists, checklists, quotes, and text styles
- Autosave, undo/redo, and manual ZIP/JSON backup and restore
- 15 locales, system/light/dark theme, and adjustable text size

## Support

| [Buy Me a Coffee](https://buymeacoffee.com/potatameister) | [GitHub Sponsors](https://github.com/sponsors/potatameister) |
| :---: | :---: |
| One-time tip | Recurring donation |

## Translations

The app ships with 15 locales. Most non-English translations are machine-generated, so some wording may be imperfect. Corrections are welcome. License bodies and legal copyright lines remain in English.

## Contributing

Any contribution is welcome: report a bug, suggest a feature, fix a translation, improve the docs, send a PR, or just star the repo. There is no formal process and no CLA.

Keep the privacy rules intact: no analytics, no internet permission, no tracking, and no unnecessary dependencies. For code changes, use JDK 17, Android SDK 37, and Gradle 9.6, then build a debug APK with:

```bash
./gradlew assembleDebug
```

Release builds run in GitHub Actions. For security issues, please email [potata@tuta.io](mailto:potata@tuta.io) privately instead of opening a public issue.

## License

GPL-3.0-or-later. See [LICENSE](LICENSE). Copyright (C) 2026 Material Apps contributors. Third-party components and brand marks are listed in [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
