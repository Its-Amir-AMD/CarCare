(function () {
  'use strict';

  // Enables reveal styles only when JavaScript runs, so content stays visible without JS.
  document.documentElement.classList.add('js');

  var header = document.querySelector('.site-header');
  var onScroll = function () {
    if (!header) return;
    header.classList.toggle('scrolled', window.scrollY > 8);
  };
  window.addEventListener('scroll', onScroll, { passive: true });
  onScroll();

  // Mobile navigation
  var toggle = document.getElementById('menuToggle');
  var menu = document.getElementById('mobileMenu');
  if (toggle && menu) {
    var closeMenu = function () {
      toggle.setAttribute('aria-expanded', 'false');
      toggle.setAttribute('aria-label', 'باز کردن منو');
      menu.hidden = true;
    };
    toggle.addEventListener('click', function () {
      var open = toggle.getAttribute('aria-expanded') === 'true';
      toggle.setAttribute('aria-expanded', String(!open));
      toggle.setAttribute('aria-label', open ? 'باز کردن منو' : 'بستن منو');
      menu.hidden = open;
    });
    menu.querySelectorAll('a').forEach(function (link) {
      link.addEventListener('click', closeMenu);
    });
    window.addEventListener('resize', function () {
      if (window.innerWidth > 900) closeMenu();
    });
  }

  // Lightweight reveal on scroll, with graceful fallback for old browsers.
  var revealItems = Array.prototype.slice.call(document.querySelectorAll('.reveal'));
  if (!('IntersectionObserver' in window)) {
    revealItems.forEach(function (el) { el.classList.add('visible'); });
    return;
  }
  var observer = new IntersectionObserver(function (entries) {
    entries.forEach(function (entry) {
      if (entry.isIntersecting) {
        entry.target.classList.add('visible');
        observer.unobserve(entry.target);
      }
    });
  }, { rootMargin: '0px 0px -6% 0px', threshold: 0.08 });
  revealItems.forEach(function (el, index) {
    el.style.transitionDelay = Math.min(index % 4, 3) * 60 + 'ms';
    observer.observe(el);
  });

  // Live download metadata (sizes and SHA-256), generated from the real files next to this page.
  if (window.fetch) {
    fetch('downloads/manifest.json', { cache: 'no-store' })
      .then(function (response) { return response.ok ? response.json() : null; })
      .then(function (meta) {
        if (!meta) return;
        var values = {
          apkSize: meta.apk && meta.apk.sizeText,
          apkSha: meta.apk && meta.apk.sha256,
          zipSize: meta.zip && meta.zip.sizeText,
          zipSha: meta.zip && meta.zip.sha256
        };
        Object.keys(values).forEach(function (key) {
          if (!values[key]) return;
          document.querySelectorAll('[data-meta="' + key + '"]').forEach(function (el) {
            el.textContent = values[key];
          });
        });
      })
      .catch(function () { /* Static fallback text stays visible. */ });
  }

  // Close FAQ items when another item opens (keeps the page tidy).
  var faqItems = Array.prototype.slice.call(document.querySelectorAll('.faq-list details'));
  faqItems.forEach(function (item) {
    item.addEventListener('toggle', function () {
      if (!item.open) return;
      faqItems.forEach(function (other) {
        if (other !== item) other.open = false;
      });
    });
  });
})();
