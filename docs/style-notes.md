# Style notes — Material Notes

App-specific supplement to the collection `STYLE.md`. Shared tokens, shapes, typography, motion, and component defaults follow `STYLE.md`; visual deviations are recorded in `STYLE.md` §10 Deviations under Material Notes.

## Navigation and labels

- `ModalNavigationDrawer` with hamburger menu on all window sizes; 340dp sheet, flush start edge, 16dp end corners, `surfaceContainerLow`, 32% scrim. Swipe gestures work except inside the editor.
- Drawer: Notes, Archive, Bin, collapsible Labels section (first 3 labels plus Show more/less; auto-expands when the active label is beyond the first 3), Create new label, Settings, About.
- Edit labels page (drawer pencil or Settings → Manage labels): tapping a card opens that label; the pencil renames, the trash deletes the label (notes keep their content), and the drag handle reorders labels, persisted as the `folders.json` array order. Label cards use `ic_label`.
- Archive and label pages share a header search field, view toggle, and sort; cards show a date label matching the active sort (archived/labeled, modified, or created).

## Home and note cards

- Notes home uses a two-column staggered grid or single-column list, pinned notes first under Pinned/Others headers; there is no note-count label on home — the list goes directly into the Pinned/Others headers (the search overlay keeps its own result count). Cards show up to 4 preview lines and the note's tinted container.
- Minimal non-interactive scrollbar: 3dp square in `onSurfaceVariant`, fades in over 150ms to 50% alpha, holds 300ms, fades out over 250ms, 2dp end inset, 72dp bottom clearance for the FAB.
- Cards use `animateItem` with `fadeInSpec = null`, `fadeOutSpec = null`, and a spring placement spec. Placement animation is gated off while a lazy list is scrolling unless a drag-reorder is active.
- Long-press selects and lifts a note into a floating copy for drag reorder; reorder stays within Pinned/Others and adopts the displayed order as custom order when starting from a date sort.

## Editor

- Rich text supports headings, bold/italic/underline/strikethrough, bullet and numbered lists, checklists, and quotes. Notes store real newlines; the old FEFF separator hack is gone.
- List/block keyboard behavior: Enter at the end of a non-empty prefixed item starts the next item of the same kind (bulleted continues, numbered increments, checklist always resets to unchecked ☐ even from checked, quote continues); Enter on an empty prefixed item removes that line's prefix without adding a newline (exits block formatting on that line); Backspace at content start of a prefixed item strips the prefix first without joining the previous line (a second Backspace joins normally); Enter in a heading/body resets to plain body on the new line; typed Markdown shortcuts (e.g. `- `, `1. `, `# `) are not auto-applied — formatting comes from the toolbar.
- Autosave runs 1.5s after edits and writes only the edited note through the incremental single-note store; untouched empty new notes are discarded. Undo/redo applies to body edits.
- Viewing top pill: pin, label, more. Writing top pill: undo/redo, more, plus a circular Done check. Bottom row: camera, note theme, formatting. In view mode, camera/format enter writing at the end of the note.
- More panel: Pin and Add to label tiles, then Find in note, Make a copy, Archive/Unarchive, Move to bin, and Note info rows. Find in note adds a search bar with match counter and previous/next navigation; Note info is a bottom sheet with label, created/edited dates, status, and word count.
- Make a copy duplicates the note content and copies its photo files to a new note with fresh timestamps, appends it last, and leaves the original unchanged. It returns to the all-notes home rather than opening the duplicate.
- Move to bin from the More panel shows a confirmation dialog (Move to bin? / Move to bin / Cancel, with no body text) before running; on confirm, the note and its photos move to the persistent Bin and a "Moved to bin" snackbar offers Undo (restoring the note from the Bin). The selection bar's Move to bin action confirms the same way (Move to bin? / N notes / Move to bin / Cancel, with the count line shown only for two or more notes), moves the selected notes and photos to the Bin, and shows a "Moved to bin" snackbar (single note) or "Moved N notes to bin" (two or more) whose Undo restores every moved note from the Bin. Attachments are never permanently deleted when moved to the bin; permanent removal happens only inside the Bin (Delete forever / Empty bin) and through auto-delete purge; importing a backup replaces all data and clears the Bin.
- `basicTextField` body uses the user text size (14–20sp, default 16sp); headings render as 28/24/20/18sp bold inline spans. Formatting toolbar is a custom segmented control shown in the Scaffold bottom bar above the keyboard while writing.
- Editor Scaffold uses `imePadding` with `windowSoftInputMode` `adjustResize` and the toolbar lives in its `bottomBar`, so the formatting panel/pill row sits above the on-screen keyboard. The H1/H2/body/checklist/lists/BIUS panel is shown only in writing mode after toggling the format button; the camera/theme/format row is visible in both view and edit modes.
- Checkbox boxes are tappable in both view and edit modes: tapping the box toggles ☐↔☑ immediately without entering edit/keyboard or moving the cursor; tapping the checkbox text or any other body text enters edit. The custom pointer handler only consumes taps inside the checkbox box.
- Text selection is the stock `BasicTextField` selection (long-press drag, handles, selection toolbar; double-tap selects a word; triple-tap selects a paragraph per current Compose Foundation); the custom pointer handler only observes downs and consumes checkbox-box hits, so selection gestures are not blocked.
- The title is single-line with `ImeAction.Next`; Enter moves focus to the note body (cursor stays where it last was in the body).

