# F-Droid submission guide

Prepared files for F-Droid inclusion (not yet submitted or listed):

- `fdroid/com.materialapps.notes.yml` - metadata to copy to
  `metadata/com.materialapps.notes.yml` in fdroiddata.
- `gradle/wrapper/gradle-wrapper.properties` - lets F-Droid's
  `gradlew-fdroid` select Gradle 9.6.1 with its official SHA-256 checksum.
  No wrapper jar or `gradlew` scripts are committed; CI provides Gradle.
- `fastlane/metadata/android/en-US/` - title, short/full description,
  changelog `10000.txt`, icon, feature graphic, and phone screenshots, which
  F-Droid imports automatically from the built commit.

## Submit

1. Register on GitLab, then fork
   [fdroid/fdroiddata](https://gitlab.com/fdroid/fdroiddata).
2. Create a branch named after the app, e.g. `add-com.materialapps.notes`.
3. Copy `fdroid/com.materialapps.notes.yml` to
   `metadata/com.materialapps.notes.yml`.
4. Commit, push to your fork, and open a merge request against the default
   branch of fdroiddata.
5. The MR pipeline runs `fdroid lint`, metadata schema checks, and a
   buildserver-like `fdroid build` for changed apps. Fix any reported issues
   and respond to packager review comments.

Alternative: open a Request For Packaging (RFP) issue at
<https://gitlab.com/fdroid/rfp/-/issues> with the repository URL and the
prepared metadata if you prefer F-Droid maintainers to handle the MR.

## After merge

- F-Droid builds the tag commit from source, signs the APK with F-Droid's
  signing key, and publishes it to the index. New listings usually appear
  within 24-48 hours after a successful build, though review/build queues can
  take longer.
- The F-Droid APK is signed with an F-Droid key, not the project's release
  key. Users switching from a GitHub release APK must uninstall it first,
  because Android rejects updates with a different signature. Export a ZIP
  backup before uninstalling, since uninstalling removes app data.
- F-Droid and GitHub release builds cannot update each other.

## Release maintenance

- Bump `appVersionName` and `appVersionCode` together in
  `app/build.gradle.kts`, update `CHANGELOG.md`, add
  `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`, and tag
  `vX.Y.Z`. The release workflow checks that `versionName` and `versionCode`
  match the tag and, when publishing, reads the matching `CHANGELOG.md`
  section.
- `UpdateCheckMode: Tags` plus `UpdateCheckData` reads both version values
  from `app/build.gradle.kts` in tagged commits, so `fdroid checkupdates` can
  add a new `Builds` entry automatically (or update it via MR). Keep tags in
  `vX.Y.Z` form; `AutoUpdateMode: Version` uses the tag as the commit.
- `CurrentVersion` and `CurrentVersionCode` are updated by F-Droid's
  checkupdates process.

## Notes and risks

- Confirm AGP 9.4.1 / Gradle 9.6.1 and SDK 37 support on the F-Droid
  buildserver in the MR CI build. The fdroiddata MR CI/buildserver image
  installs JDK 21, while this repo's GitHub CI uses JDK 17.
- Tag `v1.0.0` predates `gradle/wrapper/gradle-wrapper.properties`, so the
  first F-Droid build falls back to `gradlew-fdroid`'s AGP table (Gradle
  9.6.0, which is logged and meets AGP 9.4's listed minimum). Releases tagged
  after this file exists use Gradle 9.6.1.
- R8/minified release output is not expected to be byte-identical to the
  upstream GitHub APK (toolchain and signing key differ). Reproducible-build
  work would need `Binaries`/`AllowedAPKSigningKeys` and matching build tools.
- No anti-features: no permissions (including no `INTERNET`), no ads,
  analytics, tracking, cloud sync, or background services.
- fdroiddata's Gradle template asks contributors to remove comments before
  submitting; `fdroid rewritemeta` also strips comments, so the short header
  comment in the prepared YAML is optional.
