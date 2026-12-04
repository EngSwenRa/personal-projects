// Browser check of the whole flow on a phone-sized and a desktop-sized window.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { chromium } from 'playwright';
import { ADMIN, DESKTOP, PHONE, isoDay, signIn, startServer } from './server.js';

const server = await startServer(8091);
const base = server.base;
const browser = await chromium.launch({ channel: 'chrome' });
let checks = 0;

async function noSideScroll(page, label) {
  const size = await page.evaluate(() => ({
    scroll: document.documentElement.scrollWidth, client: document.documentElement.clientWidth,
    inner: window.innerWidth
  }));
  assert.ok(size.scroll <= size.client, `${label}: horizontal scroll ${size.scroll} > ${size.client}`);
  assert.equal(size.inner, page.viewportSize().width, `${label}: layout viewport widened`);
  checks++;
}

async function download(page, selector) {
  const [file] = await Promise.all([page.waitForEvent('download'), page.click(selector)]);
  return readFileSync(await file.path());
}

function watch(page, problems) {
  page.on('pageerror', (e) => problems.push(`page error: ${e.message}`));
  page.on('console', (m) => {
    if (m.type() === 'error' && !/status of 40[349]|ERR_INTERNET_DISCONNECTED/.test(m.text())) {
      problems.push(`console: ${m.text()} (${page.url()})`);
    }
  });
}

