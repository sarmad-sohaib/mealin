# 052 iOS bookmarks

Task 029b. The work log is `docs/work/052-ios-bookmarks.md`. `docs/work/050-lets-go-chunk.md` was not edited.

The SwiftUI bookmark screen collects `BookmarkStore` the way `docs/decisions/2026-11-28-skie-collects-the-store.md` says. Copy stays in `Localizable.strings`. The view shows the stub, then the detail, from `BookmarkState`. It sends `BookmarkIntent.Bookmark`. It does not parse recipe JSON and it does not recompute calories. Status stays In progress.

## Committed

- Pending. Mark task 029b in progress. Regenerated `docs/BOARD.md`. Added `iosApp/iosAppUITests/BookmarkScreenTest.swift` to Owns.
