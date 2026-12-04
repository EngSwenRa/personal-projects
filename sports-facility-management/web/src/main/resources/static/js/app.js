/** Immediately invoked wrapper that sets up the page enhancements without creating global names. */
(() => {
  'use strict';

  if ('serviceWorker' in navigator) {
    // Failure to register is ignored (the catch callback does nothing); the site works without a service worker.
    navigator.serviceWorker.register('/sw.js').catch(() => {});
  }

  /**
   * Attaches a confirmation step to one form.
   *
   * @param {HTMLFormElement} form a form with a data-confirm attribute
   */
  document.querySelectorAll('form[data-confirm]').forEach((form) => {
    /**
     * Cancels the submission unless the person confirms the question.
     *
     * @param {SubmitEvent} event the submit event
     */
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
    /**
     * Copies the current start time, duration and equipment into the day links, so that changing the day keeps
     * them. Without scripts the links keep the selection the server rendered.
     */
    const carrySelection = () => {
      const fields = new FormData(booking);
      document.querySelectorAll('#dates a').forEach((link) => {
        const target = new URL(link.href);
        fields.forEach((value, name) => {
          if (name === 'start' || name === 'hours' || name.startsWith('eq_')) {
            target.searchParams.set(name, value);
          }
        });
        link.href = target.pathname + target.search;
      });
    };
    booking.addEventListener('change', carrySelection);
    // A browser may restore the choices of a page it returns to without reporting a change.
    window.addEventListener('pageshow', carrySelection);
    /**
     * Asks the server for the price of the current selection and shows the total and any warning.
     * Redirected, failed and outdated answers are ignored.
     *
     * @returns {Promise<void>}
     */
    booking.addEventListener('change', async () => {
      const query = new URLSearchParams(new FormData(booking));
      query.delete('_csrf');
      // Each request gets a sequence number so that a slow, older answer cannot overwrite a newer one.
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
    /**
     * Reads whether the install hint was dismissed.
     *
     * @returns {?string} the stored flag, or null if absent or storage is unavailable
     */
    get() { try { return localStorage.getItem('a2hs-dismissed'); } catch (e) { return null; } },
    /** Remembers that the hint was dismissed, if storage is available. */
    set() { try { localStorage.setItem('a2hs-dismissed', '1'); } catch (e) { /* private mode */ } }
  };
  if (hint && ios && !installed && !store.get()) {
    hint.hidden = false;
    /** Registers the close button: its click handler hides the hint and remembers the choice. */
    document.getElementById('a2hs-close').addEventListener('click', () => {
      hint.hidden = true;
      store.set();
    });
  }
})();
