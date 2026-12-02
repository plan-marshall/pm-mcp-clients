import { defineConfig, devices } from '@playwright/test';
import { fileURLToPath } from 'node:url';
import { appDependencyMismatches, appDependencyMismatchMessage } from './scripts/fresh-state.js';
import { BASE_URL, WEB_PORT } from './tests/helpers/ports.js';

const customPortsPassed = Boolean(process.env.PM_WEB_PORT || process.env.PM_MOCK_WEB_PORT);
const includeThemeReadability =
  process.env.PM_E2E_INCLUDE_THEME === '1' ||
  process.argv.some((arg) => arg === '--project=theme-readability' || arg === 'theme-readability');

if (includeThemeReadability) {
  process.env.PM_E2E_INCLUDE_THEME = '1';
}

const projects = [
  {
    name: 'chromium',
    testIgnore: /theme-readability\.spec\.js/,
    use: { ...devices['Desktop Chrome'] },
  },
];

if (includeThemeReadability) {
  projects.push({
    name: 'theme-readability',
    testMatch: /theme-readability\.spec\.js/,
    use: { ...devices['Desktop Chrome'] },
  });
}

// Playwright starts the webServer before the global setup runs, so the tree Vite is started from
// is checked here: a pm-web-app/node_modules that does not match its lock stops the run before
// Vite fails on a missing import instead.
const appMismatches = appDependencyMismatches(
  fileURLToPath(new URL('../pm-web-app', import.meta.url)),
);
if (appMismatches.length > 0) {
  throw new Error(appDependencyMismatchMessage(appMismatches));
}

export default defineConfig({
  testDir: './tests',
  fullyParallel: false,
  workers: 1,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  timeout: 30000,
  use: {
    baseURL: BASE_URL,
    trace: 'on-first-retry',
  },
  globalSetup: './global-setup.js',
  webServer: {
    command: `npm run dev --prefix ../pm-web-app -- --port ${WEB_PORT}`,
    port: WEB_PORT,
    reuseExistingServer: !process.env.CI && !customPortsPassed,
    timeout: 30000,
  },
  projects,
});
