/**
 * JOYFLICKX Full Offline & Push Notification Service Worker
 *
 * Caching Strategies:
 * 1. App Shell (HTML, core manifest, icons): Network-first with instant offline cache fallback.
 * 2. Static Assets (CSS, JS, Fonts): Stale-while-revalidate for instantaneous render.
 * 3. Media & Logos (Avatars, thumbnails, app icons): Cache-first with background revalidation.
 * 4. Recent Read APIs (Feed, posts, shorts, profile, music catalog): Network-first with cached offline fallback.
 * 5. Push Notifications: Background delivery, vibration, deduplication & window focus.
 */

const SHELL_CACHE = 'joyflickx-shell-v6';
const STATIC_CACHE = 'joyflickx-static-v6';
const MEDIA_CACHE = 'joyflickx-media-v6';
const API_CACHE = 'joyflickx-api-v6';

const CURRENT_CACHES = [SHELL_CACHE, STATIC_CACHE, MEDIA_CACHE, API_CACHE];

// Core assets to pre-cache on install for immediate offline startup
const PRECACHE_ASSETS = [
  '/',
  '/index.html',
  '/manifest.json',
  '/manifest.webmanifest',
  '/favicon.ico',
  '/favicon.png',
  '/favicon-32x32.png',
  '/favicon-16x16.png',
  '/icon-192.png',
  '/icon-512.png',
  '/pwa-192x192.png',
  '/pwa-512x512.png',
  '/pwa-maskable-512x512.png',
  '/offline.html',
  '/assets/aistudio/Screenshot_2026-11-25-07-35-21-70_40deb401b9ffe8e1df2f1cc5ba480b12_c1ba2e47.jpg',
];

// Read-only APIs safe for offline feed and profile caching
const SAFE_API_PREFIXES = [
  '/api/auth/me',
  '/api/auth/config',
  '/api/feed',
  '/api/posts',
  '/api/shorts',
  '/api/users',
  '/api/creator',
  '/api/profile',
  '/api/music/catalog',
  '/api/music/preview',
  '/api/policies',
  '/api/platform/official-info',
  '/api/notifications',
  '/api/snaps/streaks',
  '/api/ar-lenses',
  '/api/settings',
];

// Limits cache size to avoid unbounded memory growth (LRU)
async function trimCache(cacheName, maxEntries) {
  try {
    const cache = await caches.open(cacheName);
    const keys = await cache.keys();
    if (keys.length > maxEntries) {
      const deleteCount = keys.length - maxEntries;
      for (let i = 0; i < deleteCount; i++) {
        await cache.delete(keys[i]);
      }
    }
  } catch {
    // Ignore cache trim errors
  }
}

function isCacheableApiRequest(url, method) {
  if (method !== 'GET') return false;
  const pathname = url.pathname;
  // Never cache live calls, media uploads, or sensitive mutation flows
  if (
    pathname.startsWith('/api/calls') ||
    pathname.startsWith('/api/media/upload') ||
    pathname.startsWith('/api/upload-chunk') ||
    pathname.startsWith('/api/auth/logout') ||
    pathname.startsWith('/api/auth/forgot-password') ||
    pathname.startsWith('/api/auth/reset-password') ||
    pathname.startsWith('/api/auth/signup-verification') ||
    pathname.startsWith('/api/auth/ws-ticket')
  ) {
    return false;
  }
  return SAFE_API_PREFIXES.some((prefix) => pathname.startsWith(prefix));
}

// Bounded in-worker deduplication guard for push notifications
const recentPushDeliveries = new Map();
const DEDUPE_WINDOW_MS = 30000;
const MAX_DEDUPE_ENTRIES = 120;

function isDuplicatePushKey(key) {
  if (!key) return false;
  const now = Date.now();
  for (const [k, ts] of recentPushDeliveries.entries()) {
    if (now - ts > DEDUPE_WINDOW_MS) {
      recentPushDeliveries.delete(k);
    }
  }
  const existing = recentPushDeliveries.get(key);
  if (existing && now - existing <= DEDUPE_WINDOW_MS) {
    return true;
  }
  recentPushDeliveries.set(key, now);
  if (recentPushDeliveries.size > MAX_DEDUPE_ENTRIES) {
    const oldestKey = recentPushDeliveries.keys().next().value;
    if (oldestKey) recentPushDeliveries.delete(oldestKey);
  }
  return false;
}

self.addEventListener('install', (event) => {
  event.waitUntil(
    (async () => {
      try {
        const cache = await caches.open(SHELL_CACHE);
        await Promise.allSettled(
          PRECACHE_ASSETS.map((asset) =>
            fetch(asset, { cache: 'no-cache' })
              .then((res) => {
                if (res && res.ok) {
                  return cache.put(asset, res);
                }
                return undefined;
              })
              .catch(() => undefined)
          )
        );
      } catch {
        // Pre-caching failure should never block service worker activation
      }
      await self.skipWaiting();
    })()
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    (async () => {
      const keys = await caches.keys();
      await Promise.all(
        keys.filter((k) => !CURRENT_CACHES.includes(k)).map((k) => caches.delete(k))
      );
      await self.clients.claim();
    })()
  );
});

self.addEventListener('fetch', (event) => {
  const req = event.request;
  if (req.method !== 'GET') return;

  const url = new URL(req.url);

  // 1. Never intercept WebSockets or raw live streaming
  if (url.pathname.startsWith('/ws') || url.pathname.includes('/live/') && url.pathname.includes('/chat')) {
    return;
  }

  // 2. Navigation Requests: Network First -> Cache Fallback (App Shell)
  if (req.mode === 'navigate' || req.headers.get('accept')?.includes('text/html')) {
    event.respondWith(
      (async () => {
        try {
          const controller = new AbortController();
          const timer = setTimeout(() => controller.abort(), 3500);
          const networkRes = await fetch(req, { signal: controller.signal });
          clearTimeout(timer);

          if (networkRes && networkRes.ok) {
            const shellCache = await caches.open(SHELL_CACHE);
            shellCache.put('/', networkRes.clone());
            shellCache.put('/index.html', networkRes.clone());
          }
          return networkRes;
        } catch {
          // Serve cached app shell so the client SPA opens smoothly offline
          const cachedShell =
            (await caches.match('/')) ||
            (await caches.match('/index.html')) ||
            (await caches.match(req));
          if (cachedShell) {
            return cachedShell;
          }
          const fallback = await caches.match('/offline.html');
          return (
            fallback ||
            new Response('<html><body><h1>JOYFLICKX Offline</h1></body></html>', {
              status: 503,
              headers: { 'Content-Type': 'text/html; charset=utf-8' },
            })
          );
        }
      })()
    );
    return;
  }

  // 3. Static Bundles (JS, CSS, Vite assets, Google Fonts): Stale-While-Revalidate
  const isStaticBundle =
    url.pathname.startsWith('/assets/') ||
    url.pathname.startsWith('/src/') ||
    url.pathname.startsWith('/@vite/') ||
    url.pathname.startsWith('/@fs/') ||
    url.pathname.endsWith('.js') ||
    url.pathname.endsWith('.css') ||
    url.hostname.includes('fonts.googleapis.com') ||
    url.hostname.includes('fonts.gstatic.com');

  if (isStaticBundle) {
    event.respondWith(
      (async () => {
        const cached = await caches.match(req);
        const fetchPromise = fetch(req)
          .then(async (netRes) => {
            if (netRes && (netRes.ok || netRes.type === 'opaque')) {
              const staticCache = await caches.open(STATIC_CACHE);
              await staticCache.put(req, netRes.clone());
              trimCache(STATIC_CACHE, 200);
            }
            return netRes;
          })
          .catch(() => cached);

        return cached || fetchPromise;
      })()
    );
    return;
  }

  // 4. Images, Logos, Icons, and Media Assets: Cache First with Background Update
  const isImageOrMedia =
    url.pathname.startsWith('/assets/aistudio/') ||
    url.pathname.startsWith('/storage/media/') ||
    url.pathname.startsWith('/favicon') ||
    url.pathname.startsWith('/icon') ||
    url.pathname.startsWith('/pwa-') ||
    /\.(png|jpe?g|svg|webp|gif|ico|woff2?)$/i.test(url.pathname);

  if (isImageOrMedia) {
    event.respondWith(
      (async () => {
        const cached = (await caches.match(req)) || (await caches.match(url.pathname));
        if (cached) {
          // Revalidate in background when network is active
          fetch(req)
            .then(async (netRes) => {
              if (netRes && (netRes.ok || netRes.type === 'opaque')) {
                const mediaCache = await caches.open(MEDIA_CACHE);
                await mediaCache.put(req, netRes.clone());
                trimCache(MEDIA_CACHE, 150);
              }
            })
            .catch(() => {});
          return cached;
        }

        try {
          const netRes = await fetch(req);
          if (netRes && (netRes.ok || netRes.type === 'opaque')) {
            const mediaCache = await caches.open(MEDIA_CACHE);
            await mediaCache.put(req, netRes.clone());
            trimCache(MEDIA_CACHE, 150);
          }
          return netRes;
        } catch {
          return cached || new Response('', { status: 404, statusText: 'Offline asset not cached' });
        }
      })()
    );
    return;
  }

  // 5. Recent Read API Responses: Network First with Cache Fallback
  if (url.origin === self.location.origin && isCacheableApiRequest(url, req.method)) {
    event.respondWith(
      (async () => {
        try {
          const controller = new AbortController();
          const timer = setTimeout(() => controller.abort(), 3000);
          const netRes = await fetch(req, { signal: controller.signal });
          clearTimeout(timer);

          if (netRes && netRes.ok) {
            const apiCache = await caches.open(API_CACHE);
            await apiCache.put(req.url, netRes.clone());
            trimCache(API_CACHE, 100);
          }
          return netRes;
        } catch {
          // Fall back to recent cached response
          const apiCache = await caches.open(API_CACHE);
          const cached = await apiCache.match(req.url);
          if (cached) {
            const cachedBody = await cached.blob();
            const headers = new Headers(cached.headers);
            headers.set('X-Joyflickx-Offline-Cached', 'true');
            return new Response(cachedBody, {
              status: 200,
              statusText: 'OK (Offline Cached)',
              headers,
            });
          }
          // Graceful JSON fallback for un-cached endpoints
          return new Response(
            JSON.stringify({ error: 'Network unavailable. Showing offline view.', offline: true }),
            {
              status: 503,
              headers: { 'Content-Type': 'application/json; charset=utf-8' },
            }
          );
        }
      })()
    );
    return;
  }
});

