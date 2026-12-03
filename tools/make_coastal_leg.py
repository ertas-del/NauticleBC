#!/usr/bin/env python3
"""Generate the Coastal Leg synthetic chart, its exercises and its drawing from one set of numbers.

Writes content/charts/coastal-leg.{chart.json,exercises.json,svg}. Run tools/render_figures.py afterwards for the PNG.
The place is fictional and sits in open ocean where no real land exists. Every answer is computed from the stored chart
data, so the chart, the questions and the answer key cannot disagree. Re-run after changing anything here.

The third training chart: a coastal passage past a headland and an offshore reef. It practises the coastal-navigation
techniques the first two charts leave out: a running fix, distance off by doubling the angle on the bow, a clearing
bearing, deviation found from a transit, and an estimated position allowing for current. Variation here is West.

Needs numpy, contourpy, matplotlib (see tools/chartlib.py).
"""
from __future__ import annotations

import json
import math
import textwrap
from pathlib import Path

import contourpy
import numpy as np

from chartlib import Frame, fmt_pos, land_mask_and_distance

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "content" / "charts"
CHART_ID = "coastal-leg"
VARIATION = {"degrees": 16, "minutes": 40, "direction": "W", "year": 2016, "annual_change_minutes": -4.0}
EXERCISE_YEAR = 2026
VAR_W = 16 + 40 / 60 - (4 / 60) * (EXERCISE_YEAR - 2016)  # 16°00′W
VAR_TXT = "16°00′W"
TICKETS = ["master-limited-60gt", "fishing-master-4", "master-150gt-domestic"]

F = Frame(lat0=37.0, lon0=-146.5, width_nm=9.0, height_nm=7.0)

# ---- the place (nm from the south-west corner) ----
MAINLAND = [(6.6, 0), (6.2, 1.0), (5.8, 2.2), (5.35, 3.2), (5.1, 3.6), (5.4, 4.0), (6.0, 4.6), (6.3, 5.5), (6.0, 6.3),
            (6.4, 7.0), (9.0, 7.0), (9.0, 0)]
SEAL_ISLET = [(2.15, 3.3), (2.35, 3.2), (2.5, 3.35), (2.42, 3.55), (2.2, 3.52)]
RINGS = {"Cape Shore": ("mainland", MAINLAND), "Seal Islet": ("island", SEAL_ISLET)}
SEAL_REEF = (2.65, 2.95)
OUTER_SHOAL = (2.9, 2.6)
ROSES = [(1.2, 1.1), (1.3, 5.9)]

AIDS = [
    ("cape-merlin-light", "Cape Merlin Light", "light", (5.15, 3.6), "Fl W 6s", "white", 30, 14, None),
    ("low-point-light", "Low Point Light", "light", (6.25, 0.9), "Fl(2) W 6s", "white", 15, 9, None),
    ("port-merlin-light", "Port Merlin Light", "light", (6.05, 6.4), "Oc W 5s", "white", 11, 7, "Light at the entrance to Port Merlin."),
    ("north-bluff-beacon", "North Bluff Beacon", "beacon", (6.05, 5.5), None, "black", None, None, "Conspicuous unlit beacon on the bluff."),
]


def depth_field(xs, ys):
    inside, dist, gx, gy = land_mask_and_distance([r for _, r in RINGS.values()], xs, ys)
    d = 3.0 + 40.0 * (1 - np.exp(-dist / 1.1))
    d -= 30.0 * np.exp(-((gx - SEAL_REEF[0]) ** 2 + (gy - SEAL_REEF[1]) ** 2) / 0.05)
    d -= 24.0 * np.exp(-((gx - OUTER_SHOAL[0]) ** 2 + (gy - OUTER_SHOAL[1]) ** 2) / 0.04)
    d = np.clip(d, 0.4, 60)
    return np.where(inside, 0.0, d), inside, gx, gy


def keep_clear(px, py):
    if any(math.hypot(px - rx, py - ry) < 0.85 for rx, ry in ROSES):
        return True
    if any(math.hypot(px - hx, py - hy) < 0.45 for hx, hy in (SEAL_REEF, OUTER_SHOAL, (2.33, 3.38), (2.75, 3.7))):
        return True
    for a in AIDS:
        ax, ay = a[3]
        if ax - 1.6 <= px <= ax + 0.15 and ay - 0.3 <= py <= ay + 0.25:  # labels sit west of the shore marks
            return True
    return False


def build_chart():
    xs = np.arange(0, F.w + 0.0001, 0.05)
    ys = np.arange(0, F.h + 0.0001, 0.05)
    depth, inside, gx, gy = depth_field(xs, ys)
    rng = np.random.default_rng(23)
    soundings = []
    for y in np.arange(0.3, F.h - 0.2, 0.45):
        for x in np.arange(0.3, F.w - 0.2, 0.45):
            px, py = float(x + rng.uniform(-0.1, 0.1)), float(y + rng.uniform(-0.1, 0.1))
            i, j = int(round(py / 0.05)), int(round(px / 0.05))
            if inside[i, j] or depth[i, j] < 0.6 or keep_clear(px, py):
                continue
            d = float(depth[i, j])
            soundings.append({"position": F.pos(px, py), "depth_m": round(d, 1) if d < 21 else float(int(round(d)))})
    hazards = [
        {"id": "seal-reef", "kind": "drying-rock", "name": "Seal Reef", "position": F.pos(*SEAL_REEF), "drying_height_m": 0.6},
        {"id": "outer-shoal", "kind": "shoal", "name": "Outer Shoal", "position": F.pos(*OUTER_SHOAL), "depth_m": 2.1},
    ]
    aids = []
    for aid, name, kind, xy, ch, colour, h, rng_nm, note in AIDS:
        a = {"id": aid, "name": name, "kind": kind, "position": F.pos(*xy), "colour": colour}
        if ch:
            a["characteristic"] = ch
        if h:
            a["height_m"] = h
        if rng_nm:
            a["range_nm"] = rng_nm
        if note:
            a["notes"] = note
        aids.append(a)
    chart = {
        "id": CHART_ID,
        "title": "Coastal Leg",
        "fictional": True,
        "area_note": "Coastal Leg is an invented stretch of coast with a headland and an offshore reef, in open ocean where no land exists. It is made only for coastal chartwork practice, and must never be used for navigation.",
        "module": "chartwork",
        "datum": {"description": "Soundings are in metres below chart datum, the lowest normal tide level in this fictional area. Drying heights are above chart datum.", "depth_unit": "metres"},
        "extent": F.extent(),
        "scale_ratio": 30000,
        "variation": VARIATION,
        "compass_roses": [{"id": "rose-south", "position": F.pos(*ROSES[0])}, {"id": "rose-north", "position": F.pos(*ROSES[1])}],
        "land": [{"name": n, "kind": k, "ring": [F.pos(*p) for p in r]} for n, (k, r) in RINGS.items()],
        "soundings": soundings,
        "hazards": hazards,
        "aids": aids,
        "legend": [
            {"symbol": "light", "meaning": "Light. Fl = flashing, Fl(2) = group of two flashes, Oc = occulting (longer light than dark); then the period in seconds, height in metres and range in nautical miles."},
            {"symbol": "beacon", "meaning": "Beacon, a fixed unlit mark."},
            {"symbol": "cross with underlined number", "meaning": "Rock that dries. The underlined number is its height above chart datum, in metres."},
            {"symbol": "dotted ring", "meaning": "Shoal. The number is the least depth over it, in metres."},
            {"symbol": "small numbers", "meaning": "Soundings in metres below chart datum."},
            {"symbol": "compass rose", "meaning": "Outer ring is true north. Inner ring is magnetic, with the variation and its yearly change printed in the centre."},
        ],
        "review_status": "draft",
    }
    return chart, (xs, ys, depth, inside)


# ---------- exercises ----------
def pos_of(chart, mark_id):
    for g in ("aids", "hazards"):
        for m in chart[g]:
            if m["id"] == mark_id:
                return m["position"]
    raise KeyError(mark_id)


def hhmm(minutes: float) -> str:
    minutes = int(round(minutes))
    return f"{minutes // 60:02d}:{minutes % 60:02d}"


def rot360(v: float) -> float:
    return v % 360


def clear_of_land(points, margin=0.25):
    """Every point in water and at least margin nm from land."""
    xs = np.array([p[0] for p in points])
    ys = np.array([p[1] for p in points])
    inside, dist, _, _ = land_mask_and_distance([r for _, r in RINGS.values()], xs, ys)
    return all(not inside[i, i] and dist[i, i] >= margin for i in range(len(points)))


def segment_clear(a, b, margin=0.25, steps=40):
    pts = [(a[0] + (b[0] - a[0]) * t / steps, a[1] + (b[1] - a[1]) * t / steps) for t in range(steps + 1)]
    return clear_of_land(pts, margin) and all(
        math.hypot(x - hx, y - hy) >= 0.5 for x, y in pts for hx, hy in (SEAL_REEF, OUTER_SHOAL))


