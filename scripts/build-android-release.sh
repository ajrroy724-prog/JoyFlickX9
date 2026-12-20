#!/usr/bin/env bash
set -euo pipefail

# JOYFLICKX Repeatable Android Release APK + AAB Build & Signing Script
# - Isolates all Gradle caches and subproject buildDirs in /tmp (never floods workspace)
# - Runs assembleRelease FIRST, then bundleRelease SEPARATELY
# - Uses 1GB heap, SerialGC, ActiveProcessorCount=2, single worker, AAPT2 pool=1, PNG crunching off
# - Enforces a bounded process-group + GradleDaemon timeout so no child JVM can ever stall or orphan
# - Verifies APK cryptographic signature via apksigner, verifies AAB via jarsigner,
#   computes SHA-256 checksums, and atomically publishes release-manifest.json

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
ANDROID_DIR="$ROOT_DIR/android"
SIGNING_DIR="$ROOT_DIR/.android-signing"
RELEASES_DIR="$ROOT_DIR/storage/android-releases"

export ANDROID_HOME="${ANDROID_HOME:-/opt/android-sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/build-tools/34.0.0:$PATH"

if ! command -v java >/dev/null 2>&1; then
  echo "ERROR: Java (JDK 17) is not installed or not in PATH." >&2
  exit 1
fi

if ! command -v keytool >/dev/null 2>&1; then
  echo "ERROR: keytool is not available." >&2
  exit 1
fi

if ! command -v jarsigner >/dev/null 2>&1; then
  echo "ERROR: jarsigner is not available." >&2
  exit 1
fi

if [ ! -d "$ANDROID_HOME/platforms/android-34" ]; then
  echo "ERROR: Android SDK platform android-34 not found under $ANDROID_HOME." >&2
  exit 1
fi

APKSIGNER_BIN="$(find "$ANDROID_HOME/build-tools" -maxdepth 2 -name apksigner 2>/dev/null | sort -V | tail -n 1 || true)"
if [ -z "$APKSIGNER_BIN" ] || [ ! -x "$APKSIGNER_BIN" ]; then
  echo "ERROR: apksigner not found in $ANDROID_HOME/build-tools." >&2
  exit 1
fi

# Resolve authoritative app version from src/lib/appVersion.ts
VERSION_NAME="${JOYFLICKX_ANDROID_VERSION_NAME:-$(node -e "
  const fs = require('fs');
  const txt = fs.readFileSync('$ROOT_DIR/src/lib/appVersion.ts', 'utf8');
  const m = txt.match(/APP_SEMVER\s*=\s*'([^']+)'/);
  console.log(m ? m[1] : '1.0.0');
")}"

RELEASE_DATE="${JOYFLICKX_ANDROID_RELEASE_DATE:-$(node -e "
  const fs = require('fs');
  const txt = fs.readFileSync('$ROOT_DIR/src/lib/appVersion.ts', 'utf8');
  const m = txt.match(/APP_RELEASE_DATE\s*=\s*'([^']+)'/);
  console.log(m ? m[1] : new Date().toISOString().slice(0, 10));
")}"

VERSION_CODE="${JOYFLICKX_ANDROID_VERSION_CODE:-$(node -e "
  const parts = '$VERSION_NAME'.split('.').map((n) => parseInt(n, 10) || 0);
  console.log(parts[0] * 10000 + parts[1] * 100 + parts[2]);
")}"

