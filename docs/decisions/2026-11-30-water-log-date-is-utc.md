# Water log dates use the clock's UTC day

## Decision

A water log's `date` is `formatDateToInt` of the injected clock's UTC calendar day, month, and year. `createdAt` and `updatedAt` are that same instant's epoch milliseconds. Water production code does not call `Clock.System` or `TimeZone.currentSystemDefault()`.

## Why

`formatDateToInt` takes a day, a month, and a year. The store is given `kotlin.time.Clock`, which returns an `Instant`. UTC is a fixed zone, so a test that passes one instant gets one `ddMMyyyy` value. The system zone would make that date depend on the machine.

## Other ways

- Pass a `TimeZone` into the store beside the clock. No task, plan, or named decision gives the apps a zone to pass, and this task's store takes the clock.
- Store the epoch milliseconds in the `date` column and let the screen format them. The legacy query filters `WaterLog.date` with the `ddMMyyyy` integer, and the store is the place that computes it.

## Stood on

- `docs/decisions/2026-11-27-clock-ids-locale-passed-in.md`
- `docs/decisions/2026-11-29-format-date-to-int-takes-calendar-fields.md`
- `docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md`
- CalorieCounter `LogWaterIntakeUseCase` stores `date` from `formatDateToInt`, and `WaterLog.createdAt` is epoch milliseconds.

## Supersedes

None.
