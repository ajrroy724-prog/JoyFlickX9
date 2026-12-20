# JOYFLICKX — Phased Scaling, Deployment & Operations Guide

This guide documents how to scale JOYFLICKX incrementally without rebuilding the application, breaking existing user data, or activating paid infrastructure before traffic justifies it.

---

## 1. Phased Scaling Roadmap (Cost-Controlled)

### Phase A — Single-Instance Production Launch (Current Default)
- **Active services**: 1 Node.js/Express container + 1 PostgreSQL (Cloud SQL) database.
- **Required env vars**: `NODE_ENV=production`, `SESSION_SECRET`, `APP_URL`, `ALLOWED_ORIGINS`, `SQL_HOST`, `SQL_USER`, `SQL_PASSWORD`, `SQL_DB_NAME`.
- **Optional services inactive by default**: Redis (`REDIS_URL` unset → local event bus), Object Storage (`MEDIA_STORAGE_PROVIDER=postgres`), Read Replica (`SQL_READ_REPLICA_HOST` unset → primary DB).
- **Protections active now**: Bounded FFmpeg concurrency (`MEDIA_FFMPEG_CONCURRENCY=2`), memory-capped caches & rate limiters, SQL `statement_timeout` (30s), LB-safe keep-alive timeouts (65s/66s), and `/api/health/ready` graceful draining (`503 draining` on `SIGTERM`).

### Phase B — Moderate Traffic & Database Optimization
- **Trigger**: Table row counts reaching 50k+ rows in `posts`, `messages`, `notifications`, or `comments`, or slow-query warnings appearing in structured server logs.
- **Actions**:
  1. Apply non-blocking secondary indexes outside a transaction block:
     ```bash
     psql "$DATABASE_URL" --set=ON_ERROR_STOP=1 -f src/db/migrations/0001_future_scale_indexes.sql
     ```
     Rollback if ever needed:
     ```bash
     psql "$DATABASE_URL" --set=ON_ERROR_STOP=1 -f src/db/migrations/0001_future_scale_indexes_rollback.sql
     ```
  2. Tune `DB_SLOW_QUERY_MS` (default `1500`) and `SLOW_REQUEST_MS` (default `1500`) to inspect latency outliers.

### Phase C — Multi-Instance Horizontal Scaling Behind a Load Balancer
- **Trigger**: Sustained CPU > 65%, high concurrent WebSockets, or high-availability (zero-downtime rolling deploy) requirement.
- **Actions**:
  1. Provision a managed Redis instance and set `REDIS_URL=rediss://...` across all app instances.
     - Automatically activates cross-instance WebSocket fan-out (`ws:user`, `ws:live_room`, `ws:call_signal`) and cross-instance Home Feed cache invalidation (`cache:invalidate`) with `originInstanceId` echo suppression and bounded `eventId` deduplication.
     - **Rollback**: Unset `REDIS_URL` and scale to 1 instance; the app returns cleanly to `LocalEventBus`.
  2. Enforce the **PostgreSQL Connection Budget**:
     ```text
     (max_app_instances × DB_POOL_MAX) + 10 (admin/migrations) < postgres max_connections
     ```
     Examples:
     - 100 `max_connections`, 4 instances → set `DB_POOL_MAX=20` (80 total).
     - 100 `max_connections`, 8 instances → set `DB_POOL_MAX=10` (80 total) or add PgBouncer / Cloud SQL connection pooling.
  3. Configure load balancer probes:
     - Liveness: `GET /api/health` (200 OK)
     - Readiness: `GET /api/health/ready` (200 OK; returns `503 draining` immediately on `SIGTERM` or `503 degraded` if PostgreSQL is unreachable)
     - Set `TRUST_PROXY_HOPS` to match exact reverse-proxy hops (`1` for Cloud Run / single LB, `2` for CDN + LB).
  4. Enable sticky sessions on `/api/media/upload*` if using `audio_extract` local temp files, or route all instances identically once Object Storage is enabled.

### Phase D — High-Volume Media, Video Processing & CDN Offload
- **Trigger**: Large cumulative video storage in `media_chunks` (> 20–50 GB), elevated DB I/O during video streaming, or frequent FFmpeg queue saturation (`MEDIA_QUEUE_BUSY`).
- **Actions**:
  1. Provision GCS or S3-compatible bucket + HTTPS CDN (`MEDIA_STORAGE_PROVIDER=gcs|s3`, `MEDIA_BUCKET_NAME`, `MEDIA_CDN_BASE_URL`).
  2. Register the bucket adapter via `src/server/mediaStorage.ts` while keeping existing `storageProvider='postgres'` rows readable without forced bulk migration.
  3. Offload FFmpeg normalization/poster generation by plugging an external worker queue (Cloud Tasks / BullMQ / SQS) into `setMediaJobQueue()` (`src/server/mediaQueue.ts`).

### Phase E — Very Large Scale & Advanced Redundancy
- **Trigger**: Read-heavy PostgreSQL primary CPU saturation or global live-streaming scale.
- **Actions**:
  1. Provision a PostgreSQL read replica and configure `SQL_READ_REPLICA_HOST` (`getReadDb()` in `src/db/index.ts` routes read-only queries to the replica with automatic fallback to primary when unset).
  2. Activate external WebRTC SFU (`LIVEKIT_URL` or `AGORA_APP_ID`) and dedicated TURN relays (`TURN_SERVER_URL`) for large Go Live rooms and strict-NAT calls.
  3. Replace the default in-memory `RateLimitStore` via `setRateLimitStore()` in `src/server/security.ts` with a shared Redis sliding-window store for cluster-wide rate limits.

---

## 2. Container & Zero-Downtime Deployment Checklist
- Build step: `npm run build` (must produce `dist/index.html`).
- Start command: `npm start` (`node server.ts`).
- Ensure identical `SESSION_SECRET` (and `SESSION_SECRET_PREVIOUS` during key rotation) across every container revision.
- Allow at least `15s` container termination grace period (`SIGTERM` triggers immediate `/api/health/ready` 503 draining, sends WebSocket `1001` reconnect frames, closes HTTP server, closes distributed bus, and drains PostgreSQL pools cleanly).
