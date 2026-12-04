// Starts the packaged application on a fresh demo data directory.
import { spawn } from 'node:child_process';
import { mkdtempSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

export async function startServer(port) {
  const data = mkdtempSync(join(tmpdir(), 'pitch-e2e-'));
  const jar = fileURLToPath(new URL('../target/app.jar', import.meta.url));
  const child = spawn('java', ['-jar', jar], {
    env: { ...process.env, PORT: String(port), DATA_DIR: data, DEMO_MODE: 'true' },
    stdio: ['ignore', 'ignore', 'inherit']
  });
  const base = `http://localhost:${port}`;
  const stop = () => {
    child.kill();
    rmSync(data, { recursive: true, force: true });
  };
  for (let i = 0; i < 120; i++) {
    try {
      if ((await fetch(`${base}/actuator/health`)).ok) {
        return { base, stop };
      }
    } catch {
      // not listening yet
    }
    await new Promise((resolve) => setTimeout(resolve, 500));
  }
  stop();
  throw new Error('The application did not start; run ./mvnw verify first');
}

export const PHONE = {
  viewport: { width: 390, height: 844 },
  isMobile: true,
  hasTouch: true,
  deviceScaleFactor: 2,
  userAgent: 'Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Mobile/15E148 Safari/604.1'
};
export const DESKTOP = { viewport: { width: 1280, height: 800 } };

export const CUSTOMER = ['customer@demo.example', 'DemoCustomer#2026'];
export const ADMIN = ['admin@demo.example', 'DemoAdmin#2026'];

export async function signIn(page, base, [email, password]) {
  await page.goto(`${base}/login`);
  await page.fill('input[name=email]', email);
  await page.fill('input[name=password]', password);
  await Promise.all([page.waitForURL((url) => !url.pathname.startsWith('/login')), page.click('main form button')]);
}

export function isoDay(offset) {
  const riyadh = new Date(Date.now() + 3 * 3600_000 + offset * 86400_000);
  return riyadh.toISOString().slice(0, 10);
}
