/* Service Worker PWA hors-ligne pour OrateurMind (compatible GitHub Pages) */
const CACHE_NAME = 'orateurmind-v1';

const scopeUrl = self.registration.scope;
const resolveInScope = (relativePath) => new URL(relativePath, scopeUrl).toString();

const PRECACHE_URLS = [
  resolveInScope(''),
  resolveInScope('index.html'),
  resolveInScope('manifest.webmanifest'),
  resolveInScope('banner.jpg'),
  resolveInScope('icons/icon-192.png'),
  resolveInScope('icons/icon-512.png'),
  resolveInScope('icons/icon-maskable-512.png'),
  resolveInScope('icons/apple-touch-icon.png'),
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(PRECACHE_URLS).catch(() => undefined))
  );
  self.skipWaiting();
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(
        keys
          .filter((key) => key !== CACHE_NAME)
          .map((key) => caches.delete(key))
      )
    )
  );
  self.clients.claim();
});

self.addEventListener('fetch', (event) => {
  const { request } = event;
  if (request.method !== 'GET') return;

  const url = new URL(request.url);
  if (url.origin !== self.location.origin) return;

  if (request.mode === 'navigate') {
    event.respondWith(
      fetch(request)
        .then((response) => {
          const clone = response.clone();
          caches.open(CACHE_NAME).then((cache) => cache.put(resolveInScope('index.html'), clone));
          return response;
        })
        .catch(() => caches.match(resolveInScope('index.html')))
    );
    return;
  }

  event.respondWith(
    caches.match(request).then((cached) => {
      if (cached) return cached;
      return fetch(request)
        .then((response) => {
          if (response && response.status === 200 && response.type === 'basic') {
            const clone = response.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(request, clone));
          }
          return response;
        })
        .catch(() => caches.match(resolveInScope('index.html')));
    })
  );
});
