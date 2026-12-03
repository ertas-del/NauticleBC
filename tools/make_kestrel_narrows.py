#!/usr/bin/env python3
"""Generate the Kestrel Narrows synthetic chart, its exercises and its drawing from one set of numbers.

Writes content/charts/kestrel-narrows.{chart.json,exercises.json,svg}. Run tools/render_figures.py afterwards for the PNG.
The place is fictional and sits in open ocean where no real land exists. Every answer is computed from the stored chart
data, so the chart, the questions and the answer key cannot disagree. Re-run after changing anything here.

This is the second training chart. It builds on Training Harbour with a narrow channel, current sums (set and drift,
course to steer), a compass-to-true conversion with easterly deviation, and a falling-tide window over a shoal.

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
CHART_ID = "kestrel-narrows"
VARIATION = {"degrees": 18, "minutes": 20, "direction": "E", "year": 2018, "annual_change_minutes": -6.0}
EXERCISE_YEAR = 2026
VAR_NOW = 18 + 20 / 60 - (6 / 60) * (EXERCISE_YEAR - 2018)  # 17°32′E
VAR_TXT = "17°32′E"
DEV_E = 2.0  # degrees East, on the headings used
TICKETS = ["master-limited-60gt", "fishing-master-4", "master-150gt-domestic"]

F = Frame(lat0=35.0, lon0=-148.33333, width_nm=7.0, height_nm=6.0)

# ---- the place (nm from the south-west corner) ----
NORTH_SHORE = [(0, 4.7), (0.9, 4.5), (1.8, 4.6), (2.6, 4.3), (3.0, 3.9), (3.2, 3.6), (3.45, 3.75), (3.7, 4.2),
               (4.6, 4.5), (5.2, 4.9), (6.2, 4.8), (7.0, 5.0), (7.0, 6.0), (0, 6.0)]
LONG_ISLAND = [(1.6, 2.2), (2.0, 2.75), (2.35, 3.0), (2.9, 3.05), (3.6, 2.95), (4.4, 3.0), (5.3, 2.7), (6.2, 2.4),
               (6.5, 1.9), (6.0, 1.5), (4.8, 1.4), (3.5, 1.5), (2.4, 1.6), (1.8, 1.8)]
TERN_ISLET = [(5.45, 3.9), (5.6, 3.85), (5.75, 3.95), (5.72, 4.1), (5.55, 4.12)]
RINGS = {"North Shore": ("mainland", NORTH_SHORE), "Long Island": ("island", LONG_ISLAND), "Tern Islet": ("island", TERN_ISLET)}
BELL_ROCK = (1.15, 3.95)
KELP_BANK = (4.9, 3.75)
ROSES = [(0.9, 1.0), (6.4, 3.2)]

AIDS = [
    ("raven-point-light", "Raven Point Light", "light", (3.2, 3.64), "Fl W 5s", "white", 18, 10, None),
    ("spit-point-light", "Spit Point Light", "light", (2.4, 2.98), "Fl(3) W 10s", "white", 12, 8, None),
    ("tern-islet-light", "Tern Islet Light", "light", (5.6, 3.99), "Iso W 4s", "white", 9, 7, None),
    ("west-approach-buoy", "West Approach Buoy", "buoy", (0.7, 3.15), "Mo(A) W 6s", "red and white vertical stripes", None, None,
     "Safe-water mark at the western approach to the narrows."),
]


def depth_field(xs, ys):
    inside, dist, gx, gy = land_mask_and_distance([r for _, r in RINGS.values()], xs, ys)
    d = 2.5 + 32.0 * (1 - np.exp(-dist / 0.7))
    d -= 26.0 * np.exp(-((gx - BELL_ROCK[0]) ** 2 + (gy - BELL_ROCK[1]) ** 2) / 0.03)
    d -= 20.0 * np.exp(-((gx - KELP_BANK[0]) ** 2 + (gy - KELP_BANK[1]) ** 2) / 0.05)
    d = np.clip(d, 0.4, 45)
    return np.where(inside, 0.0, d), inside, gx, gy


def keep_clear(px, py):
    if any(math.hypot(px - rx, py - ry) < 0.62 for rx, ry in ROSES):
        return True
    if any(math.hypot(px - hx, py - hy) < 0.45 for hx, hy in (BELL_ROCK, KELP_BANK)):
        return True
    for a in AIDS:
        ax, ay = a[3]
        if ax - 0.15 <= px <= ax + 1.45 and ay - 0.3 <= py <= ay + 0.25:
            return True
    return False


def build_chart():
    xs = np.arange(0, F.w + 0.0001, 0.05)
    ys = np.arange(0, F.h + 0.0001, 0.05)
    depth, inside, gx, gy = depth_field(xs, ys)
    rng = np.random.default_rng(11)
    soundings = []
    for y in np.arange(0.3, F.h - 0.2, 0.42):
        for x in np.arange(0.3, F.w - 0.2, 0.42):
            px, py = float(x + rng.uniform(-0.1, 0.1)), float(y + rng.uniform(-0.1, 0.1))
            i, j = int(round(py / 0.05)), int(round(px / 0.05))
            if inside[i, j] or depth[i, j] < 0.6 or keep_clear(px, py):
                continue
            d = float(depth[i, j])
            soundings.append({"position": F.pos(px, py), "depth_m": round(d, 1) if d < 21 else float(int(round(d)))})
    hazards = [
        {"id": "bell-rock", "kind": "drying-rock", "name": "Bell Rock", "position": F.pos(*BELL_ROCK), "drying_height_m": 0.9},
        {"id": "kelp-bank", "kind": "shoal", "name": "Kelp Bank", "position": F.pos(*KELP_BANK), "depth_m": 1.8},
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
        "title": "Kestrel Narrows",
        "fictional": True,
        "area_note": "Kestrel Narrows is an invented channel between a mainland shore and Long Island, in open ocean where no land exists. It is made only for chartwork practice with currents and tides, and must never be used for navigation.",
        "module": "chartwork",
        "datum": {"description": "Soundings are in metres below chart datum, the lowest normal tide level in this fictional area. Drying heights are above chart datum.", "depth_unit": "metres"},
        "extent": F.extent(),
        "scale_ratio": 25000,
        "variation": VARIATION,
        "compass_roses": [{"id": "rose-west", "position": F.pos(*ROSES[0])}, {"id": "rose-east", "position": F.pos(*ROSES[1])}],
        "land": [{"name": n, "kind": k, "ring": [F.pos(*p) for p in r]} for n, (k, r) in RINGS.items()],
        "soundings": soundings,
        "hazards": hazards,
        "aids": aids,
        "legend": [
            {"symbol": "light", "meaning": "Light. Fl = flashing, Fl(3) = group of three flashes, Iso = isophase (equal light and dark); then the period in seconds, height in metres and range in nautical miles."},
            {"symbol": "buoy", "meaning": "Buoy. Red and white vertical stripes mark safe water."},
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
    """Check that every point is in water and at least margin nm from any land."""
    xs = np.array([p[0] for p in points])
    ys = np.array([p[1] for p in points])
    inside, dist, _, _ = land_mask_and_distance([r for _, r in RINGS.values()], xs, ys)
    # land_mask_and_distance works on a grid; take the diagonal for our point list
    ok = all(not inside[i, i] and dist[i, i] >= margin for i in range(len(points)))
    return ok


def segment_clear(a, b, margin=0.25, steps=40):
    pts = [(a[0] + (b[0] - a[0]) * t / steps, a[1] + (b[1] - a[1]) * t / steps) for t in range(steps + 1)]
    return clear_of_land(pts, margin)


def build_exercises(chart):
    ex = []
    hw, lw = {"time": "08:00", "height_m": 4.4}, {"time": "14:00", "height_m": 0.8}
    rng_t = 4.4 - 0.8
    falls = [1, 2, 3, 3, 2, 1]
    heights = [4.4]
    for t in falls:
        heights.append(round(heights[-1] - rng_t * t / 12, 3))  # 08:00 .. 14:00

    raven = pos_of(chart, "raven-point-light")
    spit = pos_of(chart, "spit-point-light")
    tern = pos_of(chart, "tern-islet-light")
    buoy = pos_of(chart, "west-approach-buoy")

    # 1 read a position
    ex.append({
        "id": f"{CHART_ID}.read-tern-islet-light", "tickets": TICKETS, "kind": "read-position", "difficulty": "easy",
        "prompt": "Read the latitude and longitude of Tern Islet Light from the chart scales.",
        "givens": {},
        "answers": [{"label": "Position of Tern Islet Light", "kind": "position", "value": tern, "tolerance": 0.1, "unit": "nautical miles"}],
        "method": ["Draw a faint line from the light across to the side scale and read the latitude.",
                   "Draw a faint line from the light up to the top or bottom scale and read the longitude.",
                   f"The light is at {fmt_pos(tern)}."],
        "review_status": "needs_expert_review"})

    # 2 plot a position, bearing and distance to a light
    p2 = F.pos(1.0, 2.2)
    b2, d2 = F.bearing_true(p2, raven), F.distance_nm(p2, raven)
    ex.append({
        "id": f"{CHART_ID}.plot-and-measure", "tickets": TICKETS, "kind": "plot-position", "difficulty": "easy",
        "prompt": f"Plot the position {fmt_pos(p2)}. Then measure the true bearing and the distance from that position to Raven Point Light.",
        "givens": {"start_position": p2},
        "answers": [{"label": "True bearing to Raven Point Light", "kind": "bearing", "value": round(b2), "tolerance": 2, "unit": "degrees true"},
                    {"label": "Distance to Raven Point Light", "kind": "distance", "value": round(d2, 1), "tolerance": 0.1, "unit": "nautical miles"}],
        "method": ["Find the latitude on the side scale and the longitude on the top or bottom scale. Where the two faint lines cross is the position.",
                   "Lay the parallel rule from the position to the light, walk it to a compass rose and read the outer (true) ring.",
                   "Open the dividers from the position to the light and read the distance on the latitude scale beside it.",
                   f"Bearing about {round(b2):03d}° true, distance about {d2:.1f} nautical miles."],
        "review_status": "needs_expert_review"})

    # 3 course and distance through the narrows
    wp = (3.25, 3.32)
    assert segment_clear(F.xy(buoy), wp, 0.2), "approach track too close to land"
    wp_pos = F.pos(*wp)
    c3, d3 = F.bearing_true(buoy, wp_pos), F.distance_nm(buoy, wp_pos)
    bell_off = min(math.hypot(F.xy(buoy)[0] + (wp[0] - F.xy(buoy)[0]) * t / 50 - BELL_ROCK[0],
                              F.xy(buoy)[1] + (wp[1] - F.xy(buoy)[1]) * t / 50 - BELL_ROCK[1]) for t in range(51))
    ex.append({
        "id": f"{CHART_ID}.course-into-the-narrows", "tickets": TICKETS, "kind": "course-distance", "difficulty": "easy",
        "prompt": f"From the West Approach Buoy a vessel heads for a waypoint in the middle of the narrows at {fmt_pos(wp_pos)}. Find the true course and the distance, and say how far the track passes from Bell Rock.",
        "givens": {"start_position": buoy},
        "answers": [{"label": "True course", "kind": "bearing", "value": round(c3), "tolerance": 2, "unit": "degrees true"},
                    {"label": "Distance", "kind": "distance", "value": round(d3, 1), "tolerance": 0.1, "unit": "nautical miles"},
                    {"label": "Closest distance to Bell Rock", "kind": "distance", "value": round(bell_off, 1), "tolerance": 0.1, "unit": "nautical miles"}],
        "method": ["Plot the waypoint and draw the track from the buoy to it.",
                   "Walk the parallel rule to a compass rose and read the true course on the outer ring.",
                   "Step the dividers along the track for the distance.",
                   "For the clearance, measure square off the track from Bell Rock to the line.",
                   f"Course about {round(c3):03d}° true, {d3:.1f} nautical miles, passing about {bell_off:.1f} nautical miles from Bell Rock."],
        "review_status": "needs_expert_review"})

    # 4 compass to true, deviation East
    cc = 64
    ct = rot360(cc + DEV_E + VAR_NOW)
    ex.append({
        "id": f"{CHART_ID}.compass-to-true", "tickets": TICKETS, "kind": "compass-conversion", "difficulty": "medium",
        "prompt": f"A vessel steers {cc:03d}° by compass. Deviation on this heading is 2° East. The year is {EXERCISE_YEAR}; the variation and its yearly change are on the compass rose. What is her true course?",
        "givens": {"course_compass": cc, "deviation": {"degrees": 2, "direction": "E"}},
        "answers": [{"label": "True course", "kind": "bearing", "value": round(ct), "tolerance": 1, "unit": "degrees true"}],
        "method": ["Update the variation: the rose says 18°20′E in 2018, decreasing 6′ a year. Eight years is 48′, so the variation is 17°32′E.",
                   "Going up from Compass to Magnetic to True, East is added (Correcting Add East).",
                   f"Compass {cc}° + 2° East deviation = {cc + 2}° magnetic.",
                   f"{cc + 2}° + 17°32′ East variation = {ct:.1f}°, so about {round(ct):03d}° true."],
        "assumptions": [f"Variation in {EXERCISE_YEAR} is {VAR_TXT}."],
        "review_status": "needs_expert_review"})

    # 5 dead reckoning out of the narrows
    s5 = F.pos(3.4, 3.35)
    dr5 = F.advance(s5, 95, 3.0)
    assert segment_clear((3.4, 3.35), F.xy(dr5), 0.2), "DR track too close to land"
    ex.append({
        "id": f"{CHART_ID}.dr-out-of-the-narrows", "tickets": TICKETS, "kind": "dr-position", "difficulty": "medium",
        "prompt": f"At 10:20 a vessel is fixed at {fmt_pos(s5)}. She steers 095° true at 6 knots. Plot her dead reckoning position for 10:50.",
        "givens": {"start_position": s5, "start_time": "10:20", "course_true": 95, "speed_kn": 6, "duration_min": 30},
        "answers": [{"label": "DR position at 10:50", "kind": "position", "value": dr5, "tolerance": 0.1, "unit": "nautical miles"}],
        "method": ["Plot the fix and lay off 095° true from it.",
                   "Distance = 6 knots × 0.5 hour = 3.0 nautical miles. Step it off along the course line and mark the DR.",
                   "Look along the line before you trust it: Kelp Bank and Tern Islet lie to the north, on her port side, and the Long Island shore is to starboard.",
                   f"The DR is about {fmt_pos(dr5)}."],
        "assumptions": ["No current and no leeway."],
        "review_status": "needs_expert_review"})

    # 6 set and drift from a DR and a fix
    s6 = (0.5, 0.4)
    set6, rate6, mins6 = 20.0, 0.9, 40
    dr6 = (s6[0] + 6 * mins6 / 60, s6[1])
    drift6 = rate6 * mins6 / 60
    fix6 = (dr6[0] + drift6 * math.sin(math.radians(set6)), dr6[1] + drift6 * math.cos(math.radians(set6)))
    assert clear_of_land([fix6, dr6], 0.3)
    fix6p, s6p, dr6p = F.pos(*fix6), F.pos(*s6), F.pos(*dr6)
    set_m, drift_m = F.bearing_true(dr6p, fix6p), F.distance_nm(dr6p, fix6p)
    ex.append({
        "id": f"{CHART_ID}.set-and-drift", "tickets": TICKETS, "kind": "current-effect", "difficulty": "medium",
        "prompt": f"At 09:00 a vessel is fixed at {fmt_pos(s6p)} and steers 090° true at 6 knots. At 09:40 she is fixed at {fmt_pos(fix6p)}. Find the set and drift of the current, and its rate.",
        "givens": {"start_position": s6p, "start_time": "09:00", "course_true": 90, "speed_kn": 6, "duration_min": 40},
        "answers": [{"label": "Set", "kind": "bearing", "value": round(set_m), "tolerance": 3, "unit": "degrees true"},
                    {"label": "Drift in 40 minutes", "kind": "distance", "value": round(drift_m, 1), "tolerance": 0.1, "unit": "nautical miles"},
                    {"label": "Rate", "kind": "number", "value": round(drift_m * 60 / mins6, 1), "tolerance": 0.15, "unit": "knots"}],
        "method": ["Work the DR for 09:40: 6 knots for 40 minutes is 4.0 nautical miles along 090° from the 09:00 fix.",
                   "Plot the 09:40 fix. The current has carried her from the DR to the fix.",
                   "The set is the direction from the DR to the fix, read on the true ring. The drift is the distance between them.",
                   f"Set about {round(set_m):03d}° true, drift {drift_m:.1f} nautical miles in 40 minutes, so the rate is {drift_m:.1f} × 60 ÷ 40 = {drift_m * 1.5:.1f} knots."],
        "assumptions": ["No leeway. The current is steady over the 40 minutes."],
        "review_status": "needs_expert_review"})

    # 7 course to steer for a current, speed made good and ETA
    a7, b7 = (0.8, 1.1), (6.4, 0.9)
    assert segment_clear(a7, b7, 0.25), "CTS track too close to land"
    set7, rate7, v7 = 340.0, 1.5, 8.0
    a7p, b7p = F.pos(*a7), F.pos(*b7)
    track = F.bearing_true(a7p, b7p)
    dist7 = F.distance_nm(a7p, b7p)
    tr = math.radians(track)
    t_hat = (math.sin(tr), math.cos(tr))
    c = (rate7 * math.sin(math.radians(set7)), rate7 * math.cos(math.radians(set7)))
    c_along = c[0] * t_hat[0] + c[1] * t_hat[1]
    c_cross = c[0] * t_hat[1] - c[1] * t_hat[0]  # positive = current pushes to the right of the track
    ang = math.degrees(math.asin(c_cross / v7))  # steer this many degrees to the left (negative = right)
    cts = rot360(track - ang)
    smg = v7 * math.cos(math.radians(ang)) + c_along
    eta = 14 * 60 + 10 + dist7 / smg * 60
    ex.append({
        "id": f"{CHART_ID}.course-to-steer", "tickets": TICKETS, "kind": "current-effect", "difficulty": "hard",
        "prompt": f"At 14:10 a vessel leaves {fmt_pos(a7p)} for {fmt_pos(b7p)}, south of Long Island. Her speed through the water is 8 knots. The current sets 340° true at 1.5 knots. Find the true course to steer to stay on the track, her speed made good, and her time of arrival.",
        "givens": {"start_position": a7p, "start_time": "14:10", "speed_kn": 8, "current": {"set_true": set7, "rate_kn": rate7}},
        "answers": [{"label": "Course to steer", "kind": "bearing", "value": round(cts), "tolerance": 2, "unit": "degrees true"},
                    {"label": "Speed made good", "kind": "number", "value": round(smg, 1), "tolerance": 0.2, "unit": "knots"},
                    {"label": "Arrival time, as minutes after midnight on the 24-hour clock", "kind": "time", "value": round(eta), "tolerance": 4, "unit": "minutes after midnight"}],
        "method": ["Draw the track from the start to the destination and run it on past the destination.",
                   "From the start, lay off the current: 340° true for 1.5 nautical miles (one hour of current). Mark its end.",
                   "Open the dividers to 8 nautical miles (one hour of the vessel's speed). From the end of the current line, swing an arc to cut the track.",
                   "The line from the end of the current to where the arc cuts the track is the course to steer. Read it on the true ring.",
                   "The distance from the start to where the arc cut the track is the speed made good, in knots.",
                   f"Course to steer about {round(cts):03d}° true. Speed made good about {smg:.1f} knots. {dist7:.1f} nautical miles at {smg:.1f} knots takes about {dist7 / smg * 60:.0f} minutes, so she arrives at about {hhmm(eta)}."],
        "assumptions": ["The current is steady for the whole passage. No leeway."],
        "review_status": "needs_expert_review"})

    # 8 cross-bearing fix, compass bearings with easterly deviation
    hidden = F.pos(1.7, 3.7)
    tb1, tb2 = F.bearing_true(hidden, raven), F.bearing_true(hidden, spit)
    cb1, cb2 = round(rot360(tb1 - VAR_NOW - DEV_E)), round(rot360(tb2 - VAR_NOW - DEV_E))
    corr = VAR_NOW + DEV_E
    ex.append({
        "id": f"{CHART_ID}.fix-two-lights", "tickets": TICKETS, "kind": "cross-bearing-fix", "difficulty": "hard",
        "prompt": f"In the western approach a vessel takes compass bearings of Raven Point Light ({cb1:03d}°) and Spit Point Light ({cb2:03d}°) at the same moment. Deviation is 2° East and the year is {EXERCISE_YEAR}. Find her position.",
        "givens": {"deviation": {"degrees": 2, "direction": "E"},
                   "bearings": [{"mark_id": "raven-point-light", "bearing_compass": cb1}, {"mark_id": "spit-point-light", "bearing_compass": cb2}]},
        "answers": [{"label": "Position of the vessel", "kind": "position", "value": hidden, "tolerance": 0.15, "unit": "nautical miles"}],
        "method": ["Update the variation to 17°32′E, as in the compass-to-true exercise.",
                   f"Compass to true: add East. 2° deviation + 17°32′ variation = {corr:.1f}° to add to each bearing.",
                   f"Raven Point Light: {cb1} + {corr:.1f} ≈ {round(rot360(cb1 + corr)):03d}° true. Spit Point Light: {cb2} + {corr:.1f} ≈ {round(rot360(cb2 + corr)):03d}° true.",
                   "Draw each bearing line through its light, running back towards the vessel (the reciprocal direction from the light).",
                   f"The lines cross at about {fmt_pos(hidden)}. The angle between them is about {abs(round(tb2 - tb1))}°; a cut under 30° would give a poor fix."],
        "assumptions": [f"Variation in {EXERCISE_YEAR} is {VAR_TXT}. Compass bearings are rounded to the nearest degree."],
        "review_status": "needs_expert_review"})

    # 9 height of tide on a falling tide
    h10 = heights[2]
    ex.append({
        "id": f"{CHART_ID}.tide-height-falling", "tickets": TICKETS, "kind": "tide-height", "difficulty": "medium",
        "prompt": "High water is at 08:00, height 4.4 m. Low water is at 14:00, height 0.8 m. Use the rule of twelfths to find the height of tide at 10:00.",
        "givens": {"high_water": hw, "low_water": lw, "query_time": "10:00"},
        "answers": [{"label": "Height of tide at 10:00", "kind": "height", "value": round(h10, 1), "tolerance": 0.1, "unit": "metres"}],
        "method": ["Range = 4.4 − 0.8 = 3.6 m. One twelfth is 0.3 m.",
                   "On a falling tide the water drops 1, 2, 3, 3, 2, 1 twelfths in the six hours after high water.",
                   "10:00 is two hours after high water: 1 + 2 = 3 twelfths have gone, 3 × 0.3 = 0.9 m.",
                   f"Height = 4.4 − 0.9 = {h10:.1f} m."],
        "assumptions": ["The rule of twelfths assumes a regular six-hour tide. These tide figures are invented for the exercise."],
        "review_status": "needs_expert_review"})

    # 10 under-keel clearance near Kelp Bank at that height of tide
    cand = [s for s in chart["soundings"] if 5.0 <= s["depth_m"] <= 10.0]
    kx, ky = KELP_BANK
    snd = min(cand, key=lambda s: math.hypot(F.xy(s["position"])[0] - kx, F.xy(s["position"])[1] - ky))
    draught = 2.4
    depth_now = snd["depth_m"] + h10
    ex.append({
        "id": f"{CHART_ID}.under-keel-clearance", "tickets": TICKETS, "kind": "under-keel-clearance", "difficulty": "medium",
        "prompt": f"At 10:00 a vessel drawing 2.4 m passes the sounding of {snd['depth_m']:g} m at {fmt_pos(snd['position'])}. The height of tide is {h10:.1f} m. How much water is there, and what is the clearance under her keel?",
        "givens": {"start_position": snd["position"], "height_of_tide_m": round(h10, 1), "draught_m": draught},
        "answers": [{"label": "Depth of water", "kind": "height", "value": round(depth_now, 1), "tolerance": 0.1, "unit": "metres"},
                    {"label": "Under-keel clearance", "kind": "height", "value": round(depth_now - draught, 1), "tolerance": 0.1, "unit": "metres"}],
        "method": ["Depth of water = charted depth + height of tide, because soundings are below chart datum.",
                   f"{snd['depth_m']:g} + {h10:.1f} = {depth_now:.1f} m.",
                   f"Clearance = depth − draught = {depth_now:.1f} − 2.4 = {depth_now - draught:.1f} m."],
        "review_status": "needs_expert_review"})

    # 11 latest time over Kelp Bank on the falling tide
    need = round(2.4 + 0.6 - 1.8, 2)  # draught + margin - charted depth
    k = next(i for i in range(6) if heights[i + 1] <= need)
    t_hour = 8 + k + (heights[k] - need) / (heights[k] - heights[k + 1])
    t_min = round(t_hour * 60)
    hourly = ", ".join(f"{8 + i:02d}:00 {h:.2f}".rstrip("0").rstrip(".") + " m" for i, h in enumerate(heights))
    ex.append({
        "id": f"{CHART_ID}.window-over-kelp-bank", "tickets": TICKETS, "kind": "passage-window", "difficulty": "hard",
        "prompt": "Kelp Bank has 1.8 m over it at chart datum. A vessel drawing 2.4 m wants at least 0.6 m under her keel crossing it. High water is at 08:00, height 4.4 m; low water is at 14:00, height 0.8 m. What height of tide does she need, and what is the latest time on the falling tide that she can cross?",
        "givens": {"high_water": hw, "low_water": lw, "draught_m": 2.4, "margin_m": 0.6},
        "answers": [{"label": "Height of tide needed", "kind": "height", "value": round(need, 1), "tolerance": 0.05, "unit": "metres"},
                    {"label": "Latest time, as minutes after midnight on the 24-hour clock", "kind": "time", "value": t_min, "tolerance": 10, "unit": "minutes after midnight"}],
        "method": ["Water needed over the bank = draught + clearance = 2.4 + 0.6 = 3.0 m.",
                   f"The bank already has 1.8 m at datum, so the tide must be at least 3.0 − 1.8 = {need:.1f} m.",
                   f"Work the falling tide hour by hour by the rule of twelfths: {hourly}.",
                   f"{need:.1f} m falls between {8 + k:02d}:00 and {9 + k:02d}:00, about {round((t_hour - 8 - k) * 60)} minutes after {8 + k:02d}:00.",
                   f"So she must be across by about {hhmm(t_min)}. After that the tide is too low."],
        "assumptions": ["Tide figures are invented for the exercise. Treat the fall within each hour as steady."],
        "review_status": "needs_expert_review"})
    return {"chart_id": CHART_ID, "exercises": ex}


# ---------- drawing ----------
S = 140  # px per nm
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
    bands = [(0, 2, "#8fc1da"), (2, 5, "#acd2e5"), (5, 10, "#c9e3f0"), (10, 46, "#eef7fb")]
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
    s += text(cx, cy - 6, "VAR 18°20′E", 13, fill="#9b2c6a", weight="bold") + text(cx, cy + 10, "2018", 12, fill="#9b2c6a") + text(cx, cy + 25, "decr. 6′/yr", 11, fill="#9b2c6a")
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
         '<title id="t">Kestrel Narrows, a fictional training chart</title>',
         '<desc id="d">A made-up chart of a narrow channel between a mainland shore to the north and Long Island to the south, with Tern Islet, Bell Rock that dries, Kelp Bank, three lights and a safe-water buoy. Fictional, not for navigation.</desc>',
         f'<rect width="{CANVAS_W}" height="{CANVAS_H}" fill="#ffffff"/>',
         f'<clipPath id="c"><rect x="{X0}" y="{Y0}" width="{W_PX}" height="{H_PX}"/></clipPath><g clip-path="url(#c)">']
    o += band_paths(depth, xs, ys)
    for n, (k, ring) in RINGS.items():
        o.append(f'<path d="{poly_path(ring)}" fill="#f1e3b3" stroke="#6b5b2a" stroke-width="2"/>')
    for n, (lx, ly) in {"NORTH SHORE": (1.6, 5.3), "Long Island": (4.2, 2.1)}.items():
        x, y = px(lx, ly)
        o.append(text(x, y, n, 17 if n.isupper() else 15, fill="#6b5b2a", weight="bold" if n.isupper() else "normal", style="italic"))
    x, y = px(5.9, 4.3)
    o.append(text(x, y, "Tern Islet", 12, anchor="start", fill="#6b5b2a", style="italic"))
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
        if a["kind"] == "light":
            o.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="4" fill="{INK}"/><path d="M{x} {y} l-9 -22 a30 30 0 0 1 22 0 z" fill="#c2399a" stroke="#c2399a" stroke-width="1" opacity="0.85"/>')
            o.append(text(x + 16, y - 6, a["name"], 14, anchor="start", weight="bold"))
            o.append(text(x + 16, y + 11, f"{a['characteristic']} {a['height_m']}m {a['range_nm']}M", 13, anchor="start", fill="#9b2c6a"))
        else:
            o.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="9" fill="#ffffff" stroke="#c0392b" stroke-width="3"/><path d="M{x-4} {y-8} v16 M{x+4} {y-8} v16" stroke="#c0392b" stroke-width="3"/>')
            o.append(text(x + 16, y - 2, a["name"], 14, anchor="start", weight="bold"))
            o.append(text(x + 16, y + 14, a["characteristic"], 13, anchor="start", fill="#9b2c6a"))
    for r_ in chart["compass_roses"]:
        x, y = ppos(r_["position"])
        o.append(rose(x, y, 0.42 * S, 18 + 20 / 60))
    o.append("</g>")
    o.append(scale_frame())
    rx = X0 + W_PX + 120
    o.append(text(rx, Y0 + 18, "KESTREL NARROWS", 26, anchor="start", weight="bold"))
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
    short = ["Light: Fl flashing, Fl(3) group of three, Iso equal light and dark; then period, height (m), range (M)",
             "Buoy, safe water (red and white stripes)", "Rock that dries; underlined number is height above datum (m)",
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
