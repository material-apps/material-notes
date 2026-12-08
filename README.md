# Material Notes

A small, fast, offline notes app for Android.

Built with Kotlin and Jetpack Compose using Material 3 Expressive, with adaptive
Dynamic Color and a `#FFC107` fallback seed. Package:
`com.materialapps.notes`.

---

## Features

- Material 3 Expressive UI with Dynamic Color on Android 12+ and a selectable
  seed palette that applies when Material You is off
- Offline-first: notes live on the device and never require a network
- Keep-style docked search pill that expands into full-screen search with a capsule
  morph, plus in-pill view and sort controls
- Notes with collections, search, custom ordering, and sorting by date created or date
  modified, with relative dates
- Single-column list or two-column staggered grid, remembered across launches
- Reader and editor modes with bold, italic, strikethrough, headings, bullet and
  numbered lists, checklists, and quotes
- Autosave with undo and redo; deleting a note can be undone
- Manual ZIP/JSON export and import through the system file picker
- Text size from 14 to 20sp, system/light/dark theme, twelve theme colors, and an in-app
  language picker with 15 locales (including RTL Arabic) that persists across launches
- Localized in 15 languages, with machine translations for the 14 non-English locales
  (native-speaker review pending)

## Privacy

- Zero permissions, including no `INTERNET`
- No accounts, ads, analytics, or tracking
- No cloud sync or background services
- Notes stay in the app's private local storage

`android:allowBackup` is disabled. Uninstalling the app removes its data.

## Light and fast

- Stock Material 3 components, vector assets, no extra dependencies
- Dynamic Color on Android 12+, dependency-free seed palette on older versions
- Release builds enable R8 full mode and resource shrinking
- Target APK size is under 10 MB; CI reports the release APK size

## Build and release

Requires JDK 17, Android SDK 37, and Gradle 9.6. Builds run in GitHub Actions
only; do not build locally.

The release workflow (`.github/workflows/release.yml`) runs on `v*` tags or by
manual dispatch. Versions come from the tag (`vMAJOR.MINOR` or
`vMAJOR.MINOR.PATCH`): `v0.1.23` becomes version name `0.1.23` and version code
`123`. Malformed tags fail before building.

Tag builds require every signing secret, decode the keystore, build
`assembleRelease` and `bundleRelease` with R8, fail if either artifact is
unsigned, verify the APK with `apksigner`, verify the AAB signer with `keytool`,
warn if the APK exceeds 10 MB, and upload the APK, AAB, and R8 mapping as
artifacts. Publishing a GitHub Release is explicit: run the workflow from the
version tag with `publish=true`. A tag push alone builds artifacts only.
Manual dispatch requires a version input and does not create a GitHub Release
unless publishing from a tag. Secrets are never printed.

Signing is read from the environment and never committed:

```
ANDROID_KEYSTORE_BASE64
ANDROID_KEYSTORE_FILE
ANDROID_KEYSTORE_PASSWORD
ANDROID_KEY_ALIAS
ANDROID_KEY_PASSWORD
```

`ANDROID_KEYSTORE_BASE64` is used by CI to create `ANDROID_KEYSTORE_FILE`
temporarily for the build. Never commit a keystore or its credentials.

## Status

UI, offline data layer, and release automation are in place. Planned next steps:

- [x] Launcher icon, finalized per `DESIGN.md` with adaptive color
- [x] Latin-subset Roboto Flex, keeping one variable file with `wght` axis instances
  (no static weights)
- [x] `localeConfig` lists all 15 supported locales; all 14 non-English locales are
  translated (machine translations pending native-speaker review)
- [ ] Native-speaker review and polish of the machine translations

## License

GPL-3.0-or-later. See LICENSE. Copyright (C) 2026 Material Apps contributors. Third-party components are listed in THIRD-PARTY-NOTICES.md.
