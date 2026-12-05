#!/usr/bin/env python3
"""Draw the log towing figures: content/figures/logtow-*.svg (top views). Render PNGs as for the knot figures.

    python3 tools/logtow/build.py
"""
import math
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools" / "knots"))
from figure import figure  # noqa: E402
from rope import Panel, Shape  # noqa: E402

OUT = ROOT / "content" / "figures"
WATER, STICK, STICK_DK, LOG, LOG_DK, WIRE, CHAIN = "#d9ecf5", "#9a6a3c", "#5c3d22", "#c9a272", "#8a6440", "#3d4a57", "#2b2b2b"


def stick(x0, y0, x1, y1, w=12):
    return (f'<line x1="{x0}" y1="{y0}" x2="{x1}" y2="{y1}" stroke="{STICK_DK}" stroke-width="{w + 4}" stroke-linecap="round"/>'
            f'<line x1="{x0}" y1="{y0}" x2="{x1}" y2="{y1}" stroke="{STICK}" stroke-width="{w}" stroke-linecap="round"/>')


def chain(x, y):
    return (f'<ellipse cx="{x}" cy="{y}" rx="8" ry="5" fill="none" stroke="{CHAIN}" stroke-width="3"/>'
            f'<ellipse cx="{x + 6}" cy="{y + 6}" rx="5" ry="8" fill="none" stroke="{CHAIN}" stroke-width="3"/>')


def section(x, y, s, swifters=2, logs=True, small=False):
    g = f'<rect x="{x}" y="{y}" width="{s}" height="{s}" fill="{WATER}"/>'
    if logs:
        n = 9 if not small else 6
        for i in range(n):
            yy = y + (i + 0.5) * s / n
            g += (f'<line x1="{x + 8}" y1="{yy}" x2="{x + s - 8}" y2="{yy}" stroke="{LOG_DK}" stroke-width="{s / n * 0.8 + 2:.1f}" stroke-linecap="round"/>'
                  f'<line x1="{x + 8}" y1="{yy}" x2="{x + s - 8}" y2="{yy}" stroke="{LOG}" stroke-width="{s / n * 0.8:.1f}" stroke-linecap="round"/>')
    for k in range(swifters):
        xx = x + (k + 1) * s / (swifters + 1)
        g += f'<line x1="{xx}" y1="{y}" x2="{xx}" y2="{y + s}" stroke="{WIRE}" stroke-width="{2.5 if small else 3.5}"/>'
    w = 6 if small else 12
    g += stick(x, y, x + s, y, w) + stick(x, y + s, x + s, y + s, w) + stick(x, y, x, y + s, w) + stick(x + s, y, x + s, y + s, w)
    if not small:
        g += chain(x, y) + chain(x + s, y) + chain(x, y + s) + chain(x + s, y + s)
    return g


def tug(cx, cy, ang, L=64, B=24):
    """A tug seen from above, bow pointing at angle ang (degrees, 0 = right)."""
    a = math.radians(ang)
    ca, sa = math.cos(a), math.sin(a)

    def P(u, v):
        return f"{cx + u * ca - v * sa:.1f},{cy + u * sa + v * ca:.1f}"
    hull = [P(L / 2, 0), P(L / 4, B / 2), P(-L / 2, B / 2), P(-L / 2, -B / 2), P(L / 4, -B / 2)]
    house = [P(L / 6, B / 4), P(-L / 8, B / 4), P(-L / 8, -B / 4), P(L / 6, -B / 4)]
    return (f'<polygon points="{" ".join(hull)}" fill="#e8edf2" stroke="#2b3a4a" stroke-width="3"/>'
            f'<polygon points="{" ".join(house)}" fill="#b8c4d0" stroke="#2b3a4a" stroke-width="2"/>')


def boom_parts():
    p = Panel(560, 330)
    x, y, s = 150, 30, 260
    p.add(Shape(section(x, y, s), (0, 0, 0, 0)))
    p.label(x - 130, y + 74, "boomstick", size=17)
    p.arrow([(x - 44, y + 68), (x - 6, y + 68)])
    p.label(x + s + 26, y - 2, "boom chain", size=17)
    p.arrow([(x + s + 40, y + 8), (x + s + 12, y + 4)])
    p.label(x + s + 26, y + s / 2 + 6, "swifter", size=17)
    p.arrow([(x + s + 22, y + s / 2), (x + 2 * s / 3 + 6, y + s / 2)])
    p.label(x - 128, y + s / 2 + 46, "logs or", size=17)
    p.label(x - 128, y + s / 2 + 68, "bundles", size=17)
    p.label(x + 40, y + s + 40, "One section, seen from above", size=16, weight="400")
    return p


def boom_tow():
    p = Panel(640, 210)
    s = 46
    bx, by = 270, 70
    g = ""
    for r in range(2):
        for c in range(7):
            g += section(bx + c * s, by + r * s, s, swifters=1, logs=True, small=True)
    tx, ty = 64, by + s
    g = tug(tx, ty, 180) + f'<line x1="{tx + 32}" y1="{ty}" x2="{bx}" y2="{ty}" stroke="{WIRE}" stroke-width="3"/>' + g
    p.add(Shape(g, (0, 0, 0, 0)))
    p.arrow([(70, 30), (20, 30)]); p.label(80, 36, "direction of tow", size=16, weight="400")
    p.label(130, ty - 14, "towline", size=17)
    p.label(bx + 40, by + 2 * s + 34, "boom: sections chained together", size=17)
    return p


def girding():
    p = Panel(640, 300)
    g = ""
    s = 46
    bx, by = 380, 70
    for r in range(2):
        for c in range(5):
            g += section(bx + c * s, by + r * s, s, swifters=1, small=True)
    tx, ty = 250, 110
    g = f'<line x1="{tx}" y1="{ty + 2}" x2="{bx}" y2="{by + s}" stroke="{WIRE}" stroke-width="3.5"/>' + tug(tx, ty, -90) + g
    p.add(Shape(g, (0, 0, 0, 0)))
    p.arrow([(170, 66), (200, 70), (226, 100)])
    p.label(20, 50, "The tug turns across", size=16, weight="400")
    p.label(20, 72, "the line of the tow", size=16, weight="400")
    p.arrow([(332, 150), (290, 150)])
    p.label(150, 200, "The towline pulls from the side:", size=17)
    p.label(150, 224, "the tug heels over towards it", size=17)
    p.label(380, 270, "The boom keeps going", size=16, weight="400")
    return p


def figs():
    return {
        "logtow-boom": ("Log boom and tow", [
            ("Boomsticks, chains and swifters", boom_parts()),
            ("A boom tow, seen from above", boom_tow()),
            ("Girding: the line pulls the tug broadside", girding()),
        ]),
    }


if __name__ == "__main__":
    for fid, (title, steps) in figs().items():
        (OUT / f"{fid}.svg").write_text(figure(title, steps, note="Study drawing, not to scale."), encoding="utf-8")
        print("wrote", fid)
