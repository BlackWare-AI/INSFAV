/* Final INSFAV release: non-blocking, dismissible bilingual migration guidance. */
(function () {
  'use strict';
  const PLUS_URL = 'https://github.com/BlackWare-AI/INSFAV-Plus/releases/latest';
  const STORAGE_KEY = 'insfav-migration-banner-never';
  const copy = {
    en: {
      kicker: 'FINAL RELEASE',
      title: 'MOVE TO INSFAV PLUS',
      lead: 'INSFAV 6.0.0 is the final INSFAV release. New development and updates will continue in INSFAV Plus.',
      step1: 'In INSFAV, open Settings → Data & Diagnostics → Export Original JSON. Version 6.0.0 also includes your favorite usernames in this backup.',
      step2: 'Install INSFAV Plus, then open Settings → Data & Diagnostics → Import JSON and select that backup.',
      step3: 'In Plus, select the same .thumbnails folder again and sign in to Instagram. Folder permission and Instagram sessions are separate for each app.',
      note: 'The JSON backup transfers collections and favorite usernames; app settings and the Instagram session are not transferred. Re-select the folder, configure Plus and sign in again. Do not uninstall INSFAV until you have verified the import. INSFAV 6.0.0 remains usable; there is no forced switch or automatic uninstall.',
      button: 'DOWNLOAD INSFAV PLUS',
      buttonLabel: 'Download INSFAV Plus',
      closeLabel: 'Close migration banner',
      never: "DON'T SHOW AGAIN",
      saving: 'SAVING…'
    },
    tr: {
      kicker: 'SON SÜRÜM',
      title: "INSFAV PLUS'A GEÇİN",
      lead: "INSFAV 6.0.0, INSFAV'ın son sürümüdür. Yeni geliştirmeler ve güncellemeler INSFAV Plus üzerinden devam edecek.",
      step1: "INSFAV'da Ayarlar → Veri ve Tanılama → Özgün JSON Dışa Aktar bölümünden yedek oluştur. 6.0.0, favori kullanıcı adlarını da bu yedeğe ekler.",
      step2: "INSFAV Plus'ı yükle. Ardından Ayarlar → Veri ve Tanılama → JSON İçe Aktar bölümünden bu yedeği seç.",
      step3: "Plus içinde aynı .thumbnails klasörünü yeniden seç ve Instagram hesabına tekrar giriş yap. Klasör izni ve Instagram oturumu her uygulama için ayrıdır.",
      note: "Mevcut INSFAV verileri ve yerel görseller silinmez. JSON yedeği koleksiyonları ve favori kullanıcı adlarını taşır; uygulama ayarları ve Instagram oturumu aktarılmaz. Plus'ta klasör iznini ver, ayarlarını yeniden yap ve giriş yap. Aktarımı doğrulayana kadar INSFAV'ı kaldırma. INSFAV 6.0.0 kullanılmaya devam eder; zorunlu geçiş veya otomatik kaldırma yoktur.",
      button: "INSFAV PLUS'I İNDİR",
      buttonLabel: "INSFAV Plus'ı indir",
      closeLabel: "Geçiş banner'ını kapat",
      never: 'BİR DAHA GÖSTERME',
      saving: 'KAYDEDİLİYOR…'
    }
  };

  let currentLanguage = 'en';
  let sessionDismissed = false;
  let permanentSavePending = false;
  const isNative = () => !!(window.Android && typeof window.Android.request === 'function');
  const setText = (id, value) => {
    const element = document.getElementById(id);
    if (element) element.textContent = value;
  };

  function notifyScrollMetrics() {
    window.dispatchEvent(new Event('scroll'));
  }

  function layoutBanner() {
    const banner = document.getElementById('migration-banner');
    const app = document.getElementById('app');
    if (!banner || !app) return;
    if (banner.hidden) {
      app.style.paddingTop = '';
      notifyScrollMetrics();
      return;
    }
    const style = getComputedStyle(banner);
    const top = parseFloat(style.marginTop) || 0;
    const bottom = parseFloat(style.marginBottom) || 0;
    app.style.paddingTop = (10 + top + banner.offsetHeight + bottom) + 'px';
    notifyScrollMetrics();
  }

  function hideBanner() {
    const banner = document.getElementById('migration-banner');
    const app = document.getElementById('app');
    if (banner) banner.hidden = true;
    if (app) app.style.paddingTop = '';
    notifyScrollMetrics();
  }

  function showBanner() {
    const banner = document.getElementById('migration-banner');
    if (banner) banner.hidden = false;
    layoutBanner();
  }

  function applyLanguage() {
    const selector = document.getElementById('language-choice');
    currentLanguage = selector && (selector.value === 'tr' || selector.textContent.trim().toLowerCase() === 'tr') ? 'tr' : 'en';
    const strings = copy[currentLanguage];
    setText('migration-kicker', strings.kicker);
    setText('migration-title', strings.title);
    setText('migration-lead', strings.lead);
    setText('migration-step-1', strings.step1);
    setText('migration-step-2', strings.step2);
    setText('migration-step-3', strings.step3);
    setText('migration-note', strings.note);
    setText('migration-install', strings.button);
    setText('migration-hide-forever', strings.never);
    layoutBanner();
    const button = document.getElementById('migration-install');
    if (button) button.setAttribute('aria-label', strings.buttonLabel);
    const close = document.getElementById('migration-close');
    if (close) {
      close.setAttribute('aria-label', strings.closeLabel);
      close.setAttribute('title', strings.closeLabel);
    }
    document.documentElement.lang = currentLanguage;
  }

  function openPlus() {
    if (isNative()) {
      window.Android.request(JSON.stringify({ command: 'migration-open-plus' }));
      return;
    }
    window.open(PLUS_URL, '_blank', 'noopener');
  }

  function dismissForSession() {
    sessionDismissed = true;
    hideBanner();
    if (isNative()) window.Android.request(JSON.stringify({ command: 'migration-banner-dismiss-session' }));
  }

  function dismissForever() {
    if (isNative()) {
      const button = document.getElementById('migration-hide-forever');
      permanentSavePending = true;
      if (button) {
        button.disabled = true;
        button.textContent = copy[currentLanguage].saving;
      }
      window.Android.request(JSON.stringify({ command: 'migration-banner-never' }));
      return;
    }
    try { window.localStorage.setItem(STORAGE_KEY, '1'); } catch (_) { /* Session close remains available. */ }
    hideBanner();
  }

  function applyBannerState(data) {
    if (!data || typeof data !== 'object') return;
    sessionDismissed = sessionDismissed || data.sessionDismissed === true;
    if (data.neverShow === true || sessionDismissed) {
      permanentSavePending = false;
      hideBanner();
      return;
    }
    const button = document.getElementById('migration-hide-forever');
    if (button) button.disabled = false;
    permanentSavePending = false;
    showBanner();
  }

  const previousNativeEvent = window.nativeEvent;
  window.nativeEvent = function (event, data) {
    if (event === 'migration-banner-state') {
      applyBannerState(data);
      return;
    }
    if (event === 'error' && permanentSavePending) {
      permanentSavePending = false;
      const button = document.getElementById('migration-hide-forever');
      if (button) {
        button.disabled = false;
        button.textContent = copy[currentLanguage].never;
      }
    }
    if (typeof previousNativeEvent === 'function') return previousNativeEvent.call(this, event, data);
  };

  document.addEventListener('DOMContentLoaded', function () {
    const button = document.getElementById('migration-install');
    const selector = document.getElementById('language-choice');
    const close = document.getElementById('migration-close');
    const never = document.getElementById('migration-hide-forever');
    if (isNative()) hideBanner();
    if (button) button.addEventListener('click', openPlus);
    if (close) close.addEventListener('click', dismissForSession);
    if (never) never.addEventListener('click', dismissForever);
    applyLanguage();

    if (isNative()) {
      window.Android.request(JSON.stringify({ command: 'migration-banner-state' }));
    } else {
      let hiddenForever = false;
      try { hiddenForever = window.localStorage.getItem(STORAGE_KEY) === '1'; } catch (_) { /* Show the banner when storage is unavailable. */ }
      if (hiddenForever) hideBanner();
      else showBanner();
    }

    if (selector && typeof MutationObserver !== 'undefined') {
      const observer = new MutationObserver(applyLanguage);
      observer.observe(selector, { attributes: true, attributeFilter: ['value'], childList: true, characterData: true, subtree: true });
    }
    window.addEventListener('resize', layoutBanner, { passive: true });
    const banner = document.getElementById('migration-banner');
    if (banner && typeof ResizeObserver !== 'undefined') new ResizeObserver(layoutBanner).observe(banner);
  });
})();