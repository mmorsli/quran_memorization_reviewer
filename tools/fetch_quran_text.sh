#!/usr/bin/env bash
# Downloads the Uthmani Quran text from the Tanzil Project into the app's assets.
# Tanzil text is CC BY 3.0: use it unmodified, credit Tanzil, and link to tanzil.net.
set -euo pipefail
out="$(dirname "$0")/../app/src/main/assets/quran-uthmani.txt"
mkdir -p "$(dirname "$out")"
curl -fsSL --retry 3 \
  "https://tanzil.net/pub/download/index.php?marks=true&sajdah=true&rub=true&tatweel=true&quranType=uthmani&outType=txt-2&agree=true" \
  -o "$out"
count=$(grep -c '^[0-9]*|[0-9]*|' "$out" || true)
if [ "$count" -ne 6236 ]; then
  echo "Expected 6236 ayahs in $out, found $count" >&2
  head -5 "$out" >&2
  exit 1
fi
echo "Saved $count ayahs to $out"
