# 051 Android bookmarks

Task 029a. The work log is `docs/work/051-android-bookmarks.md`. `docs/work/050-lets-go-chunk.md` was not edited.

The Android bookmark screen renders `BookmarkState` and sends `BookmarkIntent`. The stub title is shown as soon as the opened bookmark is on the state. The detail fields are shown when that bookmark is replaced. The test sends `BookmarkIntent.Bookmark`. It does not parse recipe JSON and it does not recompute calories. Copy is in `strings_bookmark.xml`. Decisions: `docs/decisions/2026-11-27-screen-store-in-shared-logic.md`, `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`, `docs/examples/android-log-water.md`, and `docs/decisions/2026-11-30-tests-on-devices-not-stores.md`.

## Committed

Status stays In progress.
