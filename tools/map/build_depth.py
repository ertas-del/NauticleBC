#!/usr/bin/env python3
"""Build the learning map's depth shading from CHS NONNA-100 bathymetry (non-navigational).

  python3 build_depth.py OUT.bin [--cache DIR]

The NONNA-100 coverage is served in Web Mercator on a grid of 2^18 pixels across the world, which is exactly the
pixel grid of map zoom 10 with 256 pixel tiles. The box around the BC coast is fetched in chunks, mosaicked, and for
each zoom from 10 down to 5 the grid is reduced (taking the shallowest depth in each block, so shoals never vanish),
lightly smoothed, cut into depth bands with contourpy, simplified to half a pixel and tiled like the coast.

The CHS NONNA Licence allows derivative products with its notice shown prominently; the app shows it on the map.
Contains intellectual property of the Canadian Hydrographic Service. Not for navigation.
"""
from __future__ import annotations

import argparse
import io
import math
import os
import time
import urllib.parse
import urllib.request

import contourpy
import numpy as np
import shapely
from shapely.geometry import box

from build_coast_tiles import EAST, NORTH, SOUTH, WEST, log, mx, my, polygons_only, quantize, rings_of, tile_range
from tilecodec import BUFFER, EXTENT, encode_bands, write_file

WCS = "https://nonna-geoserver.data.chs-shc.ca/geoserver/wcs"
COVERAGE = "nonna__NONNA 100 Coverage"
HALF = 20037508.342789244  # Web Mercator half world, metres
GRID = 2 ** 18  # coverage pixels across the world: zoom 10 at 256 px tiles
CHUNK = 2048
# Depth band edges in metres. Band i covers EDGES[i]..EDGES[i+1].
EDGES = [0, 5, 10, 20, 50, 100, 200, 500, 12000]
MIN_ZOOM, MAX_ZOOM = 5, 10


def fetch(px0, py0, w, h, cache):
    """Coverage pixels [px0, px0+w) x [py0, py0+h) as a float32 array of depths in metres (NaN = no data)."""
    path = os.path.join(cache, f"nonna-{px0}-{py0}-{w}-{h}.npy")
    if os.path.exists(path):
        return np.load(path)
    import rasterio

    x0 = px0 / GRID * 2 * HALF - HALF
    x1 = (px0 + w) / GRID * 2 * HALF - HALF
    y1 = HALF - py0 / GRID * 2 * HALF
    y0 = HALF - (py0 + h) / GRID * 2 * HALF
    url = (f"{WCS}?service=WCS&version=2.0.1&request=GetCoverage&coverageId={urllib.parse.quote(COVERAGE)}"
           f"&format=image/tiff&subset=X({x0:.3f},{x1:.3f})&subset=Y({y0:.3f},{y1:.3f})")
    for attempt in range(5):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "NauticleBC learning map builder"})
            with urllib.request.urlopen(req, timeout=600) as r:
                data = r.read()
            break
        except Exception as e:  # noqa: BLE001
            log("retry", attempt, e)
            time.sleep(20 * (attempt + 1))
    else:
        raise RuntimeError("NONNA request kept failing: " + url)
    if data[:2] not in (b"II", b"MM"):
        log("no tiff for chunk", px0, py0, data[:200])
        a = np.full((h, w), np.nan, np.float32)
    else:
        with rasterio.open(io.BytesIO(data)) as src:
            raw = src.read(1).astype(np.float32)
            nod = src.nodata
        raw[(raw > 1e30) | (raw < -1e30)] = np.nan
        if nod is not None:
            raw[raw == nod] = np.nan
        a = np.full((h, w), np.nan, np.float32)
        a[: min(h, raw.shape[0]), : min(w, raw.shape[1])] = raw[:h, :w]
    np.save(path, a)
    return a


def mosaic(cache):
    px0 = int(math.floor(float(mx(WEST)) * GRID))
    px1 = int(math.ceil(float(mx(EAST)) * GRID))
    py0 = int(math.floor(float(my(NORTH)) * GRID))
    py1 = int(math.ceil(float(my(SOUTH)) * GRID))
    W, H = px1 - px0, py1 - py0
    log(f"grid {W} x {H} pixels from ({px0}, {py0})")
    grid = np.full((H, W), np.nan, np.float32)
    for y in range(0, H, CHUNK):
        for x in range(0, W, CHUNK):
            w, h = min(CHUNK, W - x), min(CHUNK, H - y)
            grid[y:y + h, x:x + w] = fetch(px0 + x, py0 + y, w, h, cache)
        log(f"rows {y}..{y + h} fetched")
    finite = grid[np.isfinite(grid)]
    log(f"{finite.size} cells with data; min {finite.min():.1f}, median {np.median(finite):.1f}, max {finite.max():.1f}")
    # NONNA gives elevations (negative below datum) or depths; make depth positive down.
    if np.median(finite) < 0:
        grid = -grid
    return grid, px0, py0


