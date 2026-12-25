// Turns look/icons/*/icon.svg into icon.png (192 px) plus one contact sheet. Needs Playwright.
const { chromium } = require('playwright'); const fs = require('fs'); const path = require('path');
(async () => {
  const dir = path.join(__dirname, '..', 'look', 'icons');
  const apps = fs.readdirSync(dir).filter(a => fs.existsSync(path.join(dir, a, 'icon.svg')));
  const b = await chromium.launch(); const p = await b.newPage({ viewport: { width: 192, height: 192 } });
  for (const a of apps) {
    await p.setContent(`<style>body{margin:0}svg{display:block;width:192px}</style>` + fs.readFileSync(path.join(dir, a, 'icon.svg')));
    await p.screenshot({ path: path.join(dir, a, 'icon.png'), omitBackground: true });
    // the symbol alone, for places that paint the picture in one colour
    await p.setContent(`<style>body{margin:0}svg{display:block;width:192px}</style>` +
      fs.readFileSync(path.join(dir, a, 'icon.svg'), 'utf8').replace(/<rect [^>]*fill="url\(#g\)"\/>/, '').replace('viewBox="18 18 72 72"', 'viewBox="28 28 52 52"'));
    await p.screenshot({ path: path.join(dir, a, 'symbol.png'), omitBackground: true });
  }
  await p.setViewportSize({ width: 960, height: 560 });
  await p.setContent(`<style>body{margin:0;display:grid;grid-template-columns:repeat(6,1fr);background:linear-gradient(90deg,#fff 50%,#111 50%);font:14px sans-serif;color:#888;text-align:center}div{padding:16px}svg{width:100px}</style>` +
    apps.map(a => `<div>${fs.readFileSync(path.join(dir, a, 'icon.svg'), 'utf8').replaceAll('id="g"', `id="g-${a}"`).replaceAll('url(#g)', `url(#g-${a})`)}<br>${a}</div>`).join(''));
  await p.screenshot({ path: path.join(dir, 'all.png') }); await b.close();
})();
