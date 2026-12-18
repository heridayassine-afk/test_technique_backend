// Headless check of the running client (localhost:3000) against the API (localhost:8080).
// Usage: node e2e-check.js <output dir> [practitioner label] [patient label]
const { chromium } = require('playwright');

const OUT = process.argv[2] || '.';
const PRACTITIONER = process.argv[3] || 'practitioner2 maiia';
const PATIENT = process.argv[4] || 'patient_1 maiia';
const API = 'http://localhost:8080';

(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1400, height: 1000 }, deviceScaleFactor: 2 });
  const apiCalls = [];
  const consoleErrors = [];
  page.on('console', (m) => { if (m.type() === 'error') consoleErrors.push(m.text().slice(0, 160)); });
  page.on('pageerror', (e) => consoleErrors.push(`pageerror: ${e.message.slice(0, 160)}`));
  page.on('response', (r) => {
    if (r.url().startsWith(API)) apiCalls.push(`${r.request().method()} ${r.url().slice(API.length)} -> ${r.status()}`);
  });
  page.on('requestfailed', (r) => {
    if (r.url().startsWith(API)) apiCalls.push(`${r.method()} ${r.url().slice(API.length)} -> FAILED (${r.failure()?.errorText}); check the real status with curl`);
  });

  await page.goto('http://localhost:3000/', { waitUntil: 'networkidle' });
  await page.screenshot({ path: `${OUT}/1-home.png`, fullPage: true });

  // Screenshot the availabilities BEFORE clicking a slot: the slot buttons have no type="button",
  // so clicking one submits the form and resets it.
  await page.goto('http://localhost:3000/appointments', { waitUntil: 'networkidle' });
  await page.selectOption('select[name="practitionerId"]', { label: PRACTITIONER });
  await page.selectOption('select[name="patientId"]', { label: PATIENT });
  await page.waitForSelector('.day h2', { timeout: 15000 });
  const days = await page.$$eval('.day', (ds) => ds.map((d) => `${d.querySelector('h2').textContent}: ${d.querySelectorAll('button').length} slots`));
  await page.locator('.appointment__form').screenshot({ path: `${OUT}/2-availabilities.png` });

  await page.locator('.day button').nth(1).click();
  await page.waitForTimeout(1500);
  await page.screenshot({ path: `${OUT}/3-after-slot-click.png` });

  await page.goto('http://localhost:3000/timeslots', { waitUntil: 'networkidle' });
  await page.waitForTimeout(1000);
  await page.screenshot({ path: `${OUT}/4-timeslots.png` });

  console.log(JSON.stringify({ practitioner: PRACTITIONER, days, apiCalls, consoleErrors }, null, 2));
  await browser.close();
})().catch((e) => { console.error(e); process.exit(1); });
