/* Final INSFAV release: non-blocking, bilingual migration guidance. */
(function () {
  'use strict';
  const PLUS_URL = 'https://github.com/BlackWare-AI/INSFAV-Plus/releases/latest';
  const copy = {
    en: {
      kicker: 'FINAL RELEASE',
      title: 'MOVE TO INSFAV PLUS',
      lead: 'INSFAV 6.0.0 is the final INSFAV release. New development and updates will continue in INSFAV Plus.',
      step1: 'In INSFAV, open Settings → Data & Diagnostics → Export Original JSON. Version 6.0.0 also includes your favorite usernames in this backup.',
      step2: 'Install INSFAV Plus, then open Settings → Data & Diagnostics → Import JSON and select that backup.',
      step3: 'In Plus, select the same .thumbnails folder again and sign in to Instagram. Folder permission and Instagram sessions are separate for each app.',
      note: 'Your INSFAV data and local image files are not deleted. Migration is optional: INSFAV 6.0.0 remains usable; there is no forced switch or automatic uninstall.',
      button: 'DOWNLOAD INSFAV PLUS',
      buttonLabel: 'Download INSFAV Plus'
    },
    tr: {
      kicker: 'SON SÜRÜM',
      title: "INSFAV PLUS'A GEÇİN",
      lead: "INSFAV 6.0.0, INSFAV'ın son sürümüdür. Yeni geliştirmeler ve güncellemeler INSFAV Plus üzerinden devam edecek.",
      step1: "INSFAV'da Ayarlar → Veri ve Tanılama → Özgün JSON Dışa Aktar bölümünden yedek oluştur. 6.0.0, favori kullanıcı adlarını da bu yedeğe ekler.",
      step2: "INSFAV Plus'ı yükle. Ardından Ayarlar → Veri ve Tanılama → JSON İçe Aktar bölümünden bu yedeği seç.",
      step3: "Plus içinde aynı .thumbnails klasörünü yeniden seç ve Instagram hesabına tekrar giriş yap. Klasör izni ve Instagram oturumu her uygulama için ayrıdır.",
      note: 'INSFAV verilerin ve yerel görsel dosyaların silinmez. Geçiş isteğe bağlıdır: INSFAV 6.0.0 kullanılmaya devam eder; zorunlu geçiş veya otomatik kaldırma yoktur.',
      button: "INSFAV PLUS'I İNDİR",
      buttonLabel: "INSFAV Plus'ı indir"
    }
  };
  const setText = (id, value) => { const element = document.getElementById(id); if (element) element.textContent = value; };
  function applyLanguage() {
    const selector = document.getElementById('language-choice');
    const selected = selector && (selector.value === 'tr' || selector.textContent.trim().toLowerCase() === 'tr') ? 'tr' : 'en';
    const strings = copy[selected];
    setText('migration-kicker', strings.kicker);
    setText('migration-title', strings.title);
    setText('migration-lead', strings.lead);
    setText('migration-step-1', strings.step1);
    setText('migration-step-2', strings.step2);
    setText('migration-step-3', strings.step3);
    setText('migration-note', strings.note);
    setText('migration-install', strings.button);
    const button = document.getElementById('migration-install');
    if (button) button.setAttribute('aria-label', strings.buttonLabel);
    document.documentElement.lang = selected === 'tr' ? 'tr' : 'en';
  }
  function openPlus() {
    if (window.Android && typeof window.Android.request === 'function') {
      window.Android.request(JSON.stringify({ command: 'migration-open-plus' }));
      return;
    }
    window.open(PLUS_URL, '_blank', 'noopener');
  }
  document.addEventListener('DOMContentLoaded', function () {
    const button = document.getElementById('migration-install');
    const selector = document.getElementById('language-choice');
    if (button) button.addEventListener('click', openPlus);
    applyLanguage();
    if (selector && typeof MutationObserver !== 'undefined') {
      const observer = new MutationObserver(applyLanguage);
      observer.observe(selector, { attributes: true, attributeFilter: ['value'], childList: true, characterData: true, subtree: true });
    }
  });
})();