def build_exercises(chart):
    ex = []
    cape = pos_of(chart, "cape-merlin-light")
    low = pos_of(chart, "low-point-light")
    bluff = pos_of(chart, "north-bluff-beacon")
    cape_xy = F.xy(cape)

    # 1 read a position
    ex.append({
        "id": f"{CHART_ID}.read-low-point-light", "tickets": TICKETS, "kind": "read-position", "difficulty": "easy",
        "prompt": "Read the latitude and longitude of Low Point Light from the chart scales.",
        "givens": {},
        "answers": [{"label": "Position of Low Point Light", "kind": "position", "value": low, "tolerance": 0.1, "unit": "nautical miles"}],
        "method": ["Run a faint line from the light to the side scale for the latitude, and to the top or bottom scale for the longitude.",
                   f"The light is at {fmt_pos(low)}."],
        "review_status": "needs_expert_review"})

    # 2 course, distance and ETA for the coastal leg
    a2, b2 = (4.0, 0.5), (4.3, 6.5)
    assert segment_clear(a2, b2, 0.6), "coastal leg too close to land or the reef"
    a2p, b2p = F.pos(*a2), F.pos(*b2)
    c2, d2 = F.bearing_true(a2p, b2p), F.distance_nm(a2p, b2p)
    eta2 = 7 * 60 + 40 + d2 / 7.5 * 60
    ex.append({
        "id": f"{CHART_ID}.passage-leg", "tickets": TICKETS, "kind": "course-distance", "difficulty": "easy",
        "prompt": f"At 07:40 a vessel at {fmt_pos(a2p)} sets off for a waypoint off Port Merlin at {fmt_pos(b2p)}, at 7.5 knots. Find the true course, the distance and her time of arrival.",
        "givens": {"start_position": a2p, "start_time": "07:40", "speed_kn": 7.5},
        "answers": [{"label": "True course", "kind": "bearing", "value": round(c2), "tolerance": 2, "unit": "degrees true"},
                    {"label": "Distance", "kind": "distance", "value": round(d2, 1), "tolerance": 0.1, "unit": "nautical miles"},
                    {"label": "Arrival time, as minutes after midnight on the 24-hour clock", "kind": "time", "value": round(eta2), "tolerance": 3, "unit": "minutes after midnight"}],
        "method": ["Draw the track between the two positions and check it clears Seal Reef, Outer Shoal and Cape Merlin.",
                   "Read the course on the true ring and step off the distance with the dividers.",
                   f"Time = distance ÷ speed = {d2:.1f} ÷ 7.5 = {d2 / 7.5 * 60:.0f} minutes.",
                   f"Course about {round(c2):03d}° true, {d2:.1f} nautical miles, arriving about {hhmm(eta2)}."],
        "assumptions": ["No current and no leeway."],
        "review_status": "needs_expert_review"})

    # 3 distance off by doubling the angle on the bow
    d_abeam = 1.3
    x3 = cape_xy[0] - d_abeam
    y_30 = cape_xy[1] - d_abeam / math.tan(math.radians(30))
    y_60 = cape_xy[1] - d_abeam / math.tan(math.radians(60))
    run = y_60 - y_30
    mins = run / 6 * 60
    p_30, p_60 = F.pos(x3, y_30), F.pos(x3, y_60)
    assert abs(F.bearing_true(p_30, cape) - 30) < 0.2 and abs(F.bearing_true(p_60, cape) - 60) < 0.2
    off_60 = F.distance_nm(p_60, cape)
    t1 = 10 * 60
    t2 = t1 + round(mins)
    ex.append({
        "id": f"{CHART_ID}.doubling-the-angle", "tickets": TICKETS, "kind": "distance-off", "difficulty": "medium",
        "prompt": f"A vessel steers 000° true at 6 knots with no current. At {hhmm(t1)} Cape Merlin Light is 30° on the starboard bow. At {hhmm(t2)} it is 60° on the starboard bow. How far off the light is she at {hhmm(t2)}, and how far off will she pass it when it is abeam?",
        "givens": {"course_true": 0, "speed_kn": 6,
                   "bearings": [{"mark_id": "cape-merlin-light", "bearing_true": 30, "time": hhmm(t1)},
                                {"mark_id": "cape-merlin-light", "bearing_true": 60, "time": hhmm(t2)}]},
        "answers": [{"label": f"Distance off at {hhmm(t2)} (nautical miles)", "kind": "number", "value": round(off_60, 1), "tolerance": 0.1, "unit": "nautical miles"},
                    {"label": "Distance off when abeam (nautical miles)", "kind": "number", "value": round(d_abeam, 1), "tolerance": 0.1, "unit": "nautical miles"}],
        "method": ["Doubling the angle on the bow: when the angle doubles, the distance off equals the distance run between the two bearings, because the triangle has two equal sides.",
                   f"Run = 6 knots × {round(mins)} minutes = {run:.1f} nautical miles, so she is {off_60:.1f} nautical miles off at {hhmm(t2)}.",
                   "With 30° and 60° the distance off when abeam is the second distance × sin 60°, about 0.87 of it.",
                   f"{off_60:.1f} × 0.87 ≈ {d_abeam:.1f} nautical miles off when abeam."],
        "assumptions": ["No current and no leeway, so the run through the water is the run over the ground."],
        "review_status": "needs_expert_review"})

    # 4 running fix on one light
    x4, y4a, run4, spd4 = 4.2, 1.4, 3.2, 8.0
    pa, pb = F.pos(x4, y4a), F.pos(x4, y4a + run4)
    assert segment_clear((x4, y4a), (x4, y4a + run4), 0.6)
    tb_a, tb_b = F.bearing_true(pa, cape), F.bearing_true(pb, cape)
    mins4 = run4 / spd4 * 60
    t4a = 9 * 60
    t4b = t4a + round(mins4)
    ex.append({
        "id": f"{CHART_ID}.running-fix", "tickets": TICKETS, "kind": "running-fix", "difficulty": "hard",
        "prompt": f"A vessel steers 000° true at 8 knots with no current. At {hhmm(t4a)} Cape Merlin Light bears {round(tb_a):03d}° true. At {hhmm(t4b)} it bears {round(tb_b):03d}° true. Find her position at {hhmm(t4b)} by a running fix.",
        "givens": {"course_true": 0, "speed_kn": spd4,
                   "bearings": [{"mark_id": "cape-merlin-light", "bearing_true": round(tb_a), "time": hhmm(t4a)},
                                {"mark_id": "cape-merlin-light", "bearing_true": round(tb_b), "time": hhmm(t4b)}]},
        "answers": [{"label": f"Running fix at {hhmm(t4b)}", "kind": "position", "value": pb, "tolerance": 0.15, "unit": "nautical miles"}],
        "method": [f"Draw the first position line through the light on {round(tb_a):03d}° true. She was somewhere on it at {hhmm(t4a)}.",
                   f"Run = 8 knots × {round(mins4)} minutes = {run4:.1f} nautical miles.",
                   f"From any point on the first line, lay off the course 000° for {run4:.1f} miles. Through the end of that run, draw a line parallel to the first: the transferred position line. Mark it with two arrowheads.",
                   f"Draw the second position line through the light on {round(tb_b):03d}° true.",
                   f"Where the transferred line crosses the second line is the running fix, about {fmt_pos(pb)}. It is only as good as the course and speed used for the run."],
        "assumptions": ["No current and no leeway between the two bearings."],
        "review_status": "needs_expert_review"})

    # 5 clearing bearing for Outer Shoal on North Bluff Beacon
    margin_pt = (OUTER_SHOAL[0] + 0.3, OUTER_SHOAL[1])
    clr = F.bearing_true(F.pos(*margin_pt), bluff)
    clr_r = round(clr)
    on_track = F.bearing_true(F.pos(4.0, OUTER_SHOAL[1]), bluff)
    assert on_track < clr, "safe side should show a smaller bearing"
    ex.append({
        "id": f"{CHART_ID}.clearing-bearing", "tickets": TICKETS, "kind": "clearing-bearing", "difficulty": "medium",
        "prompt": "Heading north along the coast, you want to pass at least 0.3 nautical miles east of Outer Shoal. Using North Bluff Beacon ahead, find the clearing bearing to keep you safe, and decide whether the beacon must bear not more than or not less than it.",
        "givens": {},
        "answers": [{"label": "Clearing bearing on North Bluff Beacon", "kind": "bearing", "value": clr_r, "tolerance": 2, "unit": "degrees true"}],
        "method": ["Mark a point 0.3 nautical miles east of Outer Shoal: the closest you are willing to pass.",
                   "Draw a line from that point to North Bluff Beacon. This is the clearing line. Read its bearing on the true ring.",
                   f"The clearing bearing is about {clr_r:03d}° true. Hatch the dangerous side of the line, towards the shoal.",
                   f"On the safe side, east of the line, the beacon bears less (about {round(on_track):03d}° from a point on the coastal track abreast the shoal). So the beacon must bear not more than {clr_r:03d}° true. If it bears more, you are standing into danger.",
                   "Convert to compass before you use it at the steering compass or a hand-bearing compass."],
        "review_status": "needs_expert_review"})

    # 6 deviation from a transit
    tr = F.bearing_true(cape, bluff)  # line of the transit, seen from the south-west
    on_line = (cape_xy[0] - 0.9 * math.sin(math.radians(tr)), cape_xy[1] - 0.9 * math.cos(math.radians(tr)))
    assert clear_of_land([on_line], 0.3)
    dev_w = 2.0
    comp = round(rot360(tr + VAR_W + dev_w))
    dev_found = comp - VAR_W - tr  # West positive: T = C - W
    ex.append({
        "id": f"{CHART_ID}.deviation-by-transit", "tickets": TICKETS, "kind": "compass-conversion", "difficulty": "hard",
        "prompt": f"Steering 030° by compass, a vessel sees Cape Merlin Light and North Bluff Beacon come into line. At that moment the steering compass gives a bearing of {comp:03d}° for the pair. Measure the true bearing of the transit from the chart. The year is {EXERCISE_YEAR}. What is the deviation on this heading?",
        "givens": {"course_compass": 30},
        "answers": [{"label": "True bearing of the transit", "kind": "bearing", "value": round(tr), "tolerance": 1, "unit": "degrees true"},
                    {"label": "Deviation, in degrees West", "kind": "number", "value": round(dev_found), "tolerance": 1, "unit": "degrees West"}],
        "method": ["Draw a line through Cape Merlin Light and North Bluff Beacon and read its bearing on the true ring: that is the true bearing of the transit.",
                   f"Update the variation: the rose says 16°40′W in 2016, decreasing 4′ a year. Ten years is 40′, so the variation is {VAR_TXT}.",
                   f"True to magnetic: West is best, so add. {tr:.1f}° + 16° = {tr + VAR_W:.1f}° magnetic.",
                   f"The compass read {comp:03d}°. Magnetic {tr + VAR_W:.1f}° against compass {comp}°: the compass reads more, so the deviation is West.",
                   f"Deviation = {comp} − {tr + VAR_W:.1f} ≈ {round(dev_found)}° West, for the heading 030° compass only."],
        "assumptions": [f"Variation in {EXERCISE_YEAR} is {VAR_TXT}. The two marks are charted accurately and the transit is sharp."],
        "review_status": "needs_expert_review"})

    # 7 estimated position allowing for current
    s7 = (4.2, 3.9)
    course7, speed7, mins7 = 330.0, 6.0, 30
    set7, rate7 = 200.0, 1.6
    run7 = speed7 * mins7 / 60
    drift7 = rate7 * mins7 / 60
    dr7 = (s7[0] + run7 * math.sin(math.radians(course7)), s7[1] + run7 * math.cos(math.radians(course7)))
    ep7 = (dr7[0] + drift7 * math.sin(math.radians(set7)), dr7[1] + drift7 * math.cos(math.radians(set7)))
    assert clear_of_land([s7, dr7, ep7], 0.3)
    s7p, ep7p = F.pos(*s7), F.pos(*ep7)
    ex.append({
        "id": f"{CHART_ID}.estimated-position", "tickets": TICKETS, "kind": "current-effect", "difficulty": "medium",
        "prompt": f"At 15:00 a vessel is fixed at {fmt_pos(s7p)}. She steers 330° true at 6 knots. The current is setting 200° true at 1.6 knots. Plot her estimated position for 15:30.",
        "givens": {"start_position": s7p, "start_time": "15:00", "course_true": course7, "speed_kn": speed7, "duration_min": mins7,
                   "current": {"set_true": set7, "rate_kn": rate7}},
        "answers": [{"label": "Estimated position at 15:30", "kind": "position", "value": ep7p, "tolerance": 0.12, "unit": "nautical miles"}],
        "method": ["From the fix, lay off 330° true for 3.0 nautical miles (6 knots for half an hour). That is the DR.",
                   "From the DR, lay off the current: 200° true for 0.8 nautical miles (1.6 knots for half an hour).",
                   "The end of the current line is the estimated position (EP). Mark it with a triangle and the time.",
                   f"The EP is about {fmt_pos(ep7p)}. The line from the fix to the EP is her track over the ground."],
        "assumptions": ["The current is steady for the half hour. No leeway."],
        "review_status": "needs_expert_review"})

    # 8 fix from two lights, true bearings
    hidden = (3.9, 2.1)
    assert clear_of_land([hidden], 0.5)
    hp = F.pos(*hidden)
    b1, b2 = round(F.bearing_true(hp, cape)), round(F.bearing_true(hp, low))
    ex.append({
        "id": f"{CHART_ID}.fix-two-lights", "tickets": TICKETS, "kind": "cross-bearing-fix", "difficulty": "medium",
        "prompt": f"At night a vessel takes bearings of Cape Merlin Light, {b1:03d}° true, and Low Point Light, {b2:03d}° true, at the same moment. Find her position, and say which hazard lies about a mile to the west of her.",
        "givens": {"bearings": [{"mark_id": "cape-merlin-light", "bearing_true": b1}, {"mark_id": "low-point-light", "bearing_true": b2}]},
        "answers": [{"label": "Position of the vessel", "kind": "position", "value": hp, "tolerance": 0.15, "unit": "nautical miles"}],
        "method": ["Identify each light by its characteristic before trusting the bearing: Cape Merlin Fl W 6s, Low Point Fl(2) W 6s.",
                   "Draw each bearing line through its light, running back towards the vessel.",
                   f"The lines cross at about {fmt_pos(hp)}. They cut at about {abs(b2 - b1)}°, a good angle.",
                   "Outer Shoal lies about a mile to the west of her."],
        "review_status": "needs_expert_review"})
    return {"chart_id": CHART_ID, "exercises": ex}


