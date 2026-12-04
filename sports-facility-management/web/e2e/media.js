// Regenerates the screenshots and the demo video in ../../docs. Needs ffmpeg and pdftoppm.
import { execFileSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, rmSync, statSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { chromium } from 'playwright';
import { ADMIN, CUSTOMER, DESKTOP, PHONE, isoDay, signIn, startServer } from './server.js';

const docs = fileURLToPath(new URL('../../docs', import.meta.url));
const shots = join(docs, 'screenshots');
mkdirSync(shots, { recursive: true });
const work = mkdtempSync(join(tmpdir(), 'pitch-media-'));
const server = await startServer(8092);
const base = server.base;
const browser = await chromium.launch({ channel: 'chrome' });
const noHint = () => localStorage.setItem('a2hs-dismissed', '1');

async function open(options) {
  const context = await browser.newContext(options);
  await context.addInitScript(noHint);
  return { context, page: await context.newPage() };
}

async function ready(page) {
  await page.waitForLoadState('networkidle');
  await page.evaluate(() => document.fonts.ready);
}

async function shot(page, name, fullPage = false) {
  await ready(page);
  await page.screenshot({ path: join(shots, `${name}.png`), fullPage, scale: 'css' });
}

async function fill(page, date) {
  await page.click(`#dates a[data-date="${date}"]`);
  await page.waitForURL(new RegExp(date));
  await page.click('.slot:has(input[value="19"]) span');
  await page.click('.durations label:nth-child(2) span');
  await page.selectOption('select[name=eq_racket]', '1');
  await page.waitForFunction(() => document.getElementById('total').textContent.includes('280'));
}

try {
  // Phone, Arabic.
  const phone = await open(PHONE);
  let page = phone.page;
  await signIn(page, base, CUSTOMER);
  await shot(page, 'mobile-ar-step1');
  await page.goto(`${base}/book/2`);
  await fill(page, isoDay(9));
  await page.setViewportSize({ width: 390, height: 1190 });
  await page.evaluate(() => window.scrollTo(0, 0));
  await shot(page, 'mobile-ar-step2');
  await page.setViewportSize(PHONE.viewport);
  await page.click('#confirm');
  await page.waitForURL(/booked/);
  await page.waitForFunction(() => document.querySelector('img.qr').naturalWidth > 100);
  await shot(page, 'mobile-ar-step3');
  const [file] = await Promise.all([page.waitForEvent('download'), page.click('a[href$="invoice.pdf"]')]);
  await file.saveAs(join(work, 'invoice.pdf'));
  execFileSync('pdftoppm', ['-r', '90', '-png', '-singlefile', join(work, 'invoice.pdf'), join(shots, 'invoice')]);
  await page.goto(`${base}/prefs?theme=dark&back=/book/1`);
  await page.goto(`${base}/book/1?date=${isoDay(2)}`);
  await shot(page, 'mobile-ar-dark');
  await phone.context.close();

  // Desktop booking and administration.
  const desktop = await open(DESKTOP);
  page = desktop.page;
  await signIn(page, base, CUSTOMER);
  await page.goto(`${base}/book/2`);
  await fill(page, isoDay(3));
  await page.evaluate(() => window.scrollTo(0, 0));
  await shot(page, 'desktop-booking', true);
  await desktop.context.close();
  const admin = await open(DESKTOP);
  await signIn(admin.page, base, ADMIN);
  await admin.page.goto(`${base}/admin/reports`);
  await shot(admin.page, 'admin-reports', true);
  await admin.context.close();

  // Demo video on the phone.
  const film = await open({ ...PHONE, deviceScaleFactor: 1, recordVideo: { dir: work, size: PHONE.viewport } });
  page = film.page;
  const pause = (ms = 1100) => page.waitForTimeout(ms);
  await page.goto(`${base}/login`);
  await ready(page);
  await pause();
  await page.locator('input[name=email]').pressSequentially(CUSTOMER[0], { delay: 35 });
  await page.locator('input[name=password]').pressSequentially(CUSTOMER[1], { delay: 35 });
  await page.click('main form button');
  await page.waitForURL(/\/book/);
  await pause(1600);
  await page.click('.pitch >> nth=1');
  await pause();
  await page.click(`#dates a[data-date="${isoDay(6)}"]`);
  await pause();
  await page.click('.slot:has(input[value="19"]) span');
  await pause(700);
  await page.locator('.durations').scrollIntoViewIfNeeded();
  await page.click('.durations label:nth-child(2) span');
  await pause(700);
  await page.selectOption('select[name=eq_racket]', '2');
  await page.locator('#confirm').evaluate((e) => e.scrollIntoView({ behavior: 'smooth', block: 'center' }));
  await pause(1600);
  await page.click('#confirm');
  await page.waitForURL(/booked/);
  await pause(2200);
  await page.evaluate(() => window.scrollTo({ top: 600, behavior: 'smooth' }));
  await pause(1500);
  await page.evaluate(() => window.scrollTo({ top: 0, behavior: 'smooth' }));
  await pause(600);
  await page.click('.settings summary');
  await pause(700);
  await page.click('[data-theme-choice=dark]');
  await pause(1500);
  await page.click('.lang-switch');
  await pause(1800);
  await page.click('.tabbar a[href="/tickets"]');
  await pause(2000);
  const video = page.video();
  await film.context.close();
  const raw = await video.path();
  const mp4 = join(docs, 'demo.mp4');
  const gif = join(docs, 'demo.gif');
  execFileSync('ffmpeg', ['-y', '-loglevel', 'error', '-i', raw, '-vf', 'scale=390:844,fps=25', '-c:v', 'libx264',
    '-crf', '27', '-preset', 'slow', '-pix_fmt', 'yuv420p', '-movflags', '+faststart', '-an', mp4]);
  execFileSync('ffmpeg', ['-y', '-loglevel', 'error', '-i', mp4, '-vf',
    'fps=6,scale=240:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=96[p];[b][p]paletteuse=dither=bayer:bayer_scale=4',
    gif]);
  console.log(`demo.mp4 ${statSync(mp4).size} bytes, demo.gif ${statSync(gif).size} bytes`);
} finally {
  await browser.close();
  server.stop();
  rmSync(work, { recursive: true, force: true });
}
