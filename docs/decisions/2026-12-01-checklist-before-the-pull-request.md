# The checklist passes before the pull request opens

## Decision

The author walks every line in `docs/REVIEW.md` before opening a pull request. The pull request body lists each line and the evidence. If any line fails, the author does not open the pull request. If the test the task requires cannot live in the Owns paths, the author commits an edit to those Owns paths in the task file first, then puts the test there. The task Status stays In progress until after merge. A GitHub job that never started because no hosted runner was acquired is rerun. That cancellation is not a failed checklist line.

## Why

Reviews stopped the next let's go on items the author could already see: a decision and the code in one commit, a file outside Owns, a device test that ran zero tests, and a cancelled runner treated as a product failure. The reviewer is the second reading of the checklist, not the first.

## Other ways

- Leave the checklist to the reviewer only. The author opens the pull request when a local command looks green. That is what happened, and each screen pull request stopped on one line.
- Open the pull request as a draft until the checklist passes. A draft is still an open pull request, and the next let's go reviews open pull requests.

## Stood on

- The user asked on 2026-12-01 that an agent check the checklist before opening a pull request.
- `docs/REVIEW.md` is already the checklist.
- `docs/WORKFLOW.md` already requires the task command to be green before the pull request.
- The macOS job on the Android water pull request requested `macos-latest`, received no runner, and ran no steps. Rerunning it produced a green check. The product tests had not failed.

## Supersedes

None. The pull request and the separate review in `docs/decisions/2026-11-27-team-loop.md` and `docs/decisions/2026-11-28-lets-go-chunk.md` stay. This adds the gate in front of that pull request.
