#!/usr/bin/env python3
"""Draw the net mending figures: content/figures/net-*.svg. Then render the PNGs as for the knot figures.

Netting is drawn as diamond mesh: knots sit on a lattice at (i, j) with i + j even, and each bar joins a knot to
the knot one step across and one step up or down. A hole is the set of bars with their midpoint inside a box.
Cut that way, the hole is left with exactly two three-legged knots (three-leggers), points (pickups) along the
top and bottom, and siders down each side; the mend runs row by row from one three-legger to the other.

    python3 tools/netting/build.py
"""
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools" / "knots"))
from figure import figure  # noqa: E402
from rope import Panel, Shape  # noqa: E402

OUT = ROOT / "content" / "figures"
S = 34                      # lattice step, px
NI, NJ = 14, 9              # lattice size
OX, OY = 18, 16             # offset inside the panel
NET, NEW, KNOT = "#8a6440", "#2f6fb0", "#4a3420"
A, C, B, D = 2, 2, 11, 7    # the hole: bars with midpoint inside (A..B) x (C..D)


def xy(i, j):
    return OX + i * S, OY + j * S


def knots():
    return [(i, j) for i in range(NI + 1) for j in range(NJ + 1) if (i + j) % 2 == 0]


def bars():
    out = []
    for i, j in knots():
        for dj in (-1, 1):
            if 0 <= j + dj <= NJ and i + 1 <= NI:
                out.append(((i, j), (i + 1, j + dj)))
    return out


def mid(bar):
    (i0, j0), (i1, j1) = bar
    return (i0 + i1) / 2, (j0 + j1) / 2


def in_hole(bar):
    mx, my = mid(bar)
    return A < mx < B and C < my < D


def torn(bar):
    mx, my = mid(bar)
    return ((mx - 6.6) / 3.4) ** 2 + ((my - 4.6) / 2.0) ** 2 < 1 and in_hole(bar)


def line(p, q, colour, w=3.0):
    (x0, y0), (x1, y1) = xy(*p), xy(*q)
    return f'<line x1="{x0}" y1="{y0}" x2="{x1}" y2="{y1}" stroke="{colour}" stroke-width="{w}" stroke-linecap="round"/>'


def net_panel(missing):
    p = Panel(NI * S + 2 * OX, NJ * S + 2 * OY + 30)
    present = [b for b in bars() if not missing(b)]
    used = {k for b in present for k in b}
    g = "".join(line(*b, NET) for b in present)
    g += "".join(f'<circle cx="{xy(*k)[0]}" cy="{xy(*k)[1]}" r="3.6" fill="{KNOT}"/>' for k in sorted(used))
    p.add(Shape(g, (0, 0, 0, 0)))
    return p


def band(r):
    """The zigzag of new bars across row r of the hole, left to right on even rows, right to left on odd."""
    xs = range(A, B + 1) if r % 2 == 0 else range(B, A - 1, -1)
    return [(x, C + r if (x + C + r) % 2 == 0 else C + r + 1) for x in xs]


def mend(p, rows, upto=None):
    pts = []
    for r in range(rows):
        bpts = band(r)
        pts += bpts if not pts else bpts[1:]
    if upto is not None:
        pts = pts[:upto]
    p.top_extras += [line(a, b, NEW, 3.6) for a, b in zip(pts, pts[1:])]
    return pts


def mark(p, k, text, dx=10, dy=-10, colour="#c0392b"):
    x, y = xy(*k)
    p.top_extras.append(f'<circle cx="{x}" cy="{y}" r="11" fill="none" stroke="{colour}" stroke-width="3.5"/>')
    p.label(x + dx, y + dy, text, size=17, colour=colour)


