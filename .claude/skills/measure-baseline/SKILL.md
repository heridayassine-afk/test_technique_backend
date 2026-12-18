---
name: measure-baseline
description: Measure how an older commit behaves (tests, startup) in a separate git worktree, with the JDK it needs, and compare it with the current state. Use before claiming "same as before" or "this used to fail" in a commit message or a doc.
---

# Measure a baseline

A statement like "test results are the same as before the upgrade" must come from a run, not from reasoning.

## Steps
1. Pick the commit (e.g. `99f549f`, the project as delivered) and the JDK it needs:
   | Commits | Build | JDK |
   |---|---|---|
   | `99f549f` (as delivered) | Gradle 6.7.1 | 11 (Gradle 6.7 does not start on JDK ≥ 16) |
   | from `29d58ff` (upgrade) | Gradle 9 | 21 |
2. Make sure the JDK exists: `ls /usr/lib/jvm`. If missing, install it (e.g. `apt-get install -y openjdk-11-jdk-headless`),
   then check the **default** `java -version` did not change.
3. Check out the commit in a separate folder; the working copy is not touched:
   ```bash
   git worktree add --detach <scratch dir>/baseline <commit>
   ```
4. Run it with the right JDK, without a daemon:
   ```bash
   cd <scratch dir>/baseline
   JAVA_HOME=/usr/lib/jvm/java-11-openjdk-amd64 ./gradlew test --console=plain --no-daemon > <scratch dir>/baseline.log 2>&1
   ```
5. Summarize both sides with the `test-report` skill and compare test by test, including the failure messages.
6. Remove the worktree:
   ```bash
   git worktree remove --force <scratch dir>/baseline
   git worktree list
   ```
7. Write the result as measured facts ("9 tests, same 2 green, same 7 assertion messages").
