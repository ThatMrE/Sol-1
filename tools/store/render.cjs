#!/usr/bin/env node
/*
 * Store images, drawn from the same mockups as the site (tools/screens/screens.html):
 *
 *   fastlane/screenshots/en-US/          App Store, 6.9-inch iPhone: 1320 x 2868, full screen
 *   fastlane/metadata/android/en-US/images/
 *     phoneScreenshots/                  Google Play: 1080 x 1920 (9:16), the phone on the ground colour
 *     featureGraphic.jpg                 Google Play: 1024 x 500
 *     icon.png                           Google Play: 512 x 512
 *
 * JPEG everywhere except the icon: App Store screenshots may not carry an alpha channel.
 * Run from the repository root:  node tools/store/render.cjs
 */
const path = require('path');
const fs = require('fs');
const { chromium } = require('playwright');

const root = path.resolve(__dirname, '..', '..');
const screens = 'file://' + path.join(root, 'tools', 'screens', 'screens.html');
const iosOut = path.join(root, 'fastlane', 'screenshots', 'en-US');
const playOut = path.join(root, 'fastlane', 'metadata', 'android', 'en-US', 'images');

// Which mockup goes where, in store order. s6 is the iPhone lock screen, s3 the Android one.
const ios = [['s1', 'app'], ['s6', 'lock-screen'], ['s2', 'sheet'], ['s5', 'wallpaper'], ['s4', 'home-screen']];
const play = [['s1', 'app'], ['s3', 'lock-screen'], ['s5', 'wallpaper'], ['s2', 'sheet'], ['s4', 'home-screen']];

async function ready(page, url) {
  await page.goto(url);
  await page.waitForFunction(() => document.title === 'ready', { timeout: 20000 });
  await page.waitForTimeout(300);
}

(async () => {
  for (const d of [iosOut, path.join(playOut, 'phoneScreenshots')]) {
    fs.rmSync(d, { recursive: true, force: true });
    fs.mkdirSync(d, { recursive: true });
  }
  const browser = await chromium.launch({ args: ['--allow-file-access-from-files'] });

  // App Store: each phone in store mode is 440 x 956 points; at 3x that is 1320 x 2868.
  let page = await browser.newPage({ viewport: { width: 3200, height: 1100 }, deviceScaleFactor: 3 });
  await ready(page, screens + '?store');
  for (const [i, [id, name]] of ios.entries()) {
    const file = path.join(iosOut, `${i + 1}_iphone69_${name}.jpg`);
    await page.locator('#' + id).screenshot({ path: file, type: 'jpeg', quality: 92 });
    console.log(path.relative(root, file));
  }
  await page.close();

  // Google Play: the framed phone, centred on a 1080 x 1920 card.
  page = await browser.newPage({ viewport: { width: 2600, height: 1000 }, deviceScaleFactor: 2 });
  await ready(page, screens);
  const card = await browser.newPage({ viewport: { width: 1080, height: 1920 }, deviceScaleFactor: 1 });
  for (const [i, [id, name]] of play.entries()) {
    // transparent outside the phone's rounded corners, so the card's colour shows there
    const shot = (await page.locator('#' + id).screenshot({ omitBackground: true })).toString('base64');
    await card.setContent(`<body style="margin:0;background:#0d0f0b;width:1080px;height:1920px;display:grid;place-items:center">
      <img src="data:image/png;base64,${shot}" style="height:1760px;display:block"></body>`);
    await card.waitForTimeout(100);
    const file = path.join(playOut, 'phoneScreenshots', `${i + 1}_${name}.jpg`);
    await card.screenshot({ path: file, type: 'jpeg', quality: 92 });
    console.log(path.relative(root, file));
  }

  // Google Play feature graphic, 1024 x 500.
  const fg = await browser.newPage({ viewport: { width: 1024, height: 500 }, deviceScaleFactor: 1 });
  await ready(fg, 'file://' + path.join(__dirname, 'feature.html'));
  await fg.screenshot({ path: path.join(playOut, 'featureGraphic.jpg'), type: 'jpeg', quality: 92 });
  console.log('fastlane/metadata/android/en-US/images/featureGraphic.jpg');

  // Google Play icon: a 32-bit PNG, 512 x 512, full bleed (Play applies its own mask). Drawn on a
  // canvas, whose PNG export always has an alpha channel; a screenshot drops it when nothing is clear.
  const svg = fs.readFileSync(path.join(root, 'icon.svg'), 'utf8').replace(' rx="112"', '');
  const ic = await browser.newPage();
  const png = await ic.evaluate(async (src) => {
    const img = new Image();
    img.src = 'data:image/svg+xml;base64,' + btoa(unescape(encodeURIComponent(src)));
    await img.decode();
    const c = document.createElement('canvas');
    c.width = c.height = 512;
    c.getContext('2d').drawImage(img, 0, 0, 512, 512);
    return c.toDataURL('image/png').split(',')[1];
  }, svg);
  fs.writeFileSync(path.join(playOut, 'icon.png'), Buffer.from(png, 'base64'));
  console.log('fastlane/metadata/android/en-US/images/icon.png');

  await browser.close();
})();
