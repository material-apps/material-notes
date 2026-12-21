# Changelog

All notable changes to Material Notes are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

No unreleased changes yet.

## [1.0.1] - 2026-12-21

F-Droid inclusion update.

### Fixed

- Release APKs no longer include the Android Gradle Plugin dependency metadata
  signing block, so F-Droid's scanner accepts them and reproducible builds can
  be verified.

## [1.0.0] - 2026-12-21

First public release of Material Notes, version 1.0.0 (version code 10000):
a small, private, offline notes app for Android built with Material 3
Expressive.

### Added

- Notes with labels, archiving, pinning, note colors, and photo attachments,
  plus search, sorting, custom ordering, and a choice of single-column list or
  two-column grid.
- Rich text editor mixing headings, bold/italic/underline/strikethrough,
  bulleted and numbered lists, quotes, and checklists in the same note
  (checkboxes toggle in view and edit modes), with autosave, undo/redo, find
  in note, note info, and make a copy.
- Launcher long-press shortcuts for a new note or a new checklist.
- Bin: Move to bin keeps deleted notes and their photos recoverable until you
  restore them, delete forever, or empty the Bin; optional auto-delete after
  7, 14, 30, or 60 days or Off (default 30 days).
- Manual ZIP backup export and import (legacy JSON note imports are also
  supported): export a backup when you want one and import it on any device.
- Material 3 Expressive UI with Dynamic Color and a selectable fallback
  palette, system/light/dark/black theme, and adjustable text size.
- 20 locales.
- Privacy by design: no permissions (including no internet access), and no
  accounts, ads, analytics, tracking, cloud sync, or background services.
  Notes and photos stay in the app's private storage.

[Unreleased]: https://github.com/material-apps/material-notes/compare/v1.0.1...HEAD
[1.0.1]: https://github.com/material-apps/material-notes/releases/tag/v1.0.1
[1.0.0]: https://github.com/material-apps/material-notes/releases/tag/v1.0.0
