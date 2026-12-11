const { chromium } = require('playwright');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const BASE_URL = (process.env.BASE_URL || 'http://127.0.0.1:8765').replace(/\/$/, '');
const SCREENSHOT_DIR = process.env.SCREENSHOT_DIR || '';

const ROUTES = [
  'index.html',
  'lore.html',
  'factions.html',
  'cards.html',
  'learn.html',
  'tutorial.html',
  'learn-games.html',
  'rules.html',
  'quiz.html'
];

const SHOT_ROUTES = ['index.html', 'cards.html', 'factions.html', 'lore.html', 'rules.html'];

(async () => {
  if (SCREENSHOT_DIR) fs.mkdirSync(SCREENSHOT_DIR, { recursive: true });
  const launchOpts = process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH
    ? { executablePath: process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH }
    : {};
  const browser = await chromium.launch(launchOpts);
  try {
    for (const viewport of [
      { name: 'desktop', width: 1440, height: 900 },
      { name: 'mobile', width: 390, height: 844 }
    ]) {
      const page = await browser.newPage({ viewport: { width: viewport.width, height: viewport.height } });
      const errors = [];
      page.on('pageerror', err => errors.push(err.message));

      for (const route of ROUTES) {
        await page.goto(`${BASE_URL}/${route}`, { waitUntil: 'networkidle' });
        await page.locator('main').waitFor();
        const overflow = await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth + 1);
        assert(overflow, `${route} horizontal overflow at ${viewport.name}`);
        if (SCREENSHOT_DIR && SHOT_ROUTES.includes(route)) {
          const stem = route.replace(/\.html$/, '');
          await page.screenshot({
            path: path.join(SCREENSHOT_DIR, `${stem}-${viewport.name}.png`),
            fullPage: false
          });
        }
      }

      // 1. Home interactive 5-faction showcase + hero card modal
      await page.goto(`${BASE_URL}/index.html`, { waitUntil: 'networkidle' });
      await page.locator('.faction-tab[data-faction-code="GREEN"]').click();
      assert.match(await page.locator('#faction-stage').textContent(), /No body is owed to anyone/i);
      await page.locator('.hero-fan [data-open-card]').first().click();
      await page.locator('#card-modal.is-open').waitFor();
      await page.keyboard.press('Escape');
      await page.locator('#card-modal.is-open').waitFor({ state: 'hidden' });

      // 2. Lore interactive faction filter tabs & 15 character dossiers
      await page.goto(`${BASE_URL}/lore.html`, { waitUntil: 'networkidle' });
      assert.equal(await page.locator('.character-card:not([hidden])').count(), 15);
      await page.locator('.lore-filter-btn[data-faction-filter="aegis"]').click();
      assert.equal(await page.locator('.character-card:not([hidden])').count(), 3);
      assert.match(await page.locator('#oren-vale').textContent(), /Edda Vale/);
      await page.locator('.lore-filter-btn[data-faction-filter="all"]').click();
      assert.equal(await page.locator('.character-card:not([hidden])').count(), 15);

      // 3. Card Gallery: search, hybrid mode, reset, and Transform pair modal
      await page.goto(`${BASE_URL}/cards.html`, { waitUntil: 'networkidle' });
      await page.locator('[data-card-id]').first().waitFor();
      await page.locator('#faction-match').selectOption('hybrid');
      assert((await page.locator('[data-card-id]').count()) > 0, 'hybrid filter should return dual-faction cards');
      await page.locator('#reset-filters').click();
      await page.locator('#card-search').fill('zzzz-no-card');
      await page.getByText('No cards match. Try clearing filters.').waitFor();
      await page.locator('#reset-filters').click();
      await page.locator('#card-search').fill('Alpha Predator');
      await page.locator('[data-card-id="base.AlphaPredator"]').click();
      await page.locator('#card-modal.is-open').waitFor();
      await page.locator('[data-transform="base.ApexPredator"]').click();
      assert.match(await page.locator('#modal-title').textContent(), /Apex Predator/i);
      await page.keyboard.press('Escape');
      await page.locator('#card-modal.is-open').waitFor({ state: 'hidden' });

      // 4. Tutorial interactive widgets
      await page.goto(`${BASE_URL}/tutorial.html`, { waitUntil: 'networkidle' });
      await page.locator('[data-study-action]').click();
      assert.match(await page.locator('[data-study-state]').textContent(), /3 \/ 3/);
      await page.locator('[data-study-reset]').click();
      assert.match(await page.locator('[data-study-state]').textContent(), /2 \/ 2/);
      await page.locator('[data-shield-action]').click();
      assert.match(await page.locator('[data-shield-state]').textContent(), /Health: 4/);

      assert.deepEqual(errors, [], `Page errors on ${viewport.name}: ${errors.join('; ')}`);
      await page.close();
      console.log(`Passed viewport ${viewport.name} (${viewport.width}x${viewport.height})`);
    }
  } finally {
    await browser.close();
  }
})().catch(err => {
  console.error(err);
  process.exitCode = 1;
});
