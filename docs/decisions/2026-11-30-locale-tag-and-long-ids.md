# Locale is a language tag and ids are longs

## Decision

The locale passed into shared code is `AppLocale`, one BCP 47 language tag string. The id generator is `IdGenerator`, a function that returns a `Long`. Composition roots pass an incrementing generator whose first value is 100001. Tests pass their own function.

## Why

`docs/decisions/2026-11-27-clock-ids-locale-passed-in.md` says the composition root passes a locale and an id generator, and it does not name the types. A language tag is the string both apps can pass without a platform type in `commonMain`. Android already has `Locale.toLanguageTag()`. Task 031 stores a language code such as `es`, which is a BCP 47 tag. Custom food ids are integers. Catalog ids occupy 1 through 100000, and the first custom id is 100001. A function that returns `Long` is what a test forces to 50.

## Other ways

- Pass `java.util.Locale` and `NSLocale` through `expect`/`actual`. `docs/decisions/2026-11-27-expect-actual-catalog-copy.md` allows `expect`/`actual` only for the catalog copy, and `commonMain` cannot import those platform types.
- Return UUID strings. Catalog ids and custom-food ids are integers, and a string cannot be the `foodId` task 026 compares with 50 and with 100001.

## Stood on

- `docs/decisions/2026-11-27-clock-ids-locale-passed-in.md`
- `docs/decisions/2026-11-27-expect-actual-catalog-copy.md`
- `docs/decisions/2026-11-27-strings-stay-in-the-apps.md`. Task 031 persists a language code. The app applies it to its own resources.
- `docs/tasks/026-custom-food-and-meals.md`. The first custom id is 100001, and a generator that returns 50 fails the insert.

## Supersedes

None.
