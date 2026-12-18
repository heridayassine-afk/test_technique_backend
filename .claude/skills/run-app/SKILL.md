---
name: run-app
description: Start the backend and the Next.js client, check them in a headless browser, report what works with real HTTP statuses, then stop only the processes started. Use when asked to run the project or to confirm a change in the real app.
---

# Run the app

## 1. Backend
```bash
LOG=<scratch dir>/backend.log
nohup ./gradlew bootRun --console=plain > "$LOG" 2>&1 & echo $! > <scratch dir>/backend.pid
for i in $(seq 1 60); do curl -s -o /dev/null localhost:8080/practitioners && break; sleep 2; done
```
Expected: 5 practitioners, availabilities generated at startup (e.g. 88 for practitioner 2).

## 2. Client
```bash
cd client && yarn install --frozen-lockfile --non-interactive
```
- `403` to `cdn.ampproject.org` during install is harmless.
- **Node.js 16 is required** (Next.js 10). Check `node -v`; if it is 17 or later, run:
  ```bash
  nohup npx -y -p node@16 -c 'yarn dev' > <scratch dir>/frontend.log 2>&1 & echo $! > <scratch dir>/frontend.pid
  ```
  Wait until `curl -s -o /dev/null -w '%{http_code}' localhost:3000` returns 200.
- Do not modify the project to make it start (no dependency upgrade, no config change) without asking.

## 3. Browser check
```bash
node .claude/skills/run-app/e2e-check.js <output dir>
```
The script opens `/` and `/appointments`, selects a practitioner and a patient, screenshots the availabilities,
then submits a slot and opens `/timeslots`. It prints the days and slot counts, every call to the API with
its status, and browser console errors.

Read the screenshots before describing them.

## 4. Real statuses behind browser errors
A browser "CORS" error can hide a 404/405: the error response has no CORS headers. Always confirm with curl:
```bash
curl -s -o /dev/null -w '%{http_code}\n' -X POST -H 'Content-Type: application/json' \
  -d '{"practitionerId":2,"patientId":1,"startDate":"2021-02-08T08:15:00","endDate":"2021-02-08T08:30:00"}' \
  localhost:8080/appointments
curl -s -o /dev/null -w '%{http_code}\n' localhost:8080/timeslots
```

## 5. Report
A table: feature → works / fails, with the observed status and the reason.

## 6. Stop only what you started
Kill by the recorded PIDs, not by name patterns (a pattern can miss, or hit another process):
- client: the PID in `frontend.pid` and all its descendants (`pgrep -P` recursively: npx, yarn, next);
- backend: the PID in `backend.pid` (the Gradle client) and the `com.maiia.pro.ProApplication` JVM, which is
  a child of the Gradle daemon, not of that PID: check with `ps` that it is the one started here.

Then confirm both ports answer `000`.
