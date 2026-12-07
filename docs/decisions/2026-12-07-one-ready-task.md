# One Ready task, and it stays In progress until merge

## Decision

The words "let's go" do not start a chunk of tasks. When the user asks to build or continue, the session reads `docs/BOARD.md` and takes the lowest-numbered Ready task. It takes one task. It does not take a second. A task is In progress from the moment that work starts until its pull request is merged to `master`. A branch or an open pull request is In progress. The author does not mark it Done and does not merge it. A different session reviews it, merges it when `docs/REVIEW.md` passes and the GitHub checks are green, then sets Done. The pull request is not opened until the task's Done when commands are green locally, including a device or simulator run for a screen.

## Why

The chunk sent many tiny pull requests through a second session, and it stopped when a journey needed the installed app to change. The product plan is a short list of outcomes. The board still has to show Done, In progress, and Ready.

## Other ways

- Keep "let's go" taking every Ready task whose files do not overlap. That is the loop that finished the task list and left the phone on a stand-in screen.
- Let the author merge after local tests, with no second session. A missed checklist would land on `master` with no other reader.

## Stood on

- `docs/product-plan.md`
- `docs/REVIEW.md`
- `docs/decisions/2026-12-01-checklist-before-the-pull-request.md`

## Supersedes

`docs/decisions/2026-11-28-lets-go-chunk.md`.
