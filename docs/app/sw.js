const CACHE_NAME = 'himnario-ebp-v4';
const AUDIO_CACHE_NAME = 'himnario-ebp-audio-v1';

const PRECACHE_ASSETS = [
  './',
  './index.html',
  './styles.css',
  './firebase-sync.js',
  './audio-player.js',
  './app.js',
  './himnario.json',
  './manifest.webmanifest',
  './assets/logo_ebp.png',
  './assets/templo_mayor.jpg',
  './assets/icon-192.png',
  './assets/icon-512.png',
  './assets/apple-touch-icon.png',
  './assets/img_share_bg_cielo.jpg',
  './assets/img_share_bg_olivo.jpg',
  './assets/img_share_bg_santuario.jpg',
  './assets/img_share_bg_campo.jpg'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(PRECACHE_ASSETS))
  );
  self.skipWaiting();
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(
        keys
          .filter((key) => key !== CACHE_NAME && key !== AUDIO_CACHE_NAME)
          .map((key) => caches.delete(key))
      )
    )
  );
  self.clients.claim();
});

self.addEventListener('fetch', (event) => {
  if (event.request.method !== 'GET') return;

  const url = new URL(event.request.url);

  // 1. Servir audios .m4a / .mp3 desde caché offline si ya fueron reproducidos
  if (/\.(m4a|mp3|ogg|wav)$/i.test(url.pathname)) {
    event.respondWith(
      caches.open(AUDIO_CACHE_NAME).then((cache) =>
        cache.match(event.request).then((cached) => {
          if (cached) return cached;
          return fetch(event.request);
        })
      )
    );
    return;
  }

  // Solo cachear recursos propios del mismo origen (GitHub Pages)
  if (url.origin !== self.location.origin) return;

  // 2. Network-first para HTML/JS/CSS (recibe mejoras de GitHub Pages al instante, con respaldo offline)
  const isAppShellFile =
    event.request.mode === 'navigate' ||
    /\.(html|js|css|webmanifest)$/i.test(url.pathname);

  if (isAppShellFile) {
    event.respondWith(
      fetch(event.request)
        .then((networkResponse) => {
          if (networkResponse && networkResponse.status === 200) {
            const copy = networkResponse.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy));
          }
          return networkResponse;
        })
        .catch(() =>
          caches.match(event.request, { ignoreSearch: true }).then((cached) => {
            if (cached) return cached;
            if (event.request.mode === 'navigate') return caches.match('./index.html');
            return new Response('', { status: 503, statusText: 'Sin conexión' });
          })
        )
    );
    return;
  }

  // 3. Cache-first para imágenes y JSON base estático
  event.respondWith(
    caches.match(event.request, { ignoreSearch: true }).then((cached) => {
      if (cached) return cached;
      return fetch(event.request).then((networkResponse) => {
        if (networkResponse && networkResponse.status === 200) {
          const copy = networkResponse.clone();
          caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy));
        }
        return networkResponse;
      });
    })
  );
});
