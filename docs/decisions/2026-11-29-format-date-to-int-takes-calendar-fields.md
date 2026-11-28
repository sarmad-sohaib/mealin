# formatDateToInt takes a day, a month, and a year

## Decision

`formatDateToInt` takes the calendar day, month, and year as `Int` arguments and returns the `ddMMyyyy` value as an `Int`. Day and month are written as two digits, then that text is read as an `Int`. The function does not take epoch milliseconds, and this task does not add a date library.

## Why

CalorieCounter formats a `java.util.Date` with `SimpleDateFormat("ddMMyyyy")` and parses that text to an `Int`. `commonMain` cannot import `java.util.Date` or `SimpleDateFormat` and still compile for iOS. Day, month, and year are the calendar fields that pattern prints, so the function does not need a time zone. A leading zero on the day does not survive the conversion to `Int`, which is the legacy return value. Task 013 adds kotlinx-datetime. This task does not edit `gradle/libs.versions.toml`.

## Other ways

- Take epoch milliseconds and format them in a chosen time zone. No task, plan, parity note, or named decision states that zone. `millisToDate` is the legacy function that needs it, and this task leaves `millisToDate` out.
- Add `kotlinx-datetime` and take a `LocalDate`. Task 013 owns that dependency, and this task does not add a Gradle library.

## Stood on

- CalorieCounter `common/src/main/java/com/qg/caloriecounter/common/DateMathExtensions.kt` formats with `SimpleDateFormat("ddMMyyyy", Locale.getDefault())` and returns that text as an `Int`.
- `docs/decisions/2026-11-27-kotlinx-datetime-serialization-ktor.md` assigns kotlinx-datetime to task 013 and says `gradle/libs.versions.toml` does not yet list it.
- `docs/decisions/2026-11-27-clock-ids-locale-passed-in.md` says shared code does not read the platform locale. `Locale.getDefault()` is that read.
- `docs/tasks/010-nutrition-math.md` says date results are integers and pairs, computed without `java.util.Date`, and this task does not edit the version catalog.

## Supersedes

None.
