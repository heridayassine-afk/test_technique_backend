---
name: self-review
description: Critically review the work done so far (by the AI and the user) and produce a findings table with severity and fix. Use at the end of a cycle, before delivery, or when the user asks for a critical analysis.
---

# Self-review

Be specific and honest: name the commit, the file, the claim. Praise is limited to what is verified.

## Checklist
1. **Unmeasured claims**: in commit messages (`git log`), docs and notes, find every statement of a result
   ("same as before", "does not work", "N queries"). Was it run and observed? If not, measure it
   (skills `measure-baseline`, `test-report`) or reword it as "expected".
2. **TDD reality**: which tests were seen red before the code? Which were written after (characterization)?
   For the latter, was a mutation check done?
3. **Known limitations without a test**: every limitation listed in the docs or notes that is a bug
   should have a red test or an explicit decision.
4. **Broken rules**: plan mode respected? `ProAvailabilityServiceTest` untouched
   (`git diff 99f549f -- src/test/java/com/maiia/pro/service/ProAvailabilityServiceTest.java`)?
   `HELP.md` untouched?
5. **Decisions the AI made alone**: business rules not in the brief, technology choices, changes to test support files.
   The user must be able to defend each one: list justification and alternative.
6. **Late discoveries**: problems found only at run time that reading the code or the build files could have revealed.
7. **Code weaknesses**: performance (queries in loops, row-by-row deletes), unchecked casts, dead code,
   visibility wider than needed, tests slower than necessary.

## Output
| # | Finding | Severity (error / process / code) | Evidence | Fix |
|---|---|---|---|---|

Then propose an ordered fix list, and once the user chose:
- apply fixes with the `tdd-step` skill when behavior changes.
