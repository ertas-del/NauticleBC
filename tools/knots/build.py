#!/usr/bin/env python3
"""Write the knots guide figures: content/figures/knot-<id>.svg. Then run tools/render_figures.py for the PNGs.

    python3 tools/knots/build.py [knot-id ...]
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from figure import figure  # noqa: E402
from knots import KNOTS  # noqa: E402

OUT = Path(__file__).resolve().parents[2] / "content" / "figures"

for kid, fn in KNOTS.items():
    if len(sys.argv) > 1 and kid not in sys.argv[1:]:
        continue
    title, steps = fn()
    path = OUT / f"knot-{kid}.svg"
    path.write_text(figure(title, steps), encoding="utf-8")
    print("wrote", path.name)