## Launcher shortcuts

- Launcher long-press exposes two package-level dynamic shortcuts (`ShortcutManager`, IDs `new_note` and `new_checklist`): New note and New checklist. Labels come from `new_note` and `shortcut_new_checklist` (refreshed on app start), with `ic_notes` and `ic_check_box` icons. Each opens the editor on a new note; New checklist starts the body with an unchecked item (`☐  `) and places the caret after the prefix. Backing out without typing discards an untouched checklist note like any other empty new note, and shortcut intents are consumed once so recreation does not duplicate notes.

## Backup and storage

- Settings backup export and import run manually through the system document picker. Export writes an unencrypted ZIP: `manifest.json` (`format: material-notes`, version 3), `folders.json`, `notes/<id>.md`, and `attachments/...` photos. The UI warns that backups are not encrypted.
- Import accepts ZIP or legacy JSON (`material-notes` format; JSON is import-only and carries no attachments). Empty backups are valid. Import validates manifest format/version, enforces entry/size limits, stages attachments, notes, and folders, swaps atomically, and rolls back on failure.
- Import replaces all notes and labels after a confirmation showing note, label, and photo counts. Legacy `notes.json` storage is migrated on load.
- Notes are Markdown files under `notes/<id>.md`; unreadable files are moved to `notes-quarantine` (not deleted) while readable notes still load. Photos are WebP files under `attachments/<noteId>/` (no permissions).
- Bin stores deleted notes and their photos under `filesDir/trash` and `trash-attachments`; the Bin page restores, deletes forever, or empties them. Bin cards match the Home card language: tint palette and border rules, trashed photos from `trash-attachments`, label line, "Deleted ..." date with lowercase inline relative time ("Deleted just now"), and preview; the list has a note-count header with a muted "Auto-delete: 30 days"/"Auto-delete: Off" retention line beneath it matching the current auto-delete setting, Restore as a tonal primary button, and Delete forever as an error text button in an action row that wraps (`FlowRow`) at large font sizes or narrow widths. Delete forever and Empty bin use error-colored destructive dialogs, and the empty state shows `ic_delete` above its text. Auto-delete in Settings runs after 7/14/30/60 days or Off (default 30 days), purging expired notes on load and when the Bin opens. Backups exclude the Bin, and import clears it.

## Theme and palette

- 22 shared seed presets (lime, yellow, amber, orange, cyan, green, blue, teal, red, pink, purple, sepia, olive, ocean, rose, lavender, paper, moss, slate, wisteria, sand, monochrome) are used by both the app theme picker and the note colour sheet. Monochrome is last; the note sheet prepends No color to restore the app theme.
- Dynamic Color is Android 12+ only: the Material You switch is hidden below Android 12 and Theme colour stays enabled there. Selecting a seed forces Dynamic Color off; Theme colour is disabled while Material You is on.
- Theme color/note color sheets are drag-handle-less `ModalBottomSheet`s with `shapes.sheetTop` and the shared sheet container color, matching the other choice/info sheets.
- Per-note tint derives an HCT seed scheme: tinted page and card use `primaryContainer` with `onPrimaryContainer` content (muted text at 0.76 alpha); no tint uses the app theme surfaces. Theme mode is System, Light, Dark, or Black.
- Black forces the dark scheme regardless of the system setting and overlays a true-black page/background with near-black elevated surfaces, keeping the generated dark accent, content, and inverse roles; tinted notes stay on their seed scheme. Works with both Dynamic Color and the seed palette.

## Icons and fonts

- Six UI icons are custom outlined-stroke 24dp vectors (transparent fill, 1.8dp round stroke): `ic_notes`, `ic_push_pin`, `ic_archive`, `ic_photo_camera`, `ic_undo`, and `ic_redo`. Some are hand-drawn and some are official Material silhouettes rendered as strokes. Most remaining UI icons (for example `ic_more_vert`, `ic_label`, `ic_edit`, `ic_delete`) use Material Symbols Rounded filled glyphs; brand marks (`ic_bmc`, `ic_discord`, `ic_github`, `ic_x`) are custom filled glyphs, and launcher/logo assets (`ic_launcher_foreground`, `ic_launcher_monochrome`, `ic_notes_logo`) are custom drawables.
- Unbounded Variable is the app style/chrome typeface (display, headline, titleLarge, and chrome headers) and Inter Variable is the readability typeface for UI and note content (editor title, body, headings, previews, and cards); bold spans use static Inter Bold. Both variable fonts are bundled unmodified and select weights via `FontVariation`. Unbounded covers Latin, Cyrillic, and Vietnamese but lacks Greek; Inter covers Latin, Cyrillic, Greek, and Vietnamese (the static Bold has the same coverage), and both lack Arabic, Indic, and CJK. Scripts/glyphs the bundled fonts lack (Arabic, Bengali, Hindi, Urdu, CJK, Korean; Unbounded headings without Greek) fall back to system Noto sans. No CJK font is bundled.
- The Licenses list top bar title uses the readability font (Inter at titleLarge size/weight); individual license text pages and third-party notices keep the Unbounded titleLarge header.