self.addEventListener('push', (event) => {
  let payload = {
    title: 'JOYFLICKX',
    body: 'You have a new notification.',
    url: '/?openNotifications=1',
    tag: 'joyflickx-notification',
    icon: '/pwa-192x192.png',
    badge: '/pwa-192x192.png',
    category: 'general',
    requireInteraction: false,
    dedupeKey: '',
    notificationId: null,
    timestamp: Date.now(),
  };

  try {
    if (event.data) {
      const parsed = event.data.json();
      if (parsed && typeof parsed === 'object') {
        payload = {
          title: typeof parsed.title === 'string' && parsed.title ? parsed.title : payload.title,
          body: typeof parsed.body === 'string' && parsed.body ? parsed.body : payload.body,
          url: typeof parsed.url === 'string' && parsed.url ? parsed.url : payload.url,
          tag: typeof parsed.tag === 'string' && parsed.tag ? parsed.tag : payload.tag,
          icon: typeof parsed.icon === 'string' && parsed.icon ? parsed.icon : payload.icon,
          badge: typeof parsed.badge === 'string' && parsed.badge ? parsed.badge : payload.badge,
          category: typeof parsed.category === 'string' ? parsed.category : payload.category,
          requireInteraction: Boolean(parsed.requireInteraction),
          dedupeKey: typeof parsed.dedupeKey === 'string' ? parsed.dedupeKey : '',
          notificationId:
            typeof parsed.notificationId === 'number' && Number.isFinite(parsed.notificationId)
              ? parsed.notificationId
              : null,
          timestamp:
            typeof parsed.timestamp === 'number' && Number.isFinite(parsed.timestamp)
              ? parsed.timestamp
              : Date.now(),
        };
      }
    }
  } catch {
    if (event.data) {
      const text = event.data.text();
      if (text) payload.body = text;
    }
  }

  const dedupeToken =
    payload.dedupeKey ||
    (payload.notificationId ? `notif-${payload.notificationId}` : '');
  if (dedupeToken && isDuplicatePushKey(dedupeToken)) {
    return;
  }

  event.waitUntil(
    (async () => {
      await self.registration.showNotification(payload.title, {
        body: payload.body,
        icon: payload.icon,
        badge: payload.badge,
        tag: payload.tag,
        renotify: true,
        requireInteraction: payload.requireInteraction,
        timestamp: payload.timestamp,
        vibrate: [120, 60, 120],
        data: {
          url: payload.url,
          category: payload.category,
          notificationId: payload.notificationId,
        },
      });

      const windowClients = await self.clients.matchAll({
        type: 'window',
        includeUncontrolled: true,
      });
      for (const client of windowClients) {
        if (client.url.startsWith(self.location.origin)) {
          client.postMessage({
            type: 'JOYFLICKX_PUSH_RECEIVED',
            category: payload.category,
            url: payload.url,
            notificationId: payload.notificationId,
          });
        }
      }
    })()
  );
});

self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  const targetUrl =
    (event.notification.data && typeof event.notification.data.url === 'string'
      ? event.notification.data.url
      : '/?openNotifications=1') || '/';
  const category =
    (event.notification.data && typeof event.notification.data.category === 'string'
      ? event.notification.data.category
      : '') || '';
  const notificationId =
    event.notification.data && typeof event.notification.data.notificationId === 'number'
      ? event.notification.data.notificationId
      : null;

  event.waitUntil(
    self.clients
      .matchAll({ type: 'window', includeUncontrolled: true })
      .then((windowClients) => {
        for (const client of windowClients) {
          if (client.url.startsWith(self.location.origin) && 'focus' in client) {
            client.postMessage({
              type: 'JOYFLICKX_NOTIFICATION_CLICK',
              url: targetUrl,
              category,
              notificationId,
            });
            return client.focus();
          }
        }
        if (self.clients.openWindow) {
          return self.clients.openWindow(targetUrl);
        }
        return undefined;
      })
  );
});

self.addEventListener('pushsubscriptionchange', (event) => {
  const oldSub = event.oldSubscription;
  const appServerKey = oldSub && oldSub.options ? oldSub.options.applicationServerKey : null;
  if (!appServerKey) return;

  event.waitUntil(
    (async () => {
      try {
        const newSub = await self.registration.pushManager.subscribe({
          userVisibleOnly: true,
          applicationServerKey: appServerKey,
        });
        const serialized = typeof newSub.toJSON === 'function' ? newSub.toJSON() : null;
        const windowClients = await self.clients.matchAll({
          type: 'window',
          includeUncontrolled: true,
        });
        for (const client of windowClients) {
          if (client.url.startsWith(self.location.origin)) {
            client.postMessage({
              type: 'JOYFLICKX_PUSH_SUBSCRIPTION_CHANGED',
              subscription: serialized,
            });
          }
        }
      } catch {
        // Re-synced on next app open
      }
    })()
  );
});
