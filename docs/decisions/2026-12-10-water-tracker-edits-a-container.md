# The water tracker edits a container

## Decision

Today opens the water tracker. The tracker shows the containers, the consumed millilitres, the goal, and the remaining millilitres already on `WaterState`. The nine seeded names are on that screen. `WaterIntent.LogWater` logs the selected container. The selected container starts at id 2. Water settings sends `WaterIntent.EditContainer` with the container id, the name already on that container, and the millilitres the person entered. `WaterRepository.updateContainer` writes `name`, `containerSize`, and `updatedAt` for that id. `WaterContainer.sq` gains `updateContainer`. There is no new table and no migration. `WaterStore` takes `WaterRepository` and does not import a SQLDelight implementation. A container id that is not on the state is ignored. A blank name is ignored. A millilitre value below 1 is ignored. Consumed millilitres stay the sum of the current container sizes for the logs on the clock's UTC day. Back from the tracker reads the day again. Both phones use the same tracker and the same settings.

`StartRoute`, `StartScreen`, and `TodayBoard` pass the store into Today. That is the screen a guest and a saved profile already open. Copy for the settings control lives in `androidApp/src/main/res/values/strings_water.xml` and in the water keys of `iosApp/iosApp/Localizable.strings`.

## Why

The nine containers are already seeded, and a later edit of a row is already allowed. The store can log the selected container. It cannot write a new size. Today shows the stored millilitres and does not open the tracker. The screen sends the size the person typed. It does not convert millilitres. The existing consumed query joins the current container size, so this task does not store a second amount on `WaterLog`.

## Other ways

- Snapshot the millilitres onto `WaterLog` when logging. An edit would leave that day's total unchanged, and the total would no longer match `consumedMillilitresOnDate`.
- Keep the edited size in the screen only. A restart would show the seeded size again.

## Stood on

- `docs/decisions/2026-11-30-water-log-date-is-utc.md`
- `docs/decisions/2026-11-27-sqldelight-for-both-databases.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`
- `docs/decisions/2026-12-07-installed-apps-are-the-calosync-product.md`
- `docs/product-plan.md` step 042
- `docs/tasks/014-log-water.md`. The seeded rows are editable, and a log stores the container id.
- `docs/tasks/042-water.md`

## Supersedes

None.