# ---------- drawing ----------
S = 120  # px per nm
X0, Y0 = 90, 90
W_PX, H_PX = int(F.w * S), int(F.h * S)
CANVAS_W, CANVAS_H = X0 + W_PX + 400, Y0 + H_PX + 110
INK = "#1b2a41"


def px(x, y):
    return X0 + x * S, Y0 + (F.h - y) * S


def ppos(p):
    return px(*F.xy(p))


def esc(t):
    return t.replace("&", "&amp;").replace("<", "&lt;")


def text(x, y, s, size=16, anchor="middle", fill=INK, weight="normal", style="normal", extra=""):
    return f'<text x="{x:.1f}" y="{y:.1f}" font-size="{size}" text-anchor="{anchor}" fill="{fill}" font-weight="{weight}" font-style="{style}" font-family="Inter, Arial, sans-serif" {extra}>{esc(s)}</text>'


def poly_path(points):
    return "M" + " L".join(f"{x:.1f} {y:.1f}" for x, y in (px(*p) for p in points)) + " Z"


def band_paths(depth, xs, ys):
    gen = contourpy.contour_generator(xs, ys, depth, fill_type=contourpy.FillType.OuterCode)
    bands = [(0, 2, "#8fc1da"), (2, 5, "#acd2e5"), (5, 10, "#c9e3f0"), (10, 61, "#eef7fb")]
    out = []
    for lo, hi, col in bands:
        pts, codes = gen.filled(lo, hi)
        d = []
        for poly, cd in zip(pts, codes):
            for (x, y), c in zip(poly, cd):
                sx, sy = px(x, y)
                d.append(("M" if c == 1 else "Z" if c == 79 else "L") + (f"{sx:.1f} {sy:.1f}" if c != 79 else ""))
        out.append(f'<path d="{" ".join(d)}" fill="{col}" fill-rule="evenodd"/>')
    lgen = contourpy.contour_generator(xs, ys, depth)
    for lvl in (2, 5, 10):
        for line in lgen.lines(lvl):
            out.append(f'<path d="M{" L".join(f"{px(x, y)[0]:.1f} {px(x, y)[1]:.1f}" for x, y in line)}" fill="none" stroke="#5d8fab" stroke-width="1.2" stroke-dasharray="{"" if lvl == 5 else "6 3" if lvl == 2 else "2 3"}"/>')
    return out


