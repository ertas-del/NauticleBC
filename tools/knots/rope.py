"""Draw ropes, knots and the things they are tied to as SVG, for the knots guide figures.

A rope is a list of control points (x, y, z). The centreline is a smooth curve through the points. z says which part
is on top where the rope crosses itself or another rope: at each crossing the strand with the higher z is drawn over
the other. A rope part with z < 0 that passes over a post, ring or rail is drawn behind it.

    r = Rope([(x, y, z), ...], colour="tan")
    fig = Panel(width, height); fig.add(Post(...)); fig.add(r); fig.arrow([...]); svg = fig.svg()
"""
from __future__ import annotations

import math
from dataclasses import dataclass, field

import numpy as np

COLOURS = {
    # fill, outline, highlight
    "tan": ("#d9a86c", "#6e4724", "#f3d6a8"),
    "blue": ("#6fa8dc", "#1f4e79", "#cfe3f5"),
    "red": ("#e06666", "#7a1f1f", "#f6c9c9"),
    "green": ("#7dbb7d", "#2f5f2f", "#d6ecd6"),
}


def catmull(points, step=1.5):
    """Centripetal Catmull-Rom through points (x, y, z); returns an (n, 3) array sampled about every `step` px."""
    p = np.array(points, dtype=float)
    if len(p) < 2:
        return p
    ext = np.vstack([p[0] + (p[0] - p[1]), p, p[-1] + (p[-1] - p[-2])])
    out = []
    for i in range(1, len(ext) - 2):
        p0, p1, p2, p3 = ext[i - 1], ext[i], ext[i + 1], ext[i + 2]

        def tj(ti, a, b):
            return ti + max(np.linalg.norm((b - a)[:2]), 1e-6) ** 0.5

        t0 = 0.0
        t1 = tj(t0, p0, p1)
        t2 = tj(t1, p1, p2)
        t3 = tj(t2, p2, p3)
        seg_len = np.linalg.norm((p2 - p1)[:2])
        n = max(2, int(seg_len / step))
        for t in np.linspace(t1, t2, n, endpoint=False):
            a1 = (t1 - t) / (t1 - t0) * p0 + (t - t0) / (t1 - t0) * p1
            a2 = (t2 - t) / (t2 - t1) * p1 + (t - t1) / (t2 - t1) * p2
            a3 = (t3 - t) / (t3 - t2) * p2 + (t - t2) / (t3 - t2) * p3
            b1 = (t2 - t) / (t2 - t0) * a1 + (t - t0) / (t2 - t0) * a2
            b2 = (t3 - t) / (t3 - t1) * a2 + (t - t1) / (t3 - t1) * a3
            out.append((t2 - t) / (t2 - t1) * b1 + (t - t1) / (t2 - t1) * b2)
    out.append(p[-1])
    return np.array(out)


def path_d(pts):
    pts = np.asarray(pts)
    if len(pts) == 0:
        return ""
    return "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in pts[:, :2])


@dataclass
class Rope:
    points: list
    colour: str = "tan"
    width: float = 16.0
    end_start: str = "cut"  # "cut" draws a whipped end; "none" leaves it open (runs off the panel)
    end_finish: str = "cut"
    label_start: str | None = None
    label_finish: str | None = None

    def __post_init__(self):
        self.s = catmull(self.points)
        d = np.diff(self.s[:, :2], axis=0)
        self.arc = np.concatenate([[0], np.cumsum(np.hypot(d[:, 0], d[:, 1]))])


@dataclass
class Shape:
    """Something a rope is tied to. `svg` draws it; `contains(x, y)` says whether a point is over it."""
    svg: str
    box: tuple  # x0, y0, x1, y1

    def contains(self, x, y):
        x0, y0, x1, y1 = self.box
        return x0 <= x <= x1 and y0 <= y <= y1


def post(cx, top, bottom, w=56):
    x0 = cx - w / 2
    g = (f'<rect x="{x0}" y="{top}" width="{w}" height="{bottom - top}" rx="6" fill="#a9b4c2" stroke="#4a5568" stroke-width="3"/>'
         f'<rect x="{x0 + w * 0.18}" y="{top + 4}" width="{w * 0.16}" height="{bottom - top - 8}" rx="3" fill="#d5dce5" opacity="0.8"/>'
         f'<ellipse cx="{cx}" cy="{top}" rx="{w / 2}" ry="{w * 0.18}" fill="#c3ccd7" stroke="#4a5568" stroke-width="3"/>')
    return Shape(g, (x0 - 2, top - w * 0.2, x0 + w + 2, bottom + 2))


