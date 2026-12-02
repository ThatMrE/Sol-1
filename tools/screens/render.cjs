#!/usr/bin/env node
/*
 * Renders tools/screens/screens.html to images:
 *   assets/screens/01-plant.webp ... 05-home-screen.webp   one phone each, transparent corners
 *   assets/screens/showcase.webp                           all five in a strip with captions
 *
 * Needs Playwright with Chromium:  npm i playwright && npx playwright install chromium
 * Run from the repository root:    node tools/screens/render.cjs
 */
const path = require('path');
const fs = require('fs');
const { chromium } = require('playwright');

const names = ['01-plant', '02-set-day-one', '03-lock-screen', '04-pick-tracker', '05-home-screen'];
const root = path.resolve(__dirname, '..', '..');
const out = path.join(root, 'assets', 'screens');

async function toWebp(page, png, quality) {
  return page.evaluate(async ([b64, q]) => {
    const img = new Image();
    img.src = 'data:image/png;base64,' + b64;
    await img.decode();
    const c = document.createElement('canvas');
    c.width = img.width;
    c.height = img.height;
    c.getContext('2d').drawImage(img, 0, 0);
    return c.toDataURL('image/webp', q).split(',')[1];
  }, [png.toString('base64'), quality]);
}

(async () => {
  fs.mkdirSync(out, { recursive: true });
  const browser = await chromium.launch({ args: ['--allow-file-access-from-files'] });
  const page = await browser.newPage({ viewport: { width: 2500, height: 1100 }, deviceScaleFactor: 2 });
  page.on('pageerror', (e) => console.error('PAGEERROR', e.message));
  await page.goto('file://' + path.join(__dirname, 'screens.html'));
  await page.waitForFunction(() => document.title === 'ready', { timeout: 20000 });
  await page.waitForTimeout(400);

  for (let i = 0; i < names.length; i++) {
    const box = await page.locator('#s' + (i + 1) + ' .phone').boundingBox();
    const clip = { x: box.x - 4, y: box.y - 4, width: box.width + 16, height: box.height + 16 };
    const png = await page.screenshot({ clip, omitBackground: true });
    const webp = await toWebp(page, png, 0.88);
    fs.writeFileSync(path.join(out, names[i] + '.webp'), Buffer.from(webp, 'base64'));
    console.log(names[i], Math.round(webp.length * 0.75 / 1024) + ' KB');
  }

  await page.evaluate(() => { document.getElementById('strip').style.background = '#0b0e09'; });
  const png = await page.locator('#strip').screenshot();
  const webp = await toWebp(page, png, 0.86);
  fs.writeFileSync(path.join(out, 'showcase.webp'), Buffer.from(webp, 'base64'));
  console.log('showcase', Math.round(webp.length * 0.75 / 1024) + ' KB');
  await browser.close();
})();
