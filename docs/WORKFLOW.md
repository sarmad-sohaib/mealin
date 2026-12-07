# Workflow

The board is the list. `docs/product-plan.md` is the product. `docs/PLAN.md` is the research record.

The words "let's go" do not start work. If the user says them, ask whether they want the next Ready task. Wait for the answer. Do not start a chunk.

## When the user asks to build or continue

Read `AGENTS.md`, `docs/product-plan.md`, `docs/REVIEW.md`, this file, and `docs/BOARD.md`.

If a pull request is open for an In progress task and this chat did not open it, you are the reviewer. Follow "Review and merge". Do not implement.

If none are waiting, take the lowest-numbered Ready task. Take one. Do not take a second, even when the files do not overlap. Do not start a Blocked task.

Set that task's Status to In progress and run `./scripts/regenerate-board.sh` before the first code edit. Status stays In progress until the pull request is merged to `master`.

Do only what that task's Done when list requires. Ask the user for a missing fact or credential and wait. Do not invent it.

## Test first

Branch from `master`: `task/NNN-slug`.

For a behavior change, commit the failing test first. Then implement. Do not squash.

Run every command in the task's Done when list on this machine. A screen or a journey runs on an emulator, the iOS Simulator, or a USB phone. If none is available, say so and do not open the pull request.

Walk every line in `docs/REVIEW.md`. If any line fails, stop. Do not open the pull request.

## The pull request

Push the branch and open one pull request. The body lists every checklist line and the evidence, including the commands and the results.

Then stop. Do not review your own pull request. Do not merge it. Do not set Status to Done.

No Firebase App Distribution. No TestFlight.

## Review and merge

A different session reviews the open pull requests, using `docs/REVIEW.md`. One reviewer per pull request. The reviewer does not implement the next task.

Merge in task-number order. Merge only when the checklist passes and the GitHub ubuntu and macos checks are green. Do not squash.

A GitHub job that never started because no hosted runner was acquired is rerun. That cancellation is not a failed checklist line.

After the merge, set the task's Status to Done and run `./scripts/regenerate-board.sh`. Set any task whose dependencies are all Done to Ready. Do not start those tasks.

## Tests

Shared rules:

```
./gradlew :sharedLogic:testAndroidHostTest :sharedLogic:iosSimulatorArm64Test
```

Android UI:

```
./gradlew :androidApp:connectedDebugAndroidTest
```

iOS UI: the `iosAppUITests` scheme on the iOS Simulator or a USB iPhone.

Watch the screen with the device tools. The test command itself stays Gradle or Xcode.
