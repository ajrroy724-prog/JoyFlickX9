#!/usr/bin/env bash
set -euo pipefail

# Generates all Android launcher icons, adaptive foregrounds, round icons, and
# portrait/landscape splash screens directly from the existing official JOYFLICKX logo.
ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
RES_DIR="$ROOT_DIR/android/app/src/main/res"
LOGO_SRC="$ROOT_DIR/public/pwa-512x512.png"
MASKABLE_SRC="$ROOT_DIR/public/pwa-maskable-512x512.png"

if [ ! -f "$LOGO_SRC" ]; then
  echo "ERROR: Official JOYFLICKX logo not found at $LOGO_SRC" >&2
  exit 1
fi

if ! command -v convert >/dev/null 2>&1; then
  echo "ERROR: ImageMagick 'convert' is required to generate Android PNG densities." >&2
  exit 1
fi

# Remove Capacitor default placeholder XML foreground/background drawables so official PNGs are used
rm -f "$RES_DIR/drawable-v24/ic_launcher_foreground.xml" "$RES_DIR/drawable/ic_launcher_background.xml"

declare -A ICON_SIZES=(
  [mdpi]=48
  [hdpi]=72
  [xhdpi]=96
  [xxhdpi]=144
  [xxxhdpi]=192
)

declare -A FOREGROUND_SIZES=(
  [mdpi]=108
  [hdpi]=162
  [xhdpi]=216
  [xxhdpi]=324
  [xxxhdpi]=432
)

for density in mdpi hdpi xhdpi xxhdpi xxxhdpi; do
  dir="$RES_DIR/mipmap-$density"
  mkdir -p "$dir"
  size="${ICON_SIZES[$density]}"
  fg_size="${FOREGROUND_SIZES[$density]}"
  fg_inner=$(( fg_size * 68 / 100 ))

  # Standard square launcher icon from official JOYFLICKX logo
  convert "$LOGO_SRC" -resize "${size}x${size}" -strip "$dir/ic_launcher.png"

  # Circular round launcher icon from official JOYFLICKX logo
  convert "$LOGO_SRC" -resize "${size}x${size}" \
    \( +clone -alpha extract -draw "fill black polygon 0,0 0,${size} ${size},${size} ${size},0 fill white circle $((size/2)),$((size/2)) $((size/2)),0" \) \
    -alpha off -compose CopyOpacity -composite -strip "$dir/ic_launcher_round.png"

  # Adaptive icon foreground (safe-zone padded inside transparent 108dp canvas)
  src_for_fg="$LOGO_SRC"
  if [ -f "$MASKABLE_SRC" ]; then
    src_for_fg="$LOGO_SRC"
  fi
  convert -size "${fg_size}x${fg_size}" xc:none \
    \( "$src_for_fg" -resize "${fg_inner}x${fg_inner}" \) \
    -gravity center -composite -strip "$dir/ic_launcher_foreground.png"
done

# Branded dark-navy (#071127) Splash Screens using official JOYFLICKX logo
generate_splash() {
  local out_path="$1"
  local w="$2"
  local h="$3"
  local min_dim=$(( w < h ? w : h ))
  local icon_dim=$(( min_dim * 34 / 100 ))
  mkdir -p "$(dirname "$out_path")"
  convert -size "${w}x${h}" "xc:#071127" \
    \( "$LOGO_SRC" -resize "${icon_dim}x${icon_dim}" \) \
    -gravity center -composite -strip "$out_path"
}

generate_splash "$RES_DIR/drawable/splash.png" 1080 1920
generate_splash "$RES_DIR/drawable-port-mdpi/splash.png" 320 480
generate_splash "$RES_DIR/drawable-port-hdpi/splash.png" 480 800
generate_splash "$RES_DIR/drawable-port-xhdpi/splash.png" 720 1280
generate_splash "$RES_DIR/drawable-port-xxhdpi/splash.png" 960 1600
generate_splash "$RES_DIR/drawable-port-xxxhdpi/splash.png" 1280 1920
generate_splash "$RES_DIR/drawable-land-mdpi/splash.png" 480 320
generate_splash "$RES_DIR/drawable-land-hdpi/splash.png" 800 480
generate_splash "$RES_DIR/drawable-land-xhdpi/splash.png" 1280 720
generate_splash "$RES_DIR/drawable-land-xxhdpi/splash.png" 1600 960
generate_splash "$RES_DIR/drawable-land-xxxhdpi/splash.png" 1920 1280

echo "Generated all JOYFLICKX Android launcher icons and splash screens from $LOGO_SRC."