def rose(cx, cy, r, var_deg):
    s = f'<g><circle cx="{cx}" cy="{cy}" r="{r}" fill="#ffffffcc" stroke="{INK}" stroke-width="1.5"/><circle cx="{cx}" cy="{cy}" r="{r*0.74}" fill="none" stroke="#9b2c6a" stroke-width="1.5"/>'
    for ring, rad, col, rot in ((0, r, INK, 0), (1, r * 0.74, "#9b2c6a", var_deg)):
        for a in range(0, 360, 5):
            ln = 12 if a % 10 == 0 else 6
            ang = math.radians(a + rot)
            k = 0.5 if ring else 0.7
            x1, y1 = cx + (rad - ln * k) * math.sin(ang), cy - (rad - ln * k) * math.cos(ang)
            x2, y2 = cx + rad * math.sin(ang), cy - rad * math.cos(ang)
            s += f'<line x1="{x1:.1f}" y1="{y1:.1f}" x2="{x2:.1f}" y2="{y2:.1f}" stroke="{col}" stroke-width="1"/>'
            if a % 30 == 0 and ring == 0:
                lx, ly = cx + (r + 14) * math.sin(ang), cy - (r + 14) * math.cos(ang) + 5
                s += text(lx, ly, f"{a:03d}", 12, fill=INK)
    s += f'<line x1="{cx}" y1="{cy - r*0.74}" x2="{cx}" y2="{cy - r}" stroke="{INK}" stroke-width="3"/>'
    s += f'<g transform="rotate({var_deg} {cx} {cy})"><polygon points="{cx},{cy - r*0.74 + 2} {cx-5},{cy - r*0.74 + 14} {cx+5},{cy - r*0.74 + 14}" fill="#9b2c6a"/></g>'
    s += text(cx, cy - 6, "VAR 16°40′W", 13, fill="#9b2c6a", weight="bold") + text(cx, cy + 10, "2016", 12, fill="#9b2c6a") + text(cx, cy + 25, "decr. 4′/yr", 11, fill="#9b2c6a")
    return s + "</g>"


