#!/usr/bin/env bash
# Downloads the learning map data from the map-data release into the app's assets. Needs GH_TOKEN.
# If the release or a file is missing the build carries on, and the app says the map is not in this build.
set -u
dest="app/src/main/assets/map"
mkdir -p "$dest"
for f in coast.bin names.json lights.json depth.bin sst.json vts.json; do
  if gh release download map-data -p "$f" -D "$dest" --clobber 2>/dev/null; then
    echo "map data: $f $(stat -c %s "$dest/$f") bytes"
  else
    echo "map data: $f not available; building without it"
  fi
done
