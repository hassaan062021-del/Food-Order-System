const CACHE_NAME = 'flavor-haven-pos-v1';
const ASSETS = [
  '/css/main.css',
  '/css/pos.css',
  '/js/api.js',
  '/js/utils.js',
  '/pos/billing.html',
  '/pos/shifts.html',
  '/pos/index.html',
  'https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.1/css/all.min.css'
];

// Install Event
self.addEventListener('install', (e) => {
  e.waitUntil(
    caches.open(CACHE_NAME).then((cache) => {
      console.log('[Service Worker] Caching active POS assets');
      return cache.addAll(ASSETS);
    }).then(() => self.skipWaiting())
  );
});

// Activate Event
self.addEventListener('activate', (e) => {
  e.waitUntil(
    caches.keys().then((keys) => {
      return Promise.all(
        keys.map((key) => {
          if (key !== CACHE_NAME) {
            console.log('[Service Worker] Cleaning old cache');
            return caches.delete(key);
          }
        })
      );
    }).then(() => self.clients.claim())
  );
});

// Fetch Event - Network First with Cache Fallback
self.addEventListener('fetch', (e) => {
  // Only cache GET requests, avoid REST API posts/puts
  if (e.request.method !== 'GET') return;

  e.respondWith(
    fetch(e.request)
      .then((res) => {
        // Cache new successful GET requests on the fly
        if (res.status === 200 && e.request.url.startsWith(self.location.origin)) {
          const cacheClone = res.clone();
          caches.open(CACHE_NAME).then((cache) => {
            cache.put(e.request, cacheClone);
          });
        }
        return res;
      })
      .catch(() => {
        // Network failed, look in cache
        return caches.match(e.request);
      })
  );
});