try {
  let day = 8;
  for (const [name, options] of [['phone', PHONE], ['desktop', DESKTOP]]) {
    const context = await browser.newContext(options);
    const page = await context.newPage();
    const problems = [];
    watch(page, problems);
    const date = isoDay(day++);

    await page.goto(`${base}/register`);
    await noSideScroll(page, `${name} register`);
    await page.fill('input[name=name]', 'عميل جديد');
    await page.fill('input[name=email]', `${name}@example.com`);
    await page.fill('input[name=password]', 'a-long-test-password');
    await page.click('main form button');
    await page.waitForURL(/registered/);
    await signIn(page, base, [`${name}@example.com`, 'a-long-test-password']);
    assert.equal(await page.getAttribute('html', 'dir'), 'rtl');
    await noSideScroll(page, `${name} pitches`);
    assert.equal(await page.locator('.pitch').count(), 3);
    if (name === 'phone') {
      assert.ok(await page.locator('#a2hs').isVisible(), 'install hint on iPhone');
      await page.click('#a2hs-close');
      assert.ok(!(await page.locator('#a2hs').isVisible()));
      assert.ok(await page.locator('.tabbar').isVisible());
    } else {
      assert.ok(await page.locator('.mainnav').isVisible());
      assert.ok(!(await page.locator('.tabbar').isVisible()));
    }

    // Step 2: day, time, duration, equipment; the total comes from the server.
    await page.click('.pitch >> nth=1');
    await page.click(`#dates a[data-date="${date}"]`);
    await page.waitForURL(new RegExp(date));
    await noSideScroll(page, `${name} booking`);
    await page.click('.slot:has(input[value="18"]) span');
    await page.click('.durations label:nth-child(2) span');
    await page.selectOption('select[name=eq_racket]', '1');
    await page.waitForFunction(() => document.getElementById('total').textContent.includes('280'));
    await page.selectOption('select[name=eq_padel-balls]', '2');
    await page.waitForFunction(() => document.getElementById('total').textContent.includes('300'));
    await noSideScroll(page, `${name} booking filled`);
    await page.click('#confirm');

    // Step 3: ticket.
    await page.waitForURL(/\/tickets\/\d+\?booked/);
    const ticket = page.url().split('?')[0];
    await page.waitForFunction(() => document.querySelector('img.qr').naturalWidth > 100);
    await noSideScroll(page, `${name} ticket`);
    const token = (await page.textContent('#token')).trim();
    const pdf = await download(page, 'a[href$="invoice.pdf"]');
    assert.equal(pdf.subarray(0, 4).toString(), '%PDF');
    const ics = await download(page, 'a[href$="calendar.ics"]');
    assert.match(ics.toString(), /BEGIN:VEVENT/);

    // The same hours are now shown as taken.
    await page.goto(`${base}/book/2?date=${date}`);
    assert.ok(await page.locator('.slot input[value="18"]').isDisabled());
    assert.ok(await page.locator('.slot input[value="19"]').isDisabled());

    // Language and dark theme, both remembered.
    await page.goto(`${base}/book`);
    await page.click('.lang-switch');
    await page.waitForFunction(() => document.documentElement.dir === 'ltr');
    await page.click('.settings summary');
    await noSideScroll(page, `${name} settings open`);
    await page.click('[data-theme-choice=dark]');
    await page.waitForFunction(() => document.documentElement.dataset.theme === 'dark');
    await page.reload();
    assert.equal(await page.getAttribute('html', 'lang'), 'en');
    assert.equal(await page.getAttribute('html', 'data-theme'), 'dark');
    assert.equal(await page.evaluate(() => getComputedStyle(document.body).backgroundColor), 'rgb(23, 19, 16)');
    assert.ok(await page.evaluate(async () => {
      await document.fonts.ready;
      return [...document.fonts].some((f) => f.family.includes('Readex') && f.status === 'loaded');
    }), 'self-hosted font loaded');
    for (const path of ['/book', `/book/1?date=${date}`, '/book/3', '/tickets', ticket.replace(base, '')]) {
      await page.goto(base + path);
      await noSideScroll(page, `${name} en dark ${path}`);
    }

    // "system" follows the device.
    await page.goto(`${base}/prefs?theme=system&back=/book`);
    await page.emulateMedia({ colorScheme: 'light' });
    assert.equal(await page.evaluate(() => getComputedStyle(document.body).backgroundColor), 'rgb(244, 234, 217)');
    await page.emulateMedia({ colorScheme: 'dark' });
    assert.equal(await page.evaluate(() => getComputedStyle(document.body).backgroundColor), 'rgb(23, 19, 16)');
    await page.emulateMedia({ colorScheme: 'light' });
    await page.goto(`${base}/prefs?lang=ar&back=/book`);

    // Cancel.
    await page.goto(ticket);
    page.once('dialog', (dialog) => dialog.accept());
    await page.click('.button.danger');
    await page.waitForURL(/cancelled/);
    assert.equal(await page.locator('img.qr').count(), 0);

    // Customers may not open the administration.
    assert.equal((await page.goto(`${base}/admin`)).status(), 403);
    await noSideScroll(page, `${name} 403`);

    // Service worker: static files only; offline shows the offline page.
    await page.goto(`${base}/tickets`);
    await page.evaluate(() => navigator.serviceWorker.ready);
    await page.reload();
    const cached = await page.evaluate(async () => {
      const urls = [];
      for (const key of await caches.keys()) {
        for (const request of await (await caches.open(key)).keys()) {
          urls.push(new URL(request.url).pathname);
        }
      }
      return urls;
    });
    assert.ok(cached.includes('/offline.html'));
    assert.ok(cached.every((p) => /^\/(offline\.html$|css\/|js\/|fonts\/|icons\/)/.test(p)), `cached: ${cached}`);
    await context.setOffline(true);
    await page.goto(`${base}/tickets`);
    assert.match(await page.textContent('main'), /You are offline/);
    await noSideScroll(page, `${name} offline`);
    await context.setOffline(false);
    await context.close();

    // Administrator, in both languages.
    const adminContext = await browser.newContext({ ...options, serviceWorkers: 'block' });
    const admin = await adminContext.newPage();
    watch(admin, problems);
    await signIn(admin, base, ADMIN);
    for (const lang of ['ar', 'en']) {
      await admin.goto(`${base}/prefs?lang=${lang}&back=/admin`);
      for (const path of ['/admin', '/admin/reservations', '/admin/reservations?show=all', '/admin/reports',
        '/admin/verify', `/admin/verify?token=${token}`, '/admin/customers']) {
        await admin.goto(base + path);
        await noSideScroll(admin, `${name} ${lang} ${path}`);
      }
    }
    await admin.goto(`${base}/admin/verify?token=${token}`);
    assert.match(await admin.textContent('.verdict'), /Booking cancelled/);
    await admin.goto(`${base}/admin/reports`);
    assert.equal(await admin.locator('svg.chart').count(), 3);
    assert.ok(await admin.locator('svg.chart rect.mark').count() > 10);
    const csv = await download(admin, 'a[href*="reports.csv"]');
    assert.deepEqual([...csv.subarray(0, 3)], [0xef, 0xbb, 0xbf]);
    await adminContext.close();

    assert.deepEqual(problems, [], `${name}: browser errors`);
    console.log(`${name}: full flow passed`);
  }
  console.log(`OK (${checks} horizontal-scroll checks)`);
} finally {
  await browser.close();
  server.stop();
}
