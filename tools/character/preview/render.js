// Captura a pré-visualização de um GLB com Chromium headless.
// Uso: node render.js <arquivo.glb> <saida.png> [pose]
// Pré-requisito: ./setup_vendor.sh (three.js em vendor/) e Playwright com Chromium instalado.
const fs = require('fs');
const path = require('path');
const http = require('http');

const [, , glbPath, outPng, pose = 'front', anim = '', time = '0'] = process.argv;
if (!glbPath || !outPng) {
  console.error('uso: node render.js <arquivo.glb|.gltf> <saida.png> [front|back|side|close-head] [clipe] [segundos]');
  process.exit(2);
}
const { chromium } = require(process.env.PLAYWRIGHT_MODULE || 'playwright');
const root = __dirname;
const staging = path.join(root, '.staging');
fs.mkdirSync(staging, { recursive: true });
const modelName = path.basename(glbPath);
// copia o modelo e os arquivos vizinhos (um .gltf referencia o .bin pelo nome)
for (const f of fs.readdirSync(path.dirname(path.resolve(glbPath)))) {
  const src = path.join(path.dirname(path.resolve(glbPath)), f);
  if (fs.statSync(src).isFile()) fs.copyFileSync(src, path.join(staging, f));
}

const types = { '.html': 'text/html', '.js': 'text/javascript', '.glb': 'model/gltf-binary', '.png': 'image/png' };
const server = http.createServer((req, res) => {
  const p = decodeURIComponent(req.url.split('?')[0]);
  const file = path.join(root, p.replace(/^\//, ''));
  if (!file.startsWith(root) || !fs.existsSync(file) || fs.statSync(file).isDirectory()) {
    res.writeHead(404); res.end(); return;
  }
  res.writeHead(200, { 'Content-Type': types[path.extname(file)] || 'application/octet-stream' });
  fs.createReadStream(file).pipe(res);
});

server.listen(0, '127.0.0.1', async () => {
  const port = server.address().port;
  const browser = await chromium.launch({
    executablePath: process.env.CHROMIUM_PATH || undefined,
    args: ['--use-gl=angle', '--use-angle=swiftshader', '--ignore-gpu-blocklist', '--no-sandbox'],
  });
  try {
    const page = await browser.newPage({ viewport: { width: 1000, height: 800 } });
    const errors = [];
    page.on('pageerror', (e) => errors.push(String(e)));
    const q = `m=/.staging/${encodeURIComponent(modelName)}&pose=${pose}` +
      (anim ? `&anim=${encodeURIComponent(anim)}&t=${encodeURIComponent(time)}` : '') +
      (process.env.PREVIEW_EXTRA || '');
    await page.goto(`http://127.0.0.1:${port}/index.html?${q}`);
    await page.waitForFunction(() => window.__previewReady || window.__previewError, null, { timeout: 60000 });
    if (errors.length) console.error('erros na página:', errors.join('\n'));
    await page.waitForTimeout(500);
    await page.screenshot({ path: outPng });
    console.log('ok', outPng);
  } finally {
    await browser.close();
    server.close();
    fs.rmSync(staging, { recursive: true, force: true });
  }
});