def reduce(grid, f):
    """Shallowest depth in each f x f block (NaN where the whole block has no data)."""
    if f == 1:
        return grid
    H, W = grid.shape
    h, w = H // f, W // f
    g = grid[: h * f, : w * f].reshape(h, f, w, f)
    with np.errstate(all="ignore"):
        return np.nanmin(np.nanmin(g, axis=3), axis=1)


def smooth(a):
    """A light 3x3 smoothing that keeps NaN as NaN, to take the pixel steps off the band edges."""
    m = np.isfinite(a)
    v = np.where(m, a, 0.0)
    k = np.zeros_like(v)
    c = np.zeros_like(v)
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1):
            k += np.roll(np.roll(v, dy, 0), dx, 1)
            c += np.roll(np.roll(m.astype(np.float32), dy, 0), dx, 1)
    out = np.where(c > 0, k / np.maximum(c, 1), np.nan)
    out[~m] = np.nan
    return out


def bands_at(grid, px0, py0, z):
    f = 2 ** (MAX_ZOOM - z)
    g = smooth(reduce(grid, f))
    # Cell centres in world units.
    xs = (px0 + (np.arange(g.shape[1]) + 0.5) * f) / GRID
    ys = (py0 + (np.arange(g.shape[0]) + 0.5) * f) / GRID
    gen = contourpy.contour_generator(xs, ys, g, fill_type=contourpy.FillType.OuterOffset)
    tol = 0.5 / (256 * 2 ** z)
    out = []
    for i in range(len(EDGES) - 1):
        polys = []
        pts_list, offs_list = gen.filled(EDGES[i], EDGES[i + 1])
        for pts, offs in zip(pts_list, offs_list):
            rings = [pts[offs[j]:offs[j + 1]] for j in range(len(offs) - 1)]
            if len(rings[0]) < 4:
                continue
            polys.append(shapely.Polygon(rings[0], [r for r in rings[1:] if len(r) >= 4]))
        geom = shapely.make_valid(shapely.MultiPolygon(polys)) if polys else shapely.Polygon()
        geom = shapely.simplify(geom, tol, preserve_topology=True)
        parts = polygons_only(geom)
        parts = parts[shapely.area(parts) >= (1.5 / (256 * 2 ** z)) ** 2] if len(parts) else parts
        out.append(shapely.multipolygons(parts) if len(parts) else shapely.Polygon())
        log(f"  z{z} band {EDGES[i]}-{EDGES[i + 1]} m: {len(parts)} polygons, {int(shapely.get_num_coordinates(out[-1]))} points")
    return out


def cut_bands(bands, z, tiles):
    x0, x1, y0, y1 = tile_range(z)
    n = 2 ** z
    pad = BUFFER / EXTENT / n
    trees = [(i, b) for i, b in enumerate(bands) if not b.is_empty]
    count = 0
    for tx in range(x0, x1 + 1):
        # Clip each band to the column first, so the per-tile clips are small.
        cols = [(i, shapely.clip_by_rect(b, tx / n - pad, 0, (tx + 1) / n + pad, 1)) for i, b in trees]
        cols = [(i, g) for i, g in cols if not g.is_empty]
        if not cols:
            continue
        for ty in range(y0, y1 + 1):
            tb = (tx / n - pad, ty / n - pad, (tx + 1) / n + pad, (ty + 1) / n + pad)
            inner = box(tx / n, ty / n, (tx + 1) / n, (ty + 1) / n)
            body = {}
            for i, g in cols:
                c = shapely.clip_by_rect(g, *tb)
                if c.is_empty:
                    continue
                if c.area >= inner.area * 0.999:
                    body[i] = (True, [])
                else:
                    rings = [r for r in (quantize(rc, z, tx, ty, True) for rc in rings_of(c)) if r]
                    if rings:
                        body[i] = (False, rings)
            if body:
                tiles[(z, tx, ty)] = encode_bands(body)
                count += 1
    log(f"z{z}: {count} depth tiles")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("out")
    ap.add_argument("--cache", default="nonna-cache")
    a = ap.parse_args()
    os.makedirs(a.cache, exist_ok=True)
    grid, px0, py0 = mosaic(a.cache)
    tiles = {}
    for z in range(MAX_ZOOM, MIN_ZOOM - 1, -1):
        cut_bands(bands_at(grid, px0, py0, z), z, tiles)
    size = write_file(a.out, tiles)
    log(f"wrote {a.out}: {len(tiles)} tiles, {size / 1e6:.1f} MB")


if __name__ == "__main__":
    main()
