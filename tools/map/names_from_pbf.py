#!/usr/bin/env python3
"""Read place names from OpenStreetMap extracts (already cut down with `osmium tags-filter`) and write names.json
through build_names.build. Areas (islands, bays drawn as polygons) are assembled by pyosmium.

  python3 names_from_pbf.py OUT.json FILE.osm.pbf [FILE.osm.pbf ...]

(c) OpenStreetMap contributors, ODbL 1.0.
"""
from __future__ import annotations

import sys

import osmium

from build_names import build, kind_of

WEST, SOUTH, EAST, NORTH = -136.53, 47.47, -121.83, 56.17


def inside(lat, lon):
    return SOUTH <= lat <= NORTH and WEST <= lon <= EAST


class Names(osmium.SimpleHandler):
    def __init__(self):
        super().__init__()
        self.elements = []

    def _tags(self, o):
        t = {k: v for k, v in o.tags if k in ("name", "place", "natural", "water")}
        return t if t.get("name") and kind_of(t) else None

    def _add_bounds(self, t, lats, lons):
        if not lats:
            return
        clat, clon = (min(lats) + max(lats)) / 2, (min(lons) + max(lons)) / 2
        if inside(clat, clon):
            self.elements.append({"tags": t, "center": {"lat": clat, "lon": clon},
                                  "bounds": {"minlat": min(lats), "maxlat": max(lats), "minlon": min(lons), "maxlon": max(lons)}})

    def node(self, n):
        t = self._tags(n)
        if t and n.location.valid() and inside(n.location.lat, n.location.lon):
            self.elements.append({"tags": t, "lat": n.location.lat, "lon": n.location.lon})

    def way(self, w):
        # Closed ways come again as areas; open ones (a strait drawn as a line) are handled here.
        if w.is_closed():
            return
        t = self._tags(w)
        if not t:
            return
        pts = [(nd.lat, nd.lon) for nd in w.nodes if nd.location.valid()]
        self._add_bounds(t, [p[0] for p in pts], [p[1] for p in pts])

    def area(self, a):
        t = self._tags(a)
        if not t:
            return
        lats, lons = [], []
        for ring in a.outer_rings():
            for nd in ring:
                if nd.location.valid():
                    lats.append(nd.lat)
                    lons.append(nd.lon)
        self._add_bounds(t, lats, lons)


def main():
    out, files = sys.argv[1], sys.argv[2:]
    h = Names()
    for f in files:
        before = len(h.elements)
        h.apply_file(f, locations=True)
        print(f, len(h.elements) - before, "named features", flush=True)
    build(h.elements, out)


if __name__ == "__main__":
    main()
