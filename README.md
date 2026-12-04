# Material Notes

A small, fast, offline notes app for Android.

Built with Kotlin and Jetpack Compose, using Material 3 Expressive and
adaptive Dynamic Color with a `#5B3DF5` fallback seed.

---

## Privacy

- Zero permissions, including no `INTERNET`
- No accounts, ads, analytics, or tracking
- No cloud sync or background services
- Notes stay in the app's private local storage

`android:allowBackup` is disabled. Uninstalling the app removes its data.

## Light and fast

- Stock Material 3 components, vector assets, no extra dependencies
- Dynamic Color on Android 12+, brand seed palette on older versions
- Offline-first by design
- Release builds enable R8 full mode and resource shrinking

## Build

Requires JDK 17, Android SDK 37, and Gradle 9.6. Builds run in GitHub Actions
only; do not build locally.

Release signing is read from the environment and never committed:

```
ANDROID_KEYSTORE_FILE
ANDROID_KEYSTORE_PASSWORD
ANDROID_KEY_ALIAS
ANDROID_KEY_PASSWORD
```

## Status

Scaffold. Planned next steps:

- [ ] Latin-subset Roboto Flex and ship static weight instances
- [ ] Launcher icon
- [ ] Translate strings into the 15 supported locales
- [ ] Note storage, editor, and search

## License

GPL-3.0. See [LICENSE](LICENSE).
