#!/usr/bin/env python3
"""Build the BC learning map's land and coastline tiles from OpenStreetMap land polygons.

Runs in GitHub Actions (tools/map/README.md, .github/workflows/map-data.yml); it needs shapely and pyogrio, and the
land-polygons-split-4326 shapefile from osmdata.openstreetmap.de (ODbL, (c) OpenStreetMap contributors).

  python3 build_coast_tiles.py LAND_POLYGONS.shp OUT.bin [--max-zoom 12]

Steps: read the land pieces inside the BC coast box, union them (which removes the artificial split edges), project
to Web Mercator world units (0..1), then for each zoom simplify to half a display pixel and cut the result into XYZ
tiles by recursive quartering (so the huge mainland polygon is clipped cheaply). The coastline is the boundary of
the simplified land, trimmed to inside the box so the box edges are not drawn as shore.

Learning map only. Not for navigation.
"""
from __future__ import annotations

import argparse
import math
import sys
import time

import numpy as np
import pyogrio
import shapely
from shapely.geometry import box

from tilecodec import BUFFER, EXTENT, clean, encode_tile, write_file

# The BC coast with the Alaska and Washington shores around it. Odd values so the box never lines up with the
# 1-degree grid OSM splits its land polygons on.
WEST, SOUTH, EAST, NORTH = -136.53, 47.47, -121.83, 56.17
MIN_ZOOM = 5
TILE_PX = 256


def mx(lon):
    return (np.asarray(lon) + 180.0) / 360.0


def my(lat):
    lat = np.radians(np.asarray(lat))
    return (1.0 - np.log(np.tan(lat) + 1.0 / np.cos(lat)) / math.pi) / 2.0


def to_world(geom):
    return shapely.transform(geom, lambda c: np.column_stack([mx(c[:, 0]), my(c[:, 1])]))


def polygons_only(geom):
    """All the polygons in a geometry, however deeply it nests collections; lines and points are dropped."""
    parts = list(shapely.get_parts(geom))
    out = []
    while parts:
        g = parts.pop()
        t = shapely.get_type_id(g)
        if t == 3:
            out.append(g)
        elif t in (6, 7):
            parts.extend(shapely.get_parts(g))
    return np.array(out, dtype=object)


def log(*a):
    print(time.strftime("%H:%M:%S"), *a, flush=True)


def tile_range(z):
    n = 2 ** z
    x0 = int(math.floor(float(mx(WEST)) * n))
    x1 = int(math.floor(float(mx(EAST)) * n))
    y0 = int(math.floor(float(my(NORTH)) * n))
    y1 = int(math.floor(float(my(SOUTH)) * n))
    return x0, x1, y0, y1


def rings_of(geom):
    out = []
    for g in getattr(geom, "geoms", [geom]):
        if g.geom_type == "Polygon":
            out.append(np.asarray(g.exterior.coords))
            out.extend(np.asarray(r.coords) for r in g.interiors)
        elif g.geom_type in ("MultiPolygon", "GeometryCollection"):
            out.extend(rings_of(g))
    return out


def lines_of(geom):
    out = []
    for g in getattr(geom, "geoms", [geom]):
        if g.geom_type in ("LineString", "LinearRing"):
            out.append(np.asarray(g.coords))
        elif g.geom_type in ("MultiLineString", "GeometryCollection"):
            out.extend(lines_of(g))
    return out


def quantize(coords, z, x, y, closed):
    n = 2 ** z
    q = np.rint((coords[:, :2] * n - np.array([x, y])) * EXTENT).astype(np.int64)
    return clean([(int(a), int(b)) for a, b in q], closed)


