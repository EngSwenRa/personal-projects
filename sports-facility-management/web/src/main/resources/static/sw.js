/* Only public static files are cached. Pages are always fetched from the network and never stored,
   so nothing belonging to a signed-in person stays on the device; offline shows a static page. */
const CACHE = 'static-v1';
const PRECACHE = [
  '/offline.html', '/css/app.css', '/icons/icon-192.png',
  '/fonts/readex-pro-arabic-400-normal.woff2', '/fonts/readex-pro-arabic-700-normal.woff2',
  '/fonts/readex-pro-latin-400-normal.woff2', '/fonts/readex-pro-latin-700-normal.woff2'
];
const STATIC = /^\/(css|js|fonts|icons)\//;

/**
 * Precaches the offline page and its assets, then activates this worker without waiting.
 * The chained callbacks fill the cache and call skipWaiting.
 *
 * @param {ExtendableEvent} event the install event
 */
self.addEventListener('install', (event) => {
  event.waitUntil(caches.open(CACHE).then((cache) => cache.addAll(PRECACHE)).then(() => self.skipWaiting()));
});

/**
 * Deletes caches with other names, then takes control of the open pages.
 *
 * @param {ExtendableEvent} event the activate event
 */
self.addEventListener('activate', (event) => {
  event.waitUntil(caches.keys()
    // Deletes every cache except the current one (the filter keeps other names, the map deletes each).
    .then((names) => Promise.all(names.filter((n) => n !== CACHE).map((n) => caches.delete(n))))
    // Once the old caches are gone, claim the open pages.
    .then(() => self.clients.claim()));
});

/**
 * Handles same-origin GET requests. Page navigations go to the network and fall back to the offline page.
 * Static files are fetched from the network first and fall back to the cache. Other requests are left alone.
 *
 * @param {FetchEvent} event the fetch event
 */
self.addEventListener('fetch', (event) => {
  const request = event.request;
  const url = new URL(request.url);
  if (request.method !== 'GET' || url.origin !== self.location.origin) {
    return;
  }
  if (request.mode === 'navigate') {
    // The catch callback serves the offline page when the network request fails.
    event.respondWith(fetch(request).catch(() => caches.match('/offline.html')));
    return;
  }
  if (STATIC.test(url.pathname)) {
    // Network first, so a new release is picked up at once; the copy serves when offline.
    /**
     * Stores a copy of a successful, non-redirected response and returns the original.
     * The nested callback writes the copy into the cache; the catch callback below serves the cached copy.
     *
     * @param {Response} response the network response
     * @returns {Response} the same response
     */
    event.respondWith(fetch(request).then((response) => {
      if (response.ok && !response.redirected) {
        const copy = response.clone();
        event.waitUntil(caches.open(CACHE).then((cache) => cache.put(request, copy)));
      }
      return response;
    }).catch(() => caches.match(request)));
  }
});
