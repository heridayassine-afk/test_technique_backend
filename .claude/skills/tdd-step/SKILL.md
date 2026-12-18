---
name: tdd-step
description: Run one TDD step (red, green, refactor) on this project and commit it. Use for any behavior change or bug fix in the backend, and when adding tests.
---

# TDD step

One step = one behavior. Keep the diff small enough to be read on its own.

## 1. Red — observe the failure
1. Write or pick the test that describes the behavior. Never edit `ProAvailabilityServiceTest` (see `CLAUDE.md`); put new cases in another class.
2. Run only that test and **see it fail for the expected reason** (assertion message, not a compilation or context error):
   ```bash
   ./gradlew test --tests '*ClassName.methodName'
   ```
3. If it passes already, say so: the test is a characterization test, not TDD (see step 5).

## 2. Green — minimal code
4. Write the smallest change that makes the test pass. Do not anticipate later rules.

## 3. Full suite
5. Run the whole suite and summarize it with the `test-report` skill.
6. Report a table: test → RED / GREEN, before and after.
7. If a previously green test turned red, state whether the regression is **expected** (and which next step fixes it) or a bug to fix now.

## 4. Refactor (optional, separate step)
8. Change structure only. The suite must stay green; report the score.

## 5. Tests written after the code
If tests are added after the implementation (they pass at once), check that they can fail:
- introduce one deliberate bug at a time (e.g. remove a truncation, remove a delete), run the new tests, note which fail;
- restore the code with `git checkout -- <file>` and confirm `git status` shows only the intended changes;
- a mutation that breaks nothing is either a test gap or an equivalent mutation: explain which.

## 6. Commit
9. Commit only the files of this step, with a conventional message (`feat|fix|refactor|test(scope): <what>`) saying what changed and why.
10. Before committing, check that only the intended files are staged (`git status --short`).
