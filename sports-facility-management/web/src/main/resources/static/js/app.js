(() => {
  'use strict';

  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('/sw.js').catch(() => {});
  }

  document.querySelectorAll('form[data-confirm]').forEach((form) => {
    form.addEventListener('submit', (event) => {
      if (!window.confirm(form.dataset.confirm)) {
        event.preventDefault();
      }
    });
  });

  // Bring the chosen day into view without scrolling the page itself.
  const strip = document.getElementById('dates');
  const chosen = strip && strip.querySelector('.on');
  if (chosen) {
    const outer = strip.getBoundingClientRect();
    const inner = chosen.getBoundingClientRect();
    strip.scrollLeft += inner.left + inner.width / 2 - (outer.left + outer.width / 2);
  }

  // The total always comes from the server; the page only asks for it.
  const booking = document.getElementById('booking');
  if (booking) {
    const total = document.getElementById('total');
    const warning = document.getElementById('warning');
    let latest = 0;
    booking.addEventListener('change', async () => {
      const query = new URLSearchParams(new FormData(booking));
      query.delete('_csrf');
      const mine = ++latest;
      try {
        const response = await fetch(booking.dataset.quote + '?' + query, { headers: { Accept: 'application/json' } });
        if (!response.ok || response.redirected) {
          return;
        }
        const answer = await response.json();
        if (mine !== latest) {
          return;
        }
        if (answer.total) {
          total.textContent = answer.total;
        }
        warning.textContent = answer.error || '';
        warning.hidden = !answer.error;
      } catch (error) {
        // Offline: confirming will report the problem.
      }
    });
  }

  // Safari on iPhone has no install prompt, so explain the steps once.
  const hint = document.getElementById('a2hs');
  const ios = /iphone|ipad|ipod/i.test(navigator.userAgent);
  const installed = navigator.standalone === true || window.matchMedia('(display-mode: standalone)').matches;
  const store = {
    get() { try { return localStorage.getItem('a2hs-dismissed'); } catch (e) { return null; } },
    set() { try { localStorage.setItem('a2hs-dismissed', '1'); } catch (e) { /* private mode */ } }
  };
  if (hint && ios && !installed && !store.get()) {
    hint.hidden = false;
    document.getElementById('a2hs-close').addEventListener('click', () => {
      hint.hidden = true;
      store.set();
    });
  }
})();
