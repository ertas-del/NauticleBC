#!/usr/bin/env python3
"""Turn OSM features into the learning map's place names, names.json (from Overpass, or names_from_pbf.py).

Each name gets a kind and the zoom from which it is shown: towns early, then big islands, straits and bays by size,
then villages, points and small islets. (c) OpenStreetMap contributors, ODbL 1.0.

  python3 build_names.py OVERPASS.json OUT.json
"""
from __future__ import annotations

import json
import math
import sys

PLACE_ZOOM = {"city": 6, "town": 7, "village": 9, "hamlet": 11, "locality": 12}
WATER = {"strait", "bay", "lagoon"}
LAND = {"island", "islet", "archipelago", "peninsula"}
POINT = {"cape", "spit", "beach", "reef", "shoal", "bare_rock"}


def kind_of(t: dict) -> str | None:
    p, n, w = t.get("place"), t.get("natural"), t.get("water")
    if p in PLACE_ZOOM:
        return "town" if p in ("city", "town") else "village" if p in ("village", "hamlet") else "locality"
    if p in ("island", "islet", "archipelago") or n == "peninsula":
        return "island"
    if n in ("bay", "strait") or w in ("lagoon", "bay"):
        return "water"
    if n in POINT:
        return "point"
    return None


def zoom_for_size(km: float) -> int:
    """Show a feature once it is about 60 dp across on screen (256 dp tiles, about 0.62 of the equator scale here)."""
    if km <= 0:
        return 12
    world_km = 40075 * 0.62
    # On-screen width at zoom z = km / world_km * 256 * 2**z dp; solve for 60 dp.
    z = math.log2(60 * world_km / (256 * km))
    return max(6, min(13, round(z)))


def main(src: str, out: str) -> None:
    build(json.load(open(src))["elements"], out)


def build(elements, out: str) -> None:
    """elements: Overpass-style dicts with tags and either lat/lon or center, and bounds for areas and lines."""
    names = []
    seen = set()
    for e in elements:
        t = e.get("tags", {})
        name = t.get("name")
        kind = kind_of(t)
        if not name or not kind:
            continue
        if "center" in e:
            lat, lon = e["center"]["lat"], e["center"]["lon"]
        elif "lat" in e:
            lat, lon = e["lat"], e["lon"]
        else:
            continue
        b = e.get("bounds")
        km = 0.0
        if b:
            dy = (b["maxlat"] - b["minlat"]) * 111.2
            dx = (b["maxlon"] - b["minlon"]) * 111.2 * math.cos(math.radians(lat))
            km = max(dx, dy)
        if t.get("place") in PLACE_ZOOM:
            z = PLACE_ZOOM[t["place"]]
        elif kind == "point":
            z = 12 if t.get("natural") in ("cape", "spit") else 13
        elif t.get("place") == "islet":
            z = max(12, zoom_for_size(km))
        else:
            z = zoom_for_size(km) if b else 12
        key = (name, round(lat, 2), round(lon, 2))
        if key in seen:
            continue
        seen.add(key)
        names.append({"n": name, "k": kind, "lat": round(lat, 5), "lon": round(lon, 5), "z": z, "s": round(km, 1)})
    # Bigger and more important first, so they win when labels collide.
    order = {"town": 0, "water": 1, "island": 2, "village": 3, "point": 4, "locality": 5}
    names.sort(key=lambda n: (n["z"], order[n["k"]], -n["s"]))
    json.dump({"attribution": "(c) OpenStreetMap contributors, ODbL 1.0", "names": names},
              open(out, "w"), ensure_ascii=False, separators=(",", ":"))
    by = {}
    for n in names:
        by[n["k"]] = by.get(n["k"], 0) + 1
    print(f"{len(names)} names", by)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