def rail(x0, x1, cy, h=40):
    g = (f'<rect x="{x0}" y="{cy - h / 2}" width="{x1 - x0}" height="{h}" rx="{h / 2}" fill="#a9b4c2" stroke="#4a5568" stroke-width="3"/>'
         f'<rect x="{x0 + 10}" y="{cy - h / 2 + 6}" width="{x1 - x0 - 20}" height="{h * 0.18}" rx="3" fill="#d5dce5" opacity="0.8"/>')
    return Shape(g, (x0 - 2, cy - h / 2 - 2, x1 + 2, cy + h / 2 + 2))


def ring(cx, cy, r=46, t=12):
    g = (f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="none" stroke="#4a5568" stroke-width="{t + 6}"/>'
         f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="none" stroke="#a9b4c2" stroke-width="{t}"/>')

    class Ring(Shape):
        def contains(self, x, y):
            return abs(math.hypot(x - cx, y - cy) - r) <= t / 2 + 4
    return Ring(g, (cx - r - t, cy - r - t, cx + r + t, cy + r + t))


class Panel:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.shapes: list[Shape] = []
        self.ropes: list[Rope] = []
        self.extras: list[str] = []
        self.top_extras: list[str] = []

    def add(self, thing):
        (self.ropes if isinstance(thing, Rope) else self.shapes).append(thing)
        return thing

    def arrow(self, points, colour="#c0392b"):
        """A dashed arrow showing where the working end goes next."""
        s = catmull([(x, y, 0) for x, y in points])
        d = path_d(s)
        end = s[-1, :2]
        prev = s[max(0, len(s) - 8), :2]
        ang = math.atan2(end[1] - prev[1], end[0] - prev[0])
        a, L = 0.5, 18
        p1 = end - L * np.array([math.cos(ang - a), math.sin(ang - a)])
        p2 = end - L * np.array([math.cos(ang + a), math.sin(ang + a)])
        self.top_extras.append(
            f'<path d="{d}" fill="none" stroke="white" stroke-width="7" stroke-linecap="round" opacity="0.8"/>'
            f'<path d="{d}" fill="none" stroke="{colour}" stroke-width="4" stroke-dasharray="10 8" stroke-linecap="round"/>'
            f'<path d="M{p1[0]:.1f},{p1[1]:.1f} L{end[0]:.1f},{end[1]:.1f} L{p2[0]:.1f},{p2[1]:.1f}" fill="none" stroke="{colour}" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/>')

    def label(self, x, y, text, anchor="start", size=20, colour="#1b2b3a", weight="600"):
        self.top_extras.append(
            f'<text x="{x}" y="{y}" font-family="Roboto, Arial, sans-serif" font-size="{size}" font-weight="{weight}" '
            f'fill="{colour}" text-anchor="{anchor}" paint-order="stroke" stroke="white" stroke-width="5" stroke-linejoin="round">{text}</text>')

    # --- drawing -----------------------------------------------------------------------------------------------------
    def _pieces(self, rope, mask):
        """Contiguous index ranges where mask is true."""
        out, start = [], None
        for i, m in enumerate(mask):
            if m and start is None:
                start = i
            if not m and start is not None:
                out.append((start, i))
                start = None
        if start is not None:
            out.append((start, len(mask)))
        return out

    def _stroke(self, rope, i0, i1, caps="butt", halo=False):
        fill, outline, hi = COLOURS[rope.colour]
        pts = rope.s[max(0, i0):min(len(rope.s), i1 + 1)]
        if len(pts) < 2:
            return ""
        d = path_d(pts)
        w = rope.width
        # Over a crossing, a wider dark edge makes the lower strand look cut, so "over" is unmistakable.
        gap = f'<path d="{d}" fill="none" stroke="{outline}" stroke-width="{w + 13}" stroke-linecap="butt" opacity="0.9"/>' if halo else ""
        return gap + (f'<path d="{d}" fill="none" stroke="{outline}" stroke-width="{w + 5}" stroke-linecap="{caps}" stroke-linejoin="round"/>'
                f'<path d="{d}" fill="none" stroke="{fill}" stroke-width="{w}" stroke-linecap="{caps}" stroke-linejoin="round"/>'
                f'<path d="{d}" fill="none" stroke="{hi}" stroke-width="{w * 0.22}" stroke-linecap="{caps}" stroke-linejoin="round" opacity="0.9" transform="translate({-w * 0.12:.1f},{-w * 0.12:.1f})"/>')

    def _ends(self, rope):
        out = []
        fill, outline, hi = COLOURS[rope.colour]
        for which, idx, nxt in (("start", 0, 1), ("finish", -1, -2)):
            kind = rope.end_start if which == "start" else rope.end_finish
            if kind != "cut":
                continue
            p, q = rope.s[idx, :2], rope.s[nxt * 4 if nxt > 0 else -5, :2]
            ang = math.atan2(p[1] - q[1], p[0] - q[0])
            w = rope.width + 5
            # a whipped end: dark band across the rope, then a rounded tip
            nx, ny = -math.sin(ang), math.cos(ang)
            bx, by = p[0] - math.cos(ang) * 7, p[1] - math.sin(ang) * 7
            out.append(f'<circle cx="{p[0]:.1f}" cy="{p[1]:.1f}" r="{w / 2:.1f}" fill="{outline}"/>'
                       f'<circle cx="{p[0]:.1f}" cy="{p[1]:.1f}" r="{rope.width / 2:.1f}" fill="{fill}"/>'
                       f'<line x1="{bx + nx * w / 2:.1f}" y1="{by + ny * w / 2:.1f}" x2="{bx - nx * w / 2:.1f}" y2="{by - ny * w / 2:.1f}" stroke="{outline}" stroke-width="6"/>')
        return out

    def _crossings(self):
        """(rope_a, index_a, rope_b, index_b) where centrelines cross."""
        segs = []
        for ri, r in enumerate(self.ropes):
            s = r.s[:, :2]
            for i in range(len(s) - 1):
                segs.append((ri, i, s[i], s[i + 1]))
        A = np.array([x[2] for x in segs])
        B = np.array([x[3] for x in segs])
        out = []
        for k in range(len(segs)):
            ri, i, p, p2 = segs[k]
            r = p2 - p
            q = A[k + 1:]
            sv = B[k + 1:] - q
            den = r[0] * sv[:, 1] - r[1] * sv[:, 0]
            with np.errstate(divide="ignore", invalid="ignore"):
                t = ((q[:, 0] - p[0]) * sv[:, 1] - (q[:, 1] - p[1]) * sv[:, 0]) / den
                u = ((q[:, 0] - p[0]) * r[1] - (q[:, 1] - p[1]) * r[0]) / den
            hit = np.where((den != 0) & (t >= 0) & (t < 1) & (u >= 0) & (u < 1))[0]
            for h in hit:
                rj, j = segs[k + 1 + h][0], segs[k + 1 + h][1]
                if rj == ri and abs(j - i) < 6:
                    continue
                out.append((ri, i, rj, j))
        return out

    def svg_body(self):
        """Draw the ropes. Where two strands cross, the lower one is broken off either side of the upper one (the
        usual knot-diagram gap), so over and under read at a glance. Rope parts with z < 0 over an object go behind it."""
        parts = []
        behind = []
        for r in self.ropes:
            m = np.array([pt[2] < 0 and any(sh.contains(pt[0], pt[1]) for sh in self.shapes) for pt in r.s])
            behind.append(m)
        gaps = [np.zeros(len(r.s), dtype=bool) for r in self.ropes]
        for ra, ia, rb, ib in self._crossings():
            A, Bp = self.ropes[ra], self.ropes[rb]
            if behind[ra][ia] or behind[rb][ib]:
                continue  # hidden by the object anyway
            za, zb = A.s[ia, 2], Bp.s[ib, 2]
            (low, li, lr), top = ((Bp, ib, rb), A) if za >= zb else ((A, ia, ra), Bp)
            half = top.width / 2 + 7
            s0 = low.arc[li]
            gaps[lr] |= (low.arc > s0 - half) & (low.arc < s0 + half)
        for r, m, g in zip(self.ropes, behind, gaps):
            for a, b in self._pieces(r, m & ~g):
                parts.append(self._stroke(r, a - 1, b))
        parts += [sh.svg for sh in self.shapes]
        for r, m, g in zip(self.ropes, behind, gaps):
            for a, b in self._pieces(r, ~m & ~g):
                parts.append(self._stroke(r, a, b))
        for r in self.ropes:
            parts += self._ends(r)
        parts += self.top_extras
        return "".join(parts)
