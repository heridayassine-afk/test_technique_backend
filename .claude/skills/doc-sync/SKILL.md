---
name: doc-sync
description: Update docs/ARCHITECTURE.md so it matches the code. Use after any change to behavior, API, rules, tests or known limitations.
---

# Doc sync

`docs/ARCHITECTURE.md` describes the current state of the project. Business rules are referenced as `BR-xx`.

## Steps
1. Decide which sections the change touches. Typical mapping:
   - new or changed endpoint → §4 (API table)
   - business rule → §5 (rule table, algorithm, examples)
   - new test class → §6 (every class under `src/test` must appear in the table)
   - limitation fixed → remove its row from §7; new limitation → add a row
   Keep the document short: it describes the current state, not the history (that is in git).
2. Apply the edit. Prefer exact, unique replacements (a Python script asserting each `old` string occurs once)
   over `sed` on whole lines.
3. If the doc has a translation, apply the same edit to it and check that both share the same skeleton:
   ```bash
   python3 -I .claude/skills/doc-sync/doc_parity.py docs/ARCHITECTURE.md <translation.md>
   ```
4. Commit `docs/ARCHITECTURE.md` (and the README if needed). State in the message what changed and why.
5. Never write in the doc something that was not run and observed (status, counts, behavior).
