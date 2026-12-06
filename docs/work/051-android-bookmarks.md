# 051 Android bookmarks

Task 029a. The work log is `docs/work/051-android-bookmarks.md`. `docs/work/050-lets-go-chunk.md` was not edited.

The Android bookmark screen renders `BookmarkState` and sends `BookmarkIntent`. The stub title is shown as soon as the opened bookmark is on the state. The detail fields are shown when that bookmark is replaced. The test sends `BookmarkIntent.Bookmark`. It does not parse recipe JSON and it does not recompute calories. Copy is in `strings_bookmark.xml`. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, `docs/examples/android-log-water.md`, `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`, and `docs/decisions/2026-12-06-bookmark-screen-shows-the-opened-row.md`.

## Committed

- `1c2f50f` Status is In progress. `./scripts/regenerate-board.sh` regenerated `docs/BOARD.md`.
- `d45cd38` Owns now includes the bookmark `androidTest` and debug host paths, and `androidApp/src/debug/AndroidManifest.xml`. The UI test cannot live in the original Owns paths. `connectedDebugAndroidTest` runs `androidTest`, and the host activity lives in the debug app, the same place task 031a put `SettingsScreenActivity`.

`docs/decisions/2026-12-06-bookmark-screen-shows-the-opened-row.md` records that the screen shows `opened.title` as soon as that bookmark is on the state, then `imageUrl`, `time`, and `calories` when that bookmark is replaced. The control sends `BookmarkIntent.Bookmark` with the id and title already on that bookmark.

Status stays In progress.