def scale_frame():
    s = f'<rect x="{X0}" y="{Y0}" width="{W_PX}" height="{H_PX}" fill="none" stroke="{INK}" stroke-width="2"/>'
    for i in range(int(F.h * 5)):
        y = Y0 + H_PX - (i + 1) * S / 5
        col = INK if i % 2 == 0 else "#ffffff"
        for xx in (X0 - 10, X0 + W_PX):
            s += f'<rect x="{xx}" y="{y:.1f}" width="10" height="{S/5:.1f}" fill="{col}" stroke="{INK}" stroke-width="0.8"/>'
    for m in range(int(F.h) + 1):
        y = Y0 + H_PX - m * S
        lab = f"{int(F.lat0)}°{m:02d}′N"
        s += text(X0 - 16, y + 5, lab, 13, anchor="end") + text(X0 + W_PX + 16, y + 5, lab, 13, anchor="start")
    px_per_min = S * F.cos
    west_min = abs(F.lon0) * 60
    total = int(W_PX / (px_per_min / 5))
    for i in range(total):
        x = X0 + i * px_per_min / 5
        col = INK if i % 2 == 0 else "#ffffff"
        for yy in (Y0 - 10, Y0 + H_PX):
            s += f'<rect x="{x:.1f}" y="{yy}" width="{px_per_min/5:.1f}" height="10" fill="{col}" stroke="{INK}" stroke-width="0.8"/>'
    for k in range(0, int(F.w / F.cos) + 2):
        wm = math.floor(west_min) - k
        xnm = (west_min - wm) * F.cos
        if xnm < 0 or xnm > F.w:
            continue
        x = X0 + xnm * S
        lab = f"{int(wm // 60)}°{int(wm % 60):02d}′W"
        s += text(x, Y0 - 16, lab, 13) + text(x, Y0 + H_PX + 28, lab, 13)
    return s


