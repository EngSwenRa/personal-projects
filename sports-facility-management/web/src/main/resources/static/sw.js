/* Only public static files are cached. Pages are always fetched from the network and never stored,
   so nothing belonging to a signed-in person stays on the device; offline shows a static page. */
const CACHE = 'static-v1';
const PRECACHE = [
  '/offline.html', '/css/app.css', '/icons/icon-192.png',
  '/fonts/readex-pro-arabic-400-normal.woff2', '/fonts/readex-pro-arabic-700-normal.woff2',
  '/fonts/readex-pro-latin-400-normal.woff2', '/fonts/readex-pro-latin-700-normal.woff2'
];
const STATIC = /^\/(css|js|fonts|icons)\//;

self.addEventListener('install', (event) => {
  event.waitUntil(caches.open(CACHE).then((cache) => cache.addAll(PRECACHE)).then(() => self.skipWaiting()));
});

self.addEventListener('activate', (event) => {
  event.waitUntil(caches.keys()
    .then((names) => Promise.all(names.filter((n) => n !== CACHE).map((n) => caches.delete(n))))
    .then(() => self.clients.claim()));
});

self.addEventListener('fetch', (event) => {
  const request = event.request;
  const url = new URL(request.url);
  if (request.method !== 'GET' || url.origin !== self.location.origin) {
    return;
  }
  if (request.mode === 'navigate') {
    event.respondWith(fetch(request).catch(() => caches.match('/offline.html')));
    return;
  }
  if (STATIC.test(url.pathname)) {
    // Network first, so a new release is picked up at once; the copy serves when offline.
    event.respondWith(fetch(request).then((response) => {
      if (response.ok && !response.redirected) {
        const copy = response.clone();
        event.waitUntil(caches.open(CACHE).then((cache) => cache.put(request, copy)));
      }
      return response;
    }).catch(() => caches.match(request)));
  }
});
