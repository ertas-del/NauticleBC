"""The NauticleBC map tile format, shared by the builder and the checks. Pure Python, no GIS libraries.

File layout (all little endian):
  magic  b"NBCMAP01"
  u8     layer kind count (unused, 0)  -- reserved
  u8     min zoom, u8 max zoom
  u32    tile count
  index  tile count x (u8 z, u16 x, u16 y, u32 offset, u32 length), sorted by (z, x, y)
  blobs  tile bodies; offsets are from the start of the file

Tile body:
  u8 flags: bit 0 = the whole tile is land
  varint ring count, then each ring: varint point count, then zigzag varint dx, dy pairs (land, filled even-odd)
  varint line count, then each line: the same (the coastline, stroked)
Depth tiles (depth.bin, same container): varint band count, then for each band: u8 band index, u8 1 if the band
fills the tile, and its rings as above.
Coordinates are tile-local in units of EXTENT per tile side, starting from the tile's top-left corner, and may run
a little outside 0..EXTENT (the buffer) so neighbouring tiles overlap and no seam shows.
"""
from __future__ import annotations

import struct

MAGIC = b"NBCMAP01"
EXTENT = 4096
BUFFER = 64
FLAG_FULL_LAND = 1


def zigzag(n: int) -> int:
    return (n << 1) ^ (n >> 63)


def unzigzag(n: int) -> int:
    return (n >> 1) ^ -(n & 1)


def put_varint(out: bytearray, n: int) -> None:
    assert n >= 0
    while True:
        b = n & 0x7F
        n >>= 7
        if n:
            out.append(b | 0x80)
        else:
            out.append(b)
            return


def get_varint(buf: bytes, pos: int) -> tuple[int, int]:
    shift = 0
    result = 0
    while True:
        b = buf[pos]
        pos += 1
        result |= (b & 0x7F) << shift
        if not b & 0x80:
            return result, pos
        shift += 7


def clean(points: list[tuple[int, int]], closed: bool) -> list[tuple[int, int]]:
    """Drop repeated points; a ring needs 3 distinct points, a line 2."""
    out: list[tuple[int, int]] = []
    for p in points:
        if not out or out[-1] != p:
            out.append(p)
    if closed and len(out) > 1 and out[0] == out[-1]:
        out.pop()
    return out if len(out) >= (3 if closed else 2) else []


def _put_paths(out: bytearray, paths: list[list[tuple[int, int]]]) -> None:
    put_varint(out, len(paths))
    for path in paths:
        put_varint(out, len(path))
        px = py = 0
        for x, y in path:
            put_varint(out, zigzag(x - px))
            put_varint(out, zigzag(y - py))
            px, py = x, y


def encode_tile(full_land: bool, rings: list[list[tuple[int, int]]], lines: list[list[tuple[int, int]]]) -> bytes:
    out = bytearray([FLAG_FULL_LAND if full_land else 0])
    _put_paths(out, [] if full_land else rings)
    _put_paths(out, [] if full_land else lines)
    return bytes(out)


def encode_bands(bands: dict[int, tuple[bool, list[list[tuple[int, int]]]]]) -> bytes:
    """A depth tile: for each band present, its index, whether it fills the tile, and its rings (even-odd)."""
    out = bytearray()
    put_varint(out, len(bands))
    for i in sorted(bands):
        full, rings = bands[i]
        out.append(i)
        out.append(1 if full else 0)
        _put_paths(out, [] if full else rings)
    return bytes(out)


def decode_bands(body: bytes):
    n, pos = get_varint(body, 0)
    out = {}
    for _ in range(n):
        i, full = body[pos], body[pos + 1]
        rings, pos = _get_paths(body, pos + 2)
        out[i] = (bool(full), rings)
    return out


def _get_paths(buf: bytes, pos: int) -> tuple[list[list[tuple[int, int]]], int]:
    n, pos = get_varint(buf, pos)
    paths = []
    for _ in range(n):
        count, pos = get_varint(buf, pos)
        x = y = 0
        path = []
        for _ in range(count):
            dx, pos = get_varint(buf, pos)
            dy, pos = get_varint(buf, pos)
            x += unzigzag(dx)
            y += unzigzag(dy)
            path.append((x, y))
        paths.append(path)
    return paths, pos


def decode_tile(body: bytes):
    flags = body[0]
    rings, pos = _get_paths(body, 1)
    lines, pos = _get_paths(body, pos)
    return bool(flags & FLAG_FULL_LAND), rings, lines


def write_file(path: str, tiles: dict[tuple[int, int, int], bytes]) -> int:
    keys = sorted(tiles)
    zooms = [k[0] for k in keys] or [0]
    header = bytearray(MAGIC)
    header += struct.pack("<BBBI", 0, min(zooms), max(zooms), len(keys))
    index_size = 13 * len(keys)
    offset = len(header) + index_size
    index = bytearray()
    blobs = bytearray()
    for k in keys:
        body = tiles[k]
        index += struct.pack("<BHHII", k[0], k[1], k[2], offset + len(blobs), len(body))
        blobs += body
    data = bytes(header + index + blobs)
    with open(path, "wb") as f:
        f.write(data)
    return len(data)


def read_file(path: str) -> dict[tuple[int, int, int], bytes]:
    data = open(path, "rb").read()
    assert data[:8] == MAGIC, "not a NauticleBC map file"
    _, zmin, zmax, count = struct.unpack_from("<BBBI", data, 8)
    tiles = {}
    pos = 8 + 7
    for _ in range(count):
        z, x, y, off, length = struct.unpack_from("<BHHII", data, pos)
        pos += 13
        tiles[(z, x, y)] = data[off:off + length]
    return tiles


if __name__ == "__main__":
    # Round-trip self check.
    rings = [[(0, 0), (4096, 0), (4096, 4096), (0, 4096)], [(-64, 10), (100, -5), (50, 300)]]
    lines = [[(10, 10), (20, 30), (-40, 4100)]]
    body = encode_tile(False, rings, lines)
    full, r2, l2 = decode_tile(body)
    assert not full and r2 == rings and l2 == lines, (r2, l2)
    import os, tempfile
    p = os.path.join(tempfile.mkdtemp(), "t.bin")
    write_file(p, {(12, 600, 1300): body, (5, 3, 9): encode_tile(True, [], [])})
    back = read_file(p)
    assert decode_tile(back[(12, 600, 1300)])[1] == rings and decode_tile(back[(5, 3, 9)])[0]
    b = encode_bands({0: (True, []), 3: (False, rings)})
    assert decode_bands(b) == {0: (True, []), 3: (False, rings)}
    print("tilecodec ok", len(body), "bytes")
