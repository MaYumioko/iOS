const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const WEB_DIR = __dirname;
const ASSETS_DIR = path.join(ROOT, 'app', 'src', 'main', 'assets');
const QUESTIONS_PATH = path.join(ASSETS_DIR, 'data', 'questions.json');
const IMAGES_DIR = path.join(ASSETS_DIR, 'images');
const ICON_PATH = path.join(ROOT, 'ios', 'RadiationSafetyQuiz', 'Assets.xcassets', 'AppIcon.appiconset', 'AppIcon-1024.png');

const DIST_PORTABLE_DIR = path.join(WEB_DIR, 'dist');
const DIST_PAGES_DIR = path.join(WEB_DIR, 'dist-pages');

function safeInlineJson(obj) {
  // Prevent accidental </script> termination inside HTML <script> tags
  return JSON.stringify(obj).replace(/</g, '\\u003c');
}

function build() {
  const htmlTemplate = fs.readFileSync(path.join(WEB_DIR, 'index.html'), 'utf8');
  const cssContent = fs.readFileSync(path.join(WEB_DIR, 'styles.css'), 'utf8');
  const jsContent = fs.readFileSync(path.join(WEB_DIR, 'app.js'), 'utf8');
  const questionsObj = JSON.parse(fs.readFileSync(QUESTIONS_PATH, 'utf8'));

  if (!Array.isArray(questionsObj.questions) || questionsObj.questions.length !== 623) {
    throw new Error(`Expected 623 questions, got ${questionsObj.questions?.length}`);
  }

  // 1. Collect all 354 images as base64 map for zero-dependency single-file AirDrop HTML
  const imageFiles = fs.readdirSync(IMAGES_DIR).sort();
  const inlineImages = {};
  for (const file of imageFiles) {
    const full = path.join(IMAGES_DIR, file);
    if (!fs.statSync(full).isFile()) continue;
    inlineImages[file] = fs.readFileSync(full).toString('base64');
  }

  // Verify every image referenced in questions.json exists
  const missing = [];
  for (const q of questionsObj.questions) {
    for (const img of q.stemImages || []) {
      if (!inlineImages[img]) missing.push(`${q.id}: ${img}`);
    }
    for (const opt of q.options || []) {
      if (opt.image && !inlineImages[opt.image]) missing.push(`${q.id}/${opt.label}: ${opt.image}`);
    }
  }
  if (missing.length > 0) {
    throw new Error(`Missing images referenced by questions.json:\n${missing.join('\n')}`);
  }

  // 2. Generate Single-File Portable HTML (for AirDrop / WeChat / offline sharing)
  fs.mkdirSync(DIST_PORTABLE_DIR, { recursive: true });
  const portableHtml = htmlTemplate
    .replace('<!--PWA_MANIFEST-->', '')
    .replace('<!--INLINE_STYLE-->', `<style>\n${cssContent}\n</style>`)
    .replace(
      '<!--INLINE_DATA-->',
      `<script>\nwindow.__INLINE_QUESTIONS__ = ${safeInlineJson(questionsObj)};\nwindow.__INLINE_IMAGES__ = ${safeInlineJson(inlineImages)};\n</script>`
    )
    .replace('<!--INLINE_SCRIPT-->', `<script>\n${jsContent.replace(/<\/script>/gi, '<\\/script>')}\n</script>`);

  const portableCnPath = path.join(DIST_PORTABLE_DIR, '辐射安全考核刷题-离线单文件版.html');
  const portableEnPath = path.join(DIST_PORTABLE_DIR, 'RadiationSafetyQuiz-Offline.html');
  fs.writeFileSync(portableCnPath, portableHtml, 'utf8');
  fs.writeFileSync(portableEnPath, portableHtml, 'utf8');

  // 3. Generate GitHub Pages PWA bundle (fast loading + Service Worker + downloadable single-file HTML)
  fs.rmSync(DIST_PAGES_DIR, { recursive: true, force: true });
  fs.mkdirSync(path.join(DIST_PAGES_DIR, 'data'), { recursive: true });
  fs.mkdirSync(path.join(DIST_PAGES_DIR, 'images'), { recursive: true });

  const pagesHtml = htmlTemplate
    .replace(
      '<!--PWA_MANIFEST-->',
      `<link rel="manifest" href="./manifest.json" />\n  <link rel="apple-touch-icon" href="./icon-1024.png" />`
    )
    .replace('<!--INLINE_STYLE-->', `<link rel="stylesheet" href="./styles.css" />`)
    .replace('<!--INLINE_DATA-->', '')
    .replace('<!--INLINE_SCRIPT-->', `<script src="./app.js"></script>`);

  fs.writeFileSync(path.join(DIST_PAGES_DIR, 'index.html'), pagesHtml, 'utf8');
  fs.copyFileSync(path.join(WEB_DIR, 'styles.css'), path.join(DIST_PAGES_DIR, 'styles.css'));
  fs.copyFileSync(path.join(WEB_DIR, 'app.js'), path.join(DIST_PAGES_DIR, 'app.js'));
  fs.copyFileSync(path.join(WEB_DIR, 'manifest.json'), path.join(DIST_PAGES_DIR, 'manifest.json'));
  fs.copyFileSync(path.join(WEB_DIR, 'sw.js'), path.join(DIST_PAGES_DIR, 'sw.js'));
  fs.copyFileSync(QUESTIONS_PATH, path.join(DIST_PAGES_DIR, 'data', 'questions.json'));
  if (fs.existsSync(ICON_PATH)) {
    fs.copyFileSync(ICON_PATH, path.join(DIST_PAGES_DIR, 'icon-1024.png'));
  }
  for (const file of imageFiles) {
    fs.copyFileSync(path.join(IMAGES_DIR, file), path.join(DIST_PAGES_DIR, 'images', file));
  }
  // Include downloadable single-file HTML right inside the Pages site
  fs.copyFileSync(portableEnPath, path.join(DIST_PAGES_DIR, 'RadiationSafetyQuiz-Offline.html'));

  const portableMB = (fs.statSync(portableCnPath).size / 1024 / 1024).toFixed(2);
  console.log(`BUILD SUCCESS:`);
  console.log(`  - Questions: ${questionsObj.questions.length} (all verified)`);
  console.log(`  - Images: ${Object.keys(inlineImages).length} (0 missing)`);
  console.log(`  - Single-file AirDrop HTML: ${portableCnPath} (${portableMB} MB)`);
  console.log(`  - GitHub Pages PWA bundle: ${DIST_PAGES_DIR}`);
}

build();