def mending():
    s1 = net_panel(torn)
    s1.label(OX + 4, NJ * S + OY + 26, "A tear: broken bars and loose ends", size=16, weight="400")
    s2 = net_panel(in_hole)
    for i in range(A + 1, B):
        for j in (C, D):
            if (i + j) % 2 == 0:
                x, y = xy(i, j)
                s2.top_extras.append(f'<circle cx="{x}" cy="{y}" r="6" fill="#e69138"/>')
    for i in (A, B):
        for j in range(C + 1, D):
            if (i + j) % 2 == 0:
                x, y = xy(i, j)
                s2.top_extras.append(f'<rect x="{x - 6}" y="{y - 6}" width="12" height="12" fill="#6aa84f"/>')
    mark(s2, (A, C), "start", dx=-62, dy=-14)
    mark(s2, (B, D), "finish", dx=14, dy=26)
    s2.top_extras.append(f'<circle cx="{OX + 10}" cy="{NJ * S + OY + 20}" r="6" fill="#e69138"/>')
    s2.label(OX + 22, NJ * S + OY + 26, "points", size=16, weight="400")
    s2.top_extras.append(f'<rect x="{OX + 104}" y="{NJ * S + OY + 14}" width="12" height="12" fill="#6aa84f"/>')
    s2.label(OX + 124, NJ * S + OY + 26, "siders", size=16, weight="400")
    s2.label(OX + 196, NJ * S + OY + 26, "circled: the two three-leggers", size=16, weight="400")
    s3 = net_panel(in_hole)
    pts = mend(s3, 3, upto=2 * (B - A) + 5)
    mark(s3, (A, C), "start", dx=-62, dy=-14)
    x, y = xy(*pts[-1])
    s3.arrow([(x + 4, y + 6), (x - 30, y + 20)])
    s3.label(OX + 4, NJ * S + OY + 26, "New twine (blue), row by row, picking up each point", size=16, weight="400")
    s4 = net_panel(in_hole)
    mend(s4, D - C)
    mark(s4, (A, C), "start", dx=-62, dy=-14)
    mark(s4, (B, D), "finish", dx=14, dy=26)
    s4.label(OX + 4, NJ * S + OY + 26, "Every bar replaced; finished on the second three-legger", size=16, weight="400")
    return "Mending a hole", [
        ("Find the damage", s1),
        ("Cut it out clean: two three-leggers left", s2),
        ("Start on one three-legger, work across", s3),
        ("Row by row to the other three-legger", s4),
    ]


def terms():
    global NI, NJ
    NI, NJ = 10, 6
    p = net_panel(lambda b: False)
    c = (5, 3)                       # centre of one mesh (i + j odd)
    top, right, bot, left = (5, 2), (6, 3), (5, 4), (4, 3)
    c = (5, 2)
    top, right, bot, left = (5, 1), (6, 2), (5, 3), (4, 2)
    x = [xy(*k) for k in (top, right, bot, left)]
    pts = " ".join(f"{a},{b}" for a, b in x)
    p.shapes.insert(0, Shape(f'<polygon points="{pts}" fill="#f6d7a7"/>', (0, 0, 0, 0)))
    p.label(xy(*c)[0] - 18, xy(*c)[1] + 6, "mesh", size=15)
    p.top_extras.append(line((2, 2), (3, 3), "#c0392b", 6))
    p.label(xy(2, 2)[0] - 62, xy(2, 2)[1] + 30, "bar", size=17, colour="#c0392b")
    kx, ky = xy(8, 4)
    p.top_extras.append(f'<circle cx="{kx}" cy="{ky}" r="10" fill="none" stroke="#c0392b" stroke-width="3.5"/>')
    p.label(kx + 14, ky + 6, "knot", size=17, colour="#c0392b")
    p.label(OX + 4, NJ * S + OY + 26, "Stretched mesh: pull one mesh closed, measure knot to knot", size=16, weight="400")
    NI, NJ = 14, 9
    return "Netting terms", [("Knots, bars and meshes", p)]


FIGURES = {"net-mending": mending, "net-terms": terms}

if __name__ == "__main__":
    for fid, fn in FIGURES.items():
        title, steps = fn()
        (OUT / f"{fid}.svg").write_text(figure(title, steps, note="Study drawing. Learn mending from a net boss."), encoding="utf-8")
        print("wrote", fid)
