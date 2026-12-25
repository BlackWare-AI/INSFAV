const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const root = path.resolve(__dirname, '..');
const read = file => fs.readFileSync(path.join(root, file), 'utf8');

test('migration banner appears before the collection list', () => {
  const html = read('app/src/main/assets/index.html');
  assert.ok(html.includes('id="migration-banner"'));
  assert.ok(html.indexOf('id="migration-banner"') < html.indexOf('id="search-info"'));
  assert.ok(html.includes('href="migration-banner.css"'));
  assert.ok(html.includes('src="migration-banner.js"'));
});
test('migration banner JavaScript parses before packaging', () => {
  assert.doesNotThrow(() => new vm.Script(read('web/migration-banner.js')));
});
test('migration banner does not inflate list overflow measurements', () => {
  const css = read('web/migration-banner.css');
  const script = read('web/migration-banner.js');
  assert.ok(css.includes('position:fixed;z-index:9;top:10px;left:50%;transform:translateX(-50%)'));
  assert.ok(css.includes('width:calc(100% - 30px);max-width:570px'));
  assert.ok(css.includes('margin:2px 0 14px'), 'banner reserves a compact gap without creating a short-list overflow');
  assert.ok(script.includes('app.style.paddingTop = (10 + top + banner.offsetHeight + bottom)'));
  assert.ok(script.includes("new ResizeObserver(layoutBanner).observe(banner)"));
  assert.ok(script.includes("window.dispatchEvent(new Event('scroll'))"), 'banner show/hide refreshes virtual-list scroll metrics after changing app padding');
});
test('migration banner source files exactly match packaged WebView assets', () => {
  assert.equal(read('web/migration-banner.css'), read('app/src/main/assets/migration-banner.css'));
  assert.equal(read('web/migration-banner.js'), read('app/src/main/assets/migration-banner.js'));
});
test('Turkish and English guidance covers the full optional migration path', () => {
  const script = read('web/migration-banner.js');
  for (const phrase of ['Export Original JSON','Import JSON','.thumbnails','sign in to Instagram','Özgün JSON Dışa Aktar','JSON İçe Aktar','favori kullanıcı adlarını','uygulama ayarları ve Instagram oturumu aktarılmaz','zorunlu geçiş veya otomatik kaldırma yoktur','no forced switch or automatic uninstall','app settings and the Instagram session are not transferred','Do not uninstall INSFAV until you have verified the import'])
    assert.ok(script.includes(phrase), 'Missing migration guidance: ' + phrase);
});
test('Plus download action uses a fixed official URL and a fixed native bridge command', () => {
  const script = read('web/migration-banner.js');
  const java = read('app/src/main/java/com/instagram/insfav/MainActivity.java');
  const url = 'https://github.com/BlackWare-AI/INSFAV-Plus/releases/latest';
  assert.ok(script.includes(url));
  assert.ok(script.includes("command: 'migration-open-plus'"));
  assert.ok(java.includes('case "migration-open-plus"'));
  assert.ok(java.includes(url));
});
test('migration banner is informational and does not block the app', () => {
  const html = read('app/src/main/assets/index.html');
  const script = read('web/migration-banner.js');
  assert.ok(!html.includes('migration-blocking'));
  assert.ok(!script.includes('finishAffinity'));
  assert.ok(!script.includes('clearData'));
  assert.ok(script.includes('INSFAV 6.0.0 remains usable'));
});

test('migration banner supports session close and a persistent do-not-show-again choice', () => {
  const html = read('app/src/main/assets/index.html');
  const script = read('web/migration-banner.js');
  const java = read('app/src/main/java/com/instagram/insfav/MainActivity.java');
  assert.ok(html.includes('id="migration-close"'));
  assert.ok(html.includes('id="migration-hide-forever"'));
  assert.ok(script.includes("command: 'migration-banner-dismiss-session'"));
  assert.ok(script.includes("command: 'migration-banner-never'"));
  assert.ok(script.includes("command: 'migration-banner-state'"));
  assert.ok(script.includes("localStorage.setItem(STORAGE_KEY, '1')"));
  assert.ok(java.includes('private static volatile boolean migrationBannerDismissedForProcess'));
  assert.ok(java.includes('getPreferences(0).getBoolean("migration_banner_never_show",false)'));
  assert.ok(java.includes('putBoolean("migration_banner_never_show",true)'));
  assert.ok(java.includes('case "migration-banner-dismiss-session"'));
  assert.ok(java.includes('case "migration-banner-never"'));
  assert.ok(script.includes('sessionDismissed = sessionDismissed || data.sessionDismissed === true'));
  assert.ok(script.includes("if (banner.hidden)"));
  assert.ok(java.includes('"clear-data":'));
  assert.ok(!java.slice(java.indexOf('case "clear-data":'), java.indexOf('case "migration-banner-state":')).includes('migration_banner_never_show'));
});
test('dismiss controls have translated accessible labels', () => {
  const script = read('web/migration-banner.js');
  assert.ok(script.includes("closeLabel: 'Close migration banner'"));
  assert.ok(script.includes("Geçiş banner'ını kapat"));
  assert.ok(script.includes("never: 'BİR DAHA GÖSTERME'"));
  assert.ok(script.includes('DON\'T SHOW AGAIN'));
});
