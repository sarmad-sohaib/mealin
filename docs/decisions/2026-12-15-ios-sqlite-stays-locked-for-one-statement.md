# The iOS SQLite connection stays locked for one statement

## Decision

`IosSqliteConnection` in `sharedLogic/src/iosMain/kotlin/com/sarmad/mealin/catalog/CatalogCopy.ios.kt` holds one lock from `prepare` until the statement closes. `prepare` pins the SQL bytes for that call. The code change belongs to task 048.

## Why

Today reads the user database on the main thread. `HomeDayStore` reads that same connection on a dispatcher. Overlapping prepares crash SQLite with `EXC_BAD_ACCESS`. A temporary `cstr` can also be freed while SQLite is still parsing. The recipes screen reads this connection when Today opens, so the overlap is part of this task's journey.

## Other ways

- Re-run the plan journey and leave the connection unlocked. Task 047 recorded the same crash, and a re-run passed. This task's plan journey crashed twice before the lock.
- Give `HomeDayStore` its own connection. Two connections to one file still share SQLite, and the app already opens one connection per file.

## Stood on

- `docs/work/076-camera-and-describe.md`. The plan journey crashed in `sqlite3DbMallocRawNNTyped` while `ActivityStore` read logs.
- `IosSqliteConnection.prepare` passed `sql.cstr.ptr` into `sqlite3_prepare_v2`.

## Supersedes

None