def cut(land, coast, z_target, tiles, stats, bbox_world):
    """Recursively quarter from zoom 0, emitting tiles at z_target."""
    pad = BUFFER / EXTENT
    x0, x1, y0, y1 = tile_range(z_target)

    def rec(lg, cg, z, x, y):
        n = 2 ** z
        b = (x / n, y / n, (x + 1) / n, (y + 1) / n)
        if z == z_target:
            if not (x0 <= x <= x1 and y0 <= y <= y1):
                return
            if lg is None and cg is None:
                return
            if lg == "full":
                tiles[(z, x, y)] = encode_tile(True, [], [])
                stats["full"] += 1
                return
            rings = [r for r in (quantize(c, z, x, y, True) for c in rings_of(lg)) if r] if lg is not None else []
            lines = [l for l in (quantize(c, z, x, y, False) for c in lines_of(cg)) if l] if cg is not None else []
            if rings or lines:
                tiles[(z, x, y)] = encode_tile(False, rings, lines)
                stats["coast"] += 1
                stats["points"] += sum(map(len, rings)) + sum(map(len, lines))
            return
        for dx in (0, 1):
            for dy in (0, 1):
                cx, cy, cz = 2 * x + dx, 2 * y + dy, z + 1
                m = 2 ** cz
                # Skip children wholly outside the target tile range.
                shift = z_target - cz
                if (cx + 1) << shift <= x0 or cx << shift > x1 or (cy + 1) << shift <= y0 or cy << shift > y1:
                    continue
                cb = (cx / m - pad / m, cy / m - pad / m, (cx + 1) / m + pad / m, (cy + 1) / m + pad / m)
                if lg == "full":
                    clg = "full"
                elif lg is None:
                    clg = None
                else:
                    clg = shapely.clip_by_rect(lg, *cb)
                    if clg.is_empty:
                        clg = None
                    elif cg is not None and shapely.clip_by_rect(cg, *cb).is_empty:
                        # No shore in this child: it is all land or all water.
                        inner = box(cx / m, cy / m, (cx + 1) / m, (cy + 1) / m).intersection(bbox_world)
                        clg = "full" if clg.area >= inner.area * 0.999 else None
                ccg = None if (cg is None or clg == "full") else shapely.clip_by_rect(cg, *cb)
                if ccg is not None and ccg.is_empty:
                    ccg = None
                rec(clg, ccg, cz, cx, cy)

    rec(land, coast, 0, 0, 0)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("land_shp")
    ap.add_argument("out")
    ap.add_argument("--max-zoom", type=int, default=13)
    a = ap.parse_args()

    log("reading land polygons in", (WEST, SOUTH, EAST, NORTH))
    meta, _, geoms, _ = pyogrio.raw.read(a.land_shp, bbox=(WEST - 0.5, SOUTH - 0.5, EAST + 0.5, NORTH + 0.5))
    pieces = shapely.from_wkb(geoms)
    log(len(pieces), "pieces,", int(shapely.get_num_coordinates(pieces).sum()), "points")
    land = shapely.union_all(pieces)
    land = shapely.make_valid(land)
    log("union done:", int(shapely.get_num_coordinates(land)), "points")
    land = to_world(land)
    bbox_world = box(float(mx(WEST)), float(my(NORTH)), float(mx(EAST)), float(my(SOUTH)))
    inner_world = bbox_world.buffer(-1e-9)

    tiles: dict = {}
    current = land
    for z in range(a.max_zoom, MIN_ZOOM - 1, -1):
        tol = 0.5 / (TILE_PX * 2 ** z)
        current = shapely.simplify(current, tol, preserve_topology=True)
        # Islets smaller than about 1.5 display pixels across are dropped at this zoom and the ones below it,
        # so the overview stays quick to draw; they come back as you zoom in.
        px = 1.0 / (TILE_PX * 2 ** z)
        parts = polygons_only(current)
        keep = parts[shapely.area(parts) >= (1.5 * px) ** 2]
        dropped = len(parts) - len(keep)
        current = shapely.multipolygons(keep) if len(keep) else current
        clipped = shapely.clip_by_rect(current, *bbox_world.bounds)
        coast = shapely.intersection(shapely.boundary(clipped), inner_world)
        stats = {"full": 0, "coast": 0, "points": 0}
        cut(clipped, coast, z, tiles, stats, bbox_world)
        log(f"z{z}: dropped {dropped} islets, tol {tol:.2e}, land {int(shapely.get_num_coordinates(clipped))} pts, "
            f"{stats['coast']} shore tiles, {stats['full']} land tiles, {stats['points']} tile points")

    size = write_file(a.out, tiles)
    log(f"wrote {a.out}: {len(tiles)} tiles, {size / 1e6:.1f} MB")


if __name__ == "__main__":
    sys.exit(main())
