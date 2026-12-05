"""Lay out a knot's numbered steps as one tall SVG figure for the app (content/figures/knot-<id>.svg)."""
from __future__ import annotations

from rope import Panel

W = 720
PAD = 20
HEAD = 64


def figure(title: str, steps: list[tuple[str, Panel]], note: str = "Study drawing. Practise with an instructor.") -> str:
    y = PAD
    body = []
    body.append(f'<text x="{PAD + 8}" y="{y + 34}" font-family="Roboto, Arial, sans-serif" font-size="30" font-weight="700" fill="#12263a">{title}</text>')
    y += HEAD
    for n, (caption, panel) in enumerate(steps, 1):
        h = panel.h + 64
        body.append(f'<g transform="translate({PAD},{y})">')
        body.append(f'<rect x="0" y="0" width="{W - 2 * PAD}" height="{h}" rx="18" fill="#ffffff" stroke="#d3dde6" stroke-width="2"/>')
        body.append(f'<circle cx="34" cy="34" r="20" fill="#12263a"/>'
                    f'<text x="34" y="42" font-family="Roboto, Arial, sans-serif" font-size="22" font-weight="700" fill="white" text-anchor="middle">{n}</text>')
        body.append(f'<text x="66" y="42" font-family="Roboto, Arial, sans-serif" font-size="22" font-weight="600" fill="#12263a">{caption}</text>')
        body.append(f'<g transform="translate({(W - 2 * PAD - panel.w) / 2},{56})">{panel.svg_body()}</g>')
        body.append('</g>')
        y += h + 16
    body.append(f'<text x="{W / 2}" y="{y + 18}" font-family="Roboto, Arial, sans-serif" font-size="17" fill="#5b6b7b" text-anchor="middle">{note}</text>')
    y += 36
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {int(y)}" width="{W}" height="{int(y)}">'
            f'<rect width="100%" height="100%" fill="#eef3f7"/>' + "".join(body) + '</svg>')