TARGET_SERVER_URL="${CAPACITOR_SERVER_URL:-${APP_URL:-https://ais-dev-clbeof3oma3dfzl7s7fzfx-702996229196.asia-southeast1.run.app}}"
TARGET_SERVER_URL="${TARGET_SERVER_URL%/}"
if [[ "$TARGET_SERVER_URL" != https://* ]]; then
  echo "ERROR: CAPACITOR_SERVER_URL / APP_URL must use HTTPS (got: $TARGET_SERVER_URL)." >&2
  exit 1
fi

echo "==> Building JOYFLICKX Android v${VERSION_NAME} (versionCode ${VERSION_CODE}) for ${TARGET_SERVER_URL}"

# Sync capacitor.config.json with authoritative HTTPS server URL and versioned UA
node -e "
  const fs = require('fs');
  const cfgPath = '$ROOT_DIR/capacitor.config.json';
  const cfg = JSON.parse(fs.readFileSync(cfgPath, 'utf8'));
  const serverUrl = '$TARGET_SERVER_URL';
  const host = new URL(serverUrl).hostname;
  cfg.server = cfg.server || {};
  cfg.server.url = serverUrl;
  cfg.server.cleartext = false;
  cfg.server.androidScheme = 'https';
  cfg.server.errorPath = 'offline.html';
  const nav = new Set(Array.isArray(cfg.server.allowNavigation) ? cfg.server.allowNavigation : []);
  nav.add(host);
  nav.add('accounts.google.com');
  nav.add('*.firebaseapp.com');
  nav.add('apis.google.com');
  cfg.server.allowNavigation = Array.from(nav);
  cfg.android = cfg.android || {};
  cfg.android.appendUserAgent = 'JOYFLICKXAndroidApp/${VERSION_NAME}';
  cfg.android.webContentsDebuggingEnabled = false;
  fs.writeFileSync(cfgPath, JSON.stringify(cfg, null, 2) + '\n');
"

# Ensure local.properties points Gradle to Android SDK
printf 'sdk.dir=%s\n' "$ANDROID_HOME" > "$ANDROID_DIR/local.properties"

# Ensure persistent private signing keystore exists (NEVER overwrite an existing keystore!)
mkdir -p "$SIGNING_DIR"
chmod 700 "$SIGNING_DIR"
KEYSTORE_PROPS_FILE="$ANDROID_DIR/keystore.properties"

if [ -n "${JOYFLICKX_KEYSTORE_PATH:-}" ] && [ -n "${JOYFLICKX_KEYSTORE_PASSWORD:-}" ] && [ -n "${JOYFLICKX_KEY_ALIAS:-}" ] && [ -n "${JOYFLICKX_KEY_PASSWORD:-}" ]; then
  if [ ! -f "$JOYFLICKX_KEYSTORE_PATH" ] || [ ! -s "$JOYFLICKX_KEYSTORE_PATH" ]; then
    echo "ERROR: JOYFLICKX_KEYSTORE_PATH does not point to a valid non-empty keystore file." >&2
    exit 1
  fi
  echo "==> Using release signing credentials from environment variables."
elif [ "${CI:-false}" = "true" ] || [ "${JOYFLICKX_REQUIRE_SIGNING_ENV:-0}" = "1" ]; then
  echo "ERROR: Release signing environment variables are incomplete in CI mode. Refusing to generate an ephemeral keystore." >&2
  exit 1
elif [ -f "$KEYSTORE_PROPS_FILE" ]; then
  echo "==> Using existing local signing configuration at android/keystore.properties."
else
  DEFAULT_KEYSTORE="$SIGNING_DIR/joyflickx-release.keystore"
  DEFAULT_ALIAS="joyflickx-release"
  if [ -f "$DEFAULT_KEYSTORE" ]; then
    echo "ERROR: Keystore exists at $DEFAULT_KEYSTORE but android/keystore.properties and env credentials are missing. Refusing to overwrite existing keystore." >&2
    exit 1
  fi
  echo "==> Generating persistent release keystore outside public web directories..."
  GEN_PASS="$(node -e "console.log(require('crypto').randomBytes(24).toString('base64url'))")"
  keytool -genkeypair \
    -v \
    -keystore "$DEFAULT_KEYSTORE" \
    -storetype PKCS12 \
    -alias "$DEFAULT_ALIAS" \
    -keyalg RSA \
    -keysize 4096 \
    -sigalg SHA256withRSA \
    -validity 10000 \
    -storepass "$GEN_PASS" \
    -keypass "$GEN_PASS" \
    -dname "CN=JOYFLICKX, OU=Mobile Engineering, O=JOYFLICKX, L=Global, S=Digital, C=IN" >/dev/null 2>&1
  chmod 600 "$DEFAULT_KEYSTORE"
  cat > "$KEYSTORE_PROPS_FILE" <<EOF
storeFile=$DEFAULT_KEYSTORE
storePassword=$GEN_PASS
keyAlias=$DEFAULT_ALIAS
keyPassword=$GEN_PASS
EOF
  chmod 600 "$KEYSTORE_PROPS_FILE"
  echo "==> Created persistent PKCS12 4096-bit RSA release keystore at $DEFAULT_KEYSTORE (chmod 600, gitignored)."
fi

# Step 1: Build web bundle & sync Capacitor Android assets (unless SKIP_WEB_BUILD=1)
cd "$ROOT_DIR"
if [ "${SKIP_WEB_BUILD:-0}" != "1" ]; then
  NODE_ENV=production npm run build
fi
npx cap sync android

# Step 2: Stage Android project + Capacitor plugins into /tmp so Gradle NEVER touches /app/applet
# This completely avoids virtual-filesystem lock contention while preserving all workspace source files.
export JOYFLICKX_ANDROID_VERSION_NAME="$VERSION_NAME"
export JOYFLICKX_ANDROID_VERSION_CODE="$VERSION_CODE"
export GRADLE_USER_HOME="${GRADLE_USER_HOME:-/tmp/jf-gradle-home}"

JVM_ARGS="-Xmx1024m -XX:MaxMetaspaceSize=384m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:ActiveProcessorCount=1 -Djava.util.concurrent.ForkJoinPool.common.parallelism=1 -Dfile.encoding=UTF-8"
export GRADLE_OPTS="${JVM_ARGS} -Dorg.gradle.daemon=false -Dorg.gradle.vfs.watch=false -Dorg.gradle.native=false"

STAGE_ROOT="/tmp/jf-android-stage"
STAGE_ANDROID_DIR="$STAGE_ROOT/android"
GRADLE_BUILD_ROOT="/tmp/jf-android-build"
GRADLE_CACHE_DIR="/tmp/jf-gradle-project-cache"
GRADLE_INIT_SCRIPT="/tmp/jf-gradle-build-dir.init.gradle"
BUILD_TIMEOUT_SEC="${JOYFLICKX_GRADLE_TIMEOUT_SEC:-240}"
MAX_WORKERS="${JOYFLICKX_GRADLE_MAX_WORKERS:-1}"

rm -rf "$STAGE_ROOT"
mkdir -p "$STAGE_ROOT/node_modules/@capacitor" "$GRADLE_USER_HOME" "$GRADLE_BUILD_ROOT" "$GRADLE_CACHE_DIR"
cp -a "$ANDROID_DIR" "$STAGE_ANDROID_DIR"
for cap_pkg in android app network splash-screen status-bar; do
  if [ -d "$ROOT_DIR/node_modules/@capacitor/$cap_pkg" ]; then
    cp -a "$ROOT_DIR/node_modules/@capacitor/$cap_pkg" "$STAGE_ROOT/node_modules/@capacitor/$cap_pkg"
  fi
done
chmod +x "$STAGE_ANDROID_DIR/gradlew"

cat > "$GRADLE_INIT_SCRIPT" <<EOF
beforeProject { proj ->
    proj.buildDir = new File("$GRADLE_BUILD_ROOT", proj.name)
}
EOF

# Clean any leftover temporary Gradle directories inside the workspace (never touches source or signing keys)
rm -rf "$ANDROID_DIR/.gradle" "$ANDROID_DIR/build" "$ANDROID_DIR/app/build"

GRADLE_COMMON_ARGS=(
  --no-daemon
  --no-watch-fs
  --no-parallel
  --console=plain
  --max-workers="$MAX_WORKERS"
  --project-cache-dir "$GRADLE_CACHE_DIR"
  --init-script "$GRADLE_INIT_SCRIPT"
  -Dorg.gradle.jvmargs="$JVM_ARGS"
  -Dorg.gradle.vfs.watch=false
  -Dorg.gradle.native=false
  -Pandroid.aapt2ThreadPoolSize=1
  -Pandroid.enablePngCrunching=false
  -x lintVitalRelease
  -x lintVitalAnalyzeRelease
  -x lintVitalReportRelease
)

kill_gradle_tree() {
  local pgid="${1:-}"
  if [ -n "$pgid" ]; then
    kill -TERM "-$pgid" 2>/dev/null || true
    sleep 2
    kill -KILL "-$pgid" 2>/dev/null || true
  fi
  pkill -TERM -f "org.gradle.launcher" 2>/dev/null || true
  pkill -TERM -f "/aapt2" 2>/dev/null || true
  sleep 2
  pkill -KILL -f "org.gradle.launcher" 2>/dev/null || true
  pkill -KILL -f "/aapt2" 2>/dev/null || true
}

run_gradle_bounded() {
  local label="$1"
  local task="$2"
  local log_file="/tmp/jf-gradle-${task}.log"
  rm -f "$log_file"

  echo "==> ${label} (task=${task}, heap=1GB, workers=${MAX_WORKERS}, timeout=${BUILD_TIMEOUT_SEC}s, staged=/tmp)..."
  cd "$STAGE_ANDROID_DIR"
  setsid ./gradlew "${GRADLE_COMMON_ARGS[@]}" "$task" >"$log_file" 2>&1 < /dev/null &
  local pid=$!
  local elapsed=0
  local last_reported=""

  while kill -0 "$pid" 2>/dev/null; do
    if [ "$elapsed" -ge "$BUILD_TIMEOUT_SEC" ]; then
      echo "ERROR: Gradle task '${task}' exceeded bounded timeout (${BUILD_TIMEOUT_SEC}s). Terminating process group and Gradle daemons..." >&2
      kill_gradle_tree "$pid"
      echo "=== Last 50 lines of ${log_file} ===" >&2
      tail -n 50 "$log_file" >&2 || true
      return 124
    fi
    if [ $((elapsed % 20)) -eq 0 ] && [ "$elapsed" -gt 0 ]; then
      local cur_line
      cur_line="$(grep -E '^> Task ' "$log_file" 2>/dev/null | tail -n 1 || true)"
      if [ -n "$cur_line" ] && [ "$cur_line" != "$last_reported" ]; then
        echo "    [${elapsed}s] $cur_line"
        last_reported="$cur_line"
      else
        echo "    [${elapsed}s] still running (${cur_line:-configuring})..."
      fi
    fi
    sleep 2
    elapsed=$((elapsed + 2))
  done

  local rc=0
  wait "$pid" || rc=$?
  pkill -TERM -f "org.gradle.launcher" 2>/dev/null || true
  pkill -TERM -f "/aapt2" 2>/dev/null || true

  if [ "$rc" -ne 0 ]; then
    echo "ERROR: Gradle task '${task}' failed with exit code ${rc}." >&2
    echo "=== Last 60 lines of ${log_file} ===" >&2
    tail -n 60 "$log_file" >&2 || true
    return "$rc"
  fi
  echo "==> ${task} succeeded in ${elapsed}s."
  tail -n 10 "$log_file" || true
  return 0
}

run_gradle_bounded "[1/2] Building signed Release APK" "assembleRelease"

RAW_APK="$GRADLE_BUILD_ROOT/app/outputs/apk/release/app-release.apk"
if [ ! -f "$RAW_APK" ]; then
  echo "ERROR: Expected signed release APK was not generated at $RAW_APK" >&2
  exit 1
fi

run_gradle_bounded "[2/2] Building signed Release AAB" "bundleRelease"

RAW_AAB="$GRADLE_BUILD_ROOT/app/outputs/bundle/release/app-release.aab"
if [ ! -f "$RAW_AAB" ]; then
  echo "ERROR: Expected signed release AAB was not generated at $RAW_AAB" >&2
  exit 1
fi

# Step 3: Strictly verify APK cryptographic signature with apksigner and AAB with jarsigner + bundletool
echo "==> Verifying APK digital signature with apksigner..."
VERIFY_OUTPUT="$("$APKSIGNER_BIN" verify --verbose --print-certs "$RAW_APK")"
echo "$VERIFY_OUTPUT"

CERT_SHA256="$(printf '%s\n' "$VERIFY_OUTPUT" | grep -i 'Signer #1 certificate SHA-256 digest:' | head -n 1 | awk -F': ' '{print $2}' | tr -d '[:space:]')"
if [ -z "$CERT_SHA256" ]; then
  echo "ERROR: Failed to extract signing certificate SHA-256 fingerprint from apksigner output." >&2
  exit 1
fi

V2_VERIFIED="$(printf '%s\n' "$VERIFY_OUTPUT" | grep -i 'Verified using v2 scheme' | head -n 1 | grep -qi 'true' && echo 'true' || echo 'false')"
V3_VERIFIED="$(printf '%s\n' "$VERIFY_OUTPUT" | grep -i 'Verified using v3 scheme' | head -n 1 | grep -qi 'true' && echo 'true' || echo 'false')"

echo "==> Verifying AAB digital signature with jarsigner..."
JARSIGNER_LOG="/tmp/jf-jarsigner-verify.log"
jarsigner -verify -verbose -certs "$RAW_AAB" > "$JARSIGNER_LOG"
tail -n 25 "$JARSIGNER_LOG"

BUNDLETOOL_JAR="${BUNDLETOOL_JAR:-/tmp/bundletool-all.jar}"
if [ -f "$BUNDLETOOL_JAR" ]; then
  echo "==> Validating AAB structure with bundletool validate..."
  java -jar "$BUNDLETOOL_JAR" validate --bundle="$RAW_AAB"
elif [ "${CI:-false}" = "true" ] || [ "${JOYFLICKX_REQUIRE_BUNDLETOOL:-0}" = "1" ]; then
  echo "ERROR: bundletool JAR is required for CI AAB validation but was not found at $BUNDLETOOL_JAR." >&2
  exit 1
fi

# Step 4: Publish verified signed artifacts to private storage/android-releases/
mkdir -p "$RELEASES_DIR"
APK_FILENAME="JOYFLICKX-v${VERSION_NAME}-android-release.apk"
AAB_FILENAME="JOYFLICKX-v${VERSION_NAME}-android-release.aab"
APK_DEST="$RELEASES_DIR/$APK_FILENAME"
AAB_DEST="$RELEASES_DIR/$AAB_FILENAME"

cp -f "$RAW_APK" "$APK_DEST"
cp -f "$RAW_AAB" "$AAB_DEST"
chmod 644 "$APK_DEST" "$AAB_DEST"

APK_SIZE="$(stat -c%s "$APK_DEST")"
AAB_SIZE="$(stat -c%s "$AAB_DEST")"
APK_SHA256="$(sha256sum "$APK_DEST" | awk '{print $1}')"
AAB_SHA256="$(sha256sum "$AAB_DEST" | awk '{print $1}')"

# Write verified release manifest atomically
node -e "
  const fs = require('fs');
  const manifest = {
    appName: 'JOYFLICKX',
    packageId: 'com.joyflickx.app',
    versionName: '$VERSION_NAME',
    versionCode: Number('$VERSION_CODE'),
    releaseDate: '$RELEASE_DATE',
    minAndroidVersion: 'Android 7.0 (Nougat)',
    minSdk: 24,
    targetSdk: 34,
    targetServerUrl: '$TARGET_SERVER_URL',
    filename: '$APK_FILENAME',
    fileSizeBytes: Number('$APK_SIZE'),
    sha256: '$APK_SHA256',
    signingCertSha256: '$CERT_SHA256',
    signatureVerified: true,
    signatureSchemes: {
      v2: '$V2_VERIFIED' === 'true',
      v3: '$V3_VERIFIED' === 'true',
    },
    aabConfigured: true,
    aabFilename: '$AAB_FILENAME',
    aabFileSizeBytes: Number('$AAB_SIZE'),
    aabSha256: '$AAB_SHA256',
    builtAt: new Date().toISOString(),
    releaseNotes: [
      'Full-screen native Android shell for JOYFLICKX connected directly to your live JOYFLICKX account, media, and chat.',
      'Native Android launcher icon, dark navy splash screen, portrait and landscape support, and hardware Back navigation.',
      'Android runtime Camera and Microphone permission handling for Flick Camera, AR Lenses, Stories, and WebRTC calls.',
      'HTTPS-only network security configuration with graceful offline detection and connection retry screen.'
    ],
  };
  const tmp = '$RELEASES_DIR/release-manifest.json.tmp';
  const dest = '$RELEASES_DIR/release-manifest.json';
  fs.writeFileSync(tmp, JSON.stringify(manifest, null, 2) + '\n');
  fs.renameSync(tmp, dest);
"

echo ""
echo "✅ Signed JOYFLICKX Release APK ready: $APK_DEST ($APK_SIZE bytes)"
echo "   APK SHA-256 : $APK_SHA256"
echo "   Cert SHA-256: $CERT_SHA256"
echo "✅ Signed JOYFLICKX Release AAB ready: $AAB_DEST ($AAB_SIZE bytes)"
echo "   AAB SHA-256 : $AAB_SHA256"
