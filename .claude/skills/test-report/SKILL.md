---
name: test-report
description: Run the Gradle test suite and print a reliable per-test RED/GREEN summary from the JUnit XML reports. Use whenever test results are reported to the user or written in a commit message.
---

# Test report

Do not hand-roll a summary script each time: the first ad-hoc one reported every test as green
(an `xml.etree` element with no children is falsy, so `failure or error` was always false).
Use the script shipped with this skill.

## Steps
1. Run the tests (the task fails when a test fails; that is fine, the reports are still written):
   ```bash
   ./gradlew test --console=plain -q > /dev/null 2>&1
   ```
   For a subset: `./gradlew test --tests '*ProAvailabilityServiceAdditionalTest'`.
   Reports from a previous run of other classes stay in the folder; run the full suite before quoting a global score.
2. Summarize:
   ```bash
   python3 -I .claude/skills/test-report/test_report.py build/test-results/test
   ```
3. Cross-check the total with Gradle's own line (`N tests completed, M failed`) when the build fails.
4. If nothing compiles, the script finds no report: look for `error:` in the Gradle output instead.

## Output
```
GREEN ProAvailabilityServiceTest.generateAvailabilities()
RED   ProAvailabilityServiceTest.checkAvailabilitiesAreNotDuplicated() | AssertionFailedError: expected: <4> but was: <8>
-- 1 green / 2
```