def draw(chart, grid):
    xs, ys, depth, _ = grid
    o = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {CANVAS_W} {CANVAS_H}" width="{CANVAS_W}" height="{CANVAS_H}" role="img" aria-labelledby="t d">',
         '<title id="t">Coastal Leg, a fictional training chart</title>',
         '<desc id="d">A made-up chart of a coast running north and south with Cape Merlin, an offshore reef with Seal Islet, Seal Reef that dries and Outer Shoal, three lights and a beacon. Fictional, not for navigation.</desc>',
         f'<rect width="{CANVAS_W}" height="{CANVAS_H}" fill="#ffffff"/>',
         f'<clipPath id="c"><rect x="{X0}" y="{Y0}" width="{W_PX}" height="{H_PX}"/></clipPath><g clip-path="url(#c)">']
    o += band_paths(depth, xs, ys)
    for n, (k, ring) in RINGS.items():
        o.append(f'<path d="{poly_path(ring)}" fill="#f1e3b3" stroke="#6b5b2a" stroke-width="2"/>')
    for n, (lx, ly) in {"CAPE SHORE": (7.6, 3.4), "Cape Merlin": (5.75, 3.55)}.items():
        x, y = px(lx, ly)
        o.append(text(x, y, n, 17 if n.isupper() else 14, fill="#6b5b2a", weight="bold" if n.isupper() else "normal", style="italic"))
    x, y = px(2.55, 3.7)
    o.append(text(x, y, "Seal Islet", 12, anchor="start", fill="#6b5b2a", style="italic"))
    for s_ in chart["soundings"]:
        x, y = ppos(s_["position"])
        o.append(text(x, y + 4, f"{s_['depth_m']:g}", 13, fill="#27506b", style="italic"))
    for h in chart["hazards"]:
        x, y = ppos(h["position"])
        if h["kind"] == "drying-rock":
            o.append(f'<path d="M{x-8} {y} h16 M{x} {y-8} v16 M{x-6} {y-6} l12 12 M{x+6} {y-6} l-12 12" stroke="{INK}" stroke-width="1.6"/>')
            o.append(text(x + 24, y - 6, f"{h['drying_height_m']:g}", 14, fill=INK, style="italic", extra='text-decoration="underline"'))
            o.append(text(x, y + 26, h["name"], 13, style="italic"))
        else:
            o.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="30" fill="none" stroke="#27506b" stroke-width="1.6" stroke-dasharray="2 4"/>')
            o.append(text(x, y + 4, f"{h['depth_m']:g}", 14, fill="#27506b", style="italic"))
            o.append(text(x, y + 48, h["name"], 13, style="italic"))
    for a in chart["aids"]:
        x, y = ppos(a["position"])
        # Shore marks: labels go to seaward, on the west side.
        if a["kind"] == "light":
            o.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="4" fill="{INK}"/><path d="M{x} {y} l-9 -22 a30 30 0 0 1 22 0 z" fill="#c2399a" stroke="#c2399a" stroke-width="1" opacity="0.85"/>')
            o.append(text(x - 16, y - 6, a["name"], 14, anchor="end", weight="bold"))
            o.append(text(x - 16, y + 11, f"{a['characteristic']} {a['height_m']}m {a['range_nm']}M", 13, anchor="end", fill="#9b2c6a"))
        else:
            o.append(f'<path d="M{x} {y-14} l-7 14 h14 z" fill="{INK}"/>')
            o.append(text(x - 14, y - 2, a["name"], 14, anchor="end", weight="bold"))
    for r_ in chart["compass_roses"]:
        x, y = ppos(r_["position"])
        o.append(rose(x, y, 0.52 * S, -(16 + 40 / 60)))
    o.append("</g>")
    o.append(scale_frame())
    rx = X0 + W_PX + 120
    o.append(text(rx, Y0 + 18, "COASTAL LEG", 26, anchor="start", weight="bold"))
    o.append(text(rx, Y0 + 44, "A fictional place for chartwork practice", 14, anchor="start", fill="#444"))
    o.append(f'<rect x="{rx}" y="{Y0 + 62}" width="230" height="64" rx="6" fill="#b00020"/>')
    o.append(text(rx + 115, Y0 + 88, "FICTIONAL TRAINING CHART", 15, fill="#fff", weight="bold") + text(rx + 115, Y0 + 110, "NOT FOR NAVIGATION", 15, fill="#fff", weight="bold"))
    yy = Y0 + 160
    for line in ["Depths in metres below chart datum.", "Drying heights above chart datum.", "Positions in degrees and minutes.",
                 "Distances in nautical miles:", "1′ of latitude = 1 nautical mile.", f"Nominal scale 1:{chart['scale_ratio']:,}."]:
        o.append(text(rx, yy, line, 14, anchor="start"))
        yy += 22
    yy += 14
    o.append(text(rx, yy, "Legend", 17, anchor="start", weight="bold"))
    yy += 24
    short = ["Light: Fl flashing, Fl(2) group of two, Oc occulting; then period, height (m), range (M)",
             "Beacon, fixed unlit mark", "Rock that dries; underlined number is height above datum (m)",
             "Shoal; number is least depth (m)", "Soundings in metres", "Compass rose: outer ring true, inner ring magnetic"]
    for line in short:
        for i, w in enumerate(textwrap.wrap(line, 34)):
            o.append(text(rx + (14 if i else 0), yy, ("• " if i == 0 else "") + w, 13, anchor="start"))
            yy += 18
        yy += 4
    bx, by = rx, Y0 + H_PX - 40
    o.append(f'<rect x="{bx}" y="{by}" width="{S}" height="8" fill="{INK}"/><rect x="{bx + S/2}" y="{by}" width="{S/2}" height="8" fill="#fff" stroke="{INK}"/>')
    o.append(text(bx, by + 26, "0", 13) + text(bx + S, by + 26, "1 nautical mile", 13, anchor="start"))
    o.append(text(X0 + W_PX / 2, CANVAS_H - 24, "Fictional training chart. Not for navigation. Positions, depths and hazards are invented. NauticleBC study aid.", 14, fill="#b00020", weight="bold"))
    o.append("</svg>")
    return "\n".join(o)


def main():
    chart, grid = build_chart()
    exercises = build_exercises(chart)
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / f"{CHART_ID}.chart.json").write_text(json.dumps(chart, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    (OUT / f"{CHART_ID}.exercises.json").write_text(json.dumps(exercises, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    (OUT / f"{CHART_ID}.svg").write_text(draw(chart, grid), encoding="utf-8")
    print(f"wrote {CHART_ID}: {len(chart['soundings'])} soundings, {len(exercises['exercises'])} exercises")


if __name__ == "__main__":
    main()
