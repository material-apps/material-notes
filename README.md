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

Screenshots from the current release.

| | |
|:--:|:--:|
|![Home](fastlane/metadata/android/en-US/images/phoneScreenshots/1.png)|![Editor](fastlane/metadata/android/en-US/images/phoneScreenshots/2.png)|
|![Labels](fastlane/metadata/android/en-US/images/phoneScreenshots/3.png)|![Settings](fastlane/metadata/android/en-US/images/phoneScreenshots/4.png)|

## Download

<p align="center">
  <a href="https://github.com/material-apps/material-notes/releases">
    <img src="https://img.shields.io/badge/Download-APK-2EA44F?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Download APK">
  </a>
  <img src="https://img.shields.io/badge/F--Droid-coming%20soon-9E9E9E?style=for-the-badge&amp;logo=fdroid&amp;logoColor=white" alt="F-Droid coming soon">
  <img src="https://img.shields.io/badge/IzzyOnDroid-coming%20soon-9E9E9E?style=for-the-badge&amp;logo=fdroid&amp;logoColor=white" alt="IzzyOnDroid coming soon">
</p>

<p align="center">Android 8.0+ · signed APK · SHA-256 checksums in release assets</p>

<p align="center">F-Droid inclusion is prepared but not yet listed; see <a href="docs/fdroid.md">docs/fdroid.md</a>.</p>

## Privacy

- **No permissions**, including no internet access.
- **No accounts, ads, analytics, tracking, cloud sync, or background services.**
- Notes and photos stay in the app's private storage. Backups happen only when you export them.

Read the full policy: [material-apps.github.io/privacy/material-notes](https://material-apps.github.io/privacy/material-notes/).

## Features

- Material 3 Expressive UI with Dynamic Color and a selectable fallback palette
- Notes with labels, pinning, per-note colors, archiving, and photo attachments
- Search, sorting, custom ordering, single-column list, or two-column grid
- Rich text editor with headings, lists, checklists, quotes, and text styles
- Launcher shortcuts for New note and New checklist
- Find in note, note info, make a copy, autosave, and undo/redo
- Manual ZIP backup export and import, including legacy JSON note import
- 20 locales, system/light/dark/black theme, and adjustable text size

## Support

<p align="center">
  <a href="https://buymeacoffee.com/potatameister">
    <img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-one--time%20tip-FFDD00?style=for-the-badge&amp;logo=buymeacoffee&amp;logoColor=black" alt="Buy Me a Coffee">
  </a>
  <a href="https://github.com/sponsors/potatameister">
    <img src="https://img.shields.io/badge/GitHub%20Sponsors-recurring-EA4AAA?style=for-the-badge&amp;logo=github&amp;logoColor=white" alt="GitHub Sponsors">
  </a>
</p>

## Translations

**Languages:** English · العربية · বাংলা · Deutsch · Español · Français · हिन्दी · Indonesia · Italiano · 日本語 · 한국어 · Nederlands · Polski · Português · Русский · Türkçe · اردو · Tiếng Việt · 简体中文 · 繁體中文

Most non-English translations are machine-generated, so some wording may be imperfect. Corrections are welcome. License bodies and legal copyright lines remain in English.

## Contributing

Any contribution is welcome: report a bug, suggest a feature, fix a translation, improve the docs, send a PR, or just star the repo. There is no formal process and no CLA.

Keep the privacy rules intact: no analytics, no internet permission, no tracking, and no unnecessary dependencies. For code changes, use JDK 21 (CI and release workflows use Temurin 21; the bytecode target remains Java 17), Android SDK 37, and Gradle 9.6.1, then run unit tests and build a debug APK with (CI provides Gradle 9.6.1; the repository includes `gradle/wrapper/gradle-wrapper.properties` for F-Droid's builder but no wrapper jar or scripts, so use an installed Gradle):

```bash
gradle testDebugUnitTest assembleDebug
```

Release builds run in GitHub Actions. For security issues, please email [potata@tuta.io](mailto:potata@tuta.io) privately instead of opening a public issue.

## License

GPL-3.0-or-later. See [LICENSE](LICENSE). Copyright (C) 2026 Material Apps contributors. Third-party components and brand marks are listed in [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
