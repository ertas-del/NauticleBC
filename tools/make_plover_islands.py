#!/usr/bin/env python3
"""Generate the Plover Islands synthetic chart, its exercises and its drawing from one set of numbers.

Writes content/charts/plover-islands.{chart.json,exercises.json,svg}. Run tools/render_figures.py afterwards for the PNG.
The place is fictional and sits in open ocean where no real land exists. Every answer is computed from the stored chart
data, so the chart, the questions and the answer key cannot disagree. Re-run after changing anything here.

The fourth training chart: pilotage between islands. It practises a leading line, a three-bearing fix, distance off by
vertical sextant angle, the four-point bearing, a "not less than" clearing bearing, holding a leading line against a
cross current, and the rule of twelfths between whole hours.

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
CHART_ID = "plover-islands"
VARIATION = {"degrees": 21, "minutes": 10, "direction": "E", "year": 2022, "annual_change_minutes": -3.0}
EXERCISE_YEAR = 2026
VAR_E = 21 + 10 / 60 - (3 / 60) * (EXERCISE_YEAR - 2022)  # 20°58′E
VAR_TXT = "20°58′E"
TICKETS = ["master-limited-60gt", "fishing-master-4", "master-150gt-domestic"]

F = Frame(lat0=39.0, lon0=-144.0, width_nm=8.0, height_nm=7.0)

# ---- the place (nm from the south-west corner) ----
WEST_ISLAND = [(0.9, 3.6), (1.5, 3.2), (2.3, 3.3), (2.8, 3.9), (2.7, 4.8), (2.1, 5.3), (1.3, 5.1), (0.8, 4.5)]
MIDDLE_ISLAND = [(3.7, 4.0), (4.4, 3.6), (5.3, 3.8), (5.7, 4.5), (5.4, 5.3), (4.6, 5.6), (3.9, 5.2), (3.6, 4.6)]
EAST_ISLAND = [(6.6, 1.6), (7.3, 1.4), (8.0, 1.6), (8.0, 3.2), (7.4, 3.4), (6.8, 2.9), (6.4, 2.2)]
BEACON_ISLET = [(2.75, 5.95), (3.0, 5.85), (3.35, 5.95), (3.4, 6.3), (3.1, 6.5), (2.8, 6.35)]
RINGS = {"West Island": ("island", WEST_ISLAND), "Middle Island": ("island", MIDDLE_ISLAND),
         "East Island": ("island", EAST_ISLAND), "Beacon Islet": ("island", BEACON_ISLET)}

# The leading line through Middle Passage: through the middle of the passage and the front mark.
MID_PASSAGE = (3.25, 4.0)
FRONT = (3.05, 5.95)
_dx, _dy = FRONT[0] - MID_PASSAGE[0], FRONT[1] - MID_PASSAGE[1]
REAR = (MID_PASSAGE[0] + _dx * 1.154, MID_PASSAGE[1] + _dy * 1.154)

GREY_ROCK = (2.9, 2.3)
BRANT_SHOAL = (4.1, 2.9)
ROSES = [(1.0, 1.2), (6.6, 5.7)]

AIDS = [
    ("west-island-light", "West Island Light", "light", (1.0, 3.65), "Fl W 3s", "white", 42, 12, None),
    ("middle-island-light", "Middle Island Light", "light", (5.6, 4.5), "Fl(2) W 8s", "white", 25, 10, None),
    ("east-island-light", "East Island Light", "light", (6.55, 1.75), "LFl W 10s", "white", 20, 9, None),
    ("front-range", "Front Range", "range-mark", FRONT, "Q W", "white", 8, 5, "Front leading light for Middle Passage."),
    ("rear-range", "Rear Range", "range-mark", REAR, "Iso W 4s", "white", 21, 6, "Rear leading light for Middle Passage."),
]


def depth_field(xs, ys):
    inside, dist, gx, gy = land_mask_and_distance([r for _, r in RINGS.values()], xs, ys)
    d = 2.5 + 34.0 * (1 - np.exp(-dist / 0.8))
    d -= 26.0 * np.exp(-((gx - GREY_ROCK[0]) ** 2 + (gy - GREY_ROCK[1]) ** 2) / 0.02)
    d -= 22.0 * np.exp(-((gx - BRANT_SHOAL[0]) ** 2 + (gy - BRANT_SHOAL[1]) ** 2) / 0.04)
    d = np.clip(d, 0.4, 50)
    return np.where(inside, 0.0, d), inside, gx, gy


def keep_clear(px, py):
    if any(math.hypot(px - rx, py - ry) < 0.75 for rx, ry in ROSES):
        return True
    if any(math.hypot(px - hx, py - hy) < 0.4 for hx, hy in (GREY_ROCK, BRANT_SHOAL)):
        return True
    for a in AIDS:
        ax, ay = a[3]
        if ax - 0.15 <= px <= ax + 1.5 and ay - 0.3 <= py <= ay + 0.25:
            return True
    # Keep the leading line and the labels along it clear.
    lx = MID_PASSAGE[0] + (FRONT[0] - MID_PASSAGE[0]) * (py - MID_PASSAGE[1]) / (FRONT[1] - MID_PASSAGE[1])
    if py < FRONT[1] and abs(px - lx) < 0.3:
        return True
    return False


def build_chart():
    xs = np.arange(0, F.w + 0.0001, 0.05)
    ys = np.arange(0, F.h + 0.0001, 0.05)
    depth, inside, gx, gy = depth_field(xs, ys)
    rng = np.random.default_rng(31)
    soundings = []
    for y in np.arange(0.3, F.h - 0.2, 0.43):
        for x in np.arange(0.3, F.w - 0.2, 0.43):
            px, py = float(x + rng.uniform(-0.1, 0.1)), float(y + rng.uniform(-0.1, 0.1))
            i, j = int(round(py / 0.05)), int(round(px / 0.05))
            if inside[i, j] or depth[i, j] < 0.6 or keep_clear(px, py):
                continue
            d = float(depth[i, j])
            soundings.append({"position": F.pos(px, py), "depth_m": round(d, 1) if d < 21 else float(int(round(d)))})
    hazards = [
        {"id": "grey-rock", "kind": "rock", "name": "Grey Rock", "position": F.pos(*GREY_ROCK), "depth_m": 1.2},
        {"id": "brant-shoal", "kind": "shoal", "name": "Brant Shoal", "position": F.pos(*BRANT_SHOAL), "depth_m": 2.6},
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
        "title": "Plover Islands",
        "fictional": True,
        "area_note": "The Plover Islands are an invented group of islands with a passage marked by leading lights, in open ocean where no land exists. They are made only for pilotage practice, and must never be used for navigation.",
        "module": "chartwork",
        "datum": {"description": "Soundings are in metres below chart datum, the lowest normal tide level in this fictional area. Drying heights are above chart datum.", "depth_unit": "metres"},
        "extent": F.extent(),
        "scale_ratio": 25000,
        "variation": VARIATION,
        "compass_roses": [{"id": "rose-south", "position": F.pos(*ROSES[0])}, {"id": "rose-north", "position": F.pos(*ROSES[1])}],
        "land": [{"name": n, "kind": k, "ring": [F.pos(*p) for p in r]} for n, (k, r) in RINGS.items()],
        "soundings": soundings,
        "hazards": hazards,
        "aids": aids,
        "legend": [
            {"symbol": "light", "meaning": "Light. Fl = flashing, Fl(2) = group of two, LFl = long flash, Q = quick flashing, Iso = equal light and dark; then the period in seconds, height in metres and range in nautical miles."},
            {"symbol": "range mark", "meaning": "Leading lights. When the front and rear lights are in line you are on the leading line."},
            {"symbol": "cross in a ring", "meaning": "Rock awash or below the surface. The number is the least depth over it, in metres."},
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


def segment_clear(a, b, margin=0.25, hazard_margin=0.4, steps=40):
    pts = [(a[0] + (b[0] - a[0]) * t / steps, a[1] + (b[1] - a[1]) * t / steps) for t in range(steps + 1)]
    return clear_of_land(pts, margin) and all(
        math.hypot(x - hx, y - hy) >= hazard_margin for x, y in pts for hx, hy in (GREY_ROCK, BRANT_SHOAL))


def build_exercises(chart):
    ex = []
    west = pos_of(chart, "west-island-light")
    middle = pos_of(chart, "middle-island-light")
    east = pos_of(chart, "east-island-light")
    front, rear = pos_of(chart, "front-range"), pos_of(chart, "rear-range")
    line_start = (MID_PASSAGE[0] - (FRONT[0] - MID_PASSAGE[0]) * 3.3 / (FRONT[1] - MID_PASSAGE[1]), MID_PASSAGE[1] - 3.3)
    assert segment_clear(line_start, MID_PASSAGE, 0.3, 0.45), "leading line too close to danger"
    assert segment_clear(MID_PASSAGE, (FRONT[0] + 0.05, FRONT[1] - 0.5), 0.3, 0.45)

    # 1 read a position
    ex.append({
        "id": f"{CHART_ID}.read-east-island-light", "tickets": TICKETS, "kind": "read-position", "difficulty": "easy",
        "prompt": "Read the latitude and longitude of East Island Light from the chart scales.",
        "givens": {},
        "answers": [{"label": "Position of East Island Light", "kind": "position", "value": east, "tolerance": 0.1, "unit": "nautical miles"}],
        "method": ["Run a faint line from the light to the side scale for the latitude, and to the top or bottom scale for the longitude.",
                   f"The light is at {fmt_pos(east)}."],
        "review_status": "needs_expert_review"})

    # 2 the leading line
    lead = F.bearing_true(front, rear)
    lead_m = rot360(lead - VAR_E)
    ex.append({
        "id": f"{CHART_ID}.leading-line", "tickets": TICKETS, "kind": "course-distance", "difficulty": "easy",
        "prompt": f"Middle Passage is entered from the south on the leading lights. Measure the true bearing of the leading line (the Front and Rear Range in line), then give it as a magnetic bearing for a hand-bearing compass. The year is {EXERCISE_YEAR}.",
        "givens": {},
        "answers": [{"label": "True bearing of the leading line", "kind": "bearing", "value": round(lead), "tolerance": 1, "unit": "degrees true"},
                    {"label": "Magnetic bearing (degrees)", "kind": "number", "value": round(lead_m), "tolerance": 1, "unit": "degrees magnetic"}],
        "method": ["Draw a line from a point south of the passage through the Front Range and on to the Rear Range. Read its bearing on the true ring.",
                   f"The leading line is about {round(lead):03d}° true.",
                   f"Update the variation: 21°10′E in 2022, decreasing 3′ a year, gives {VAR_TXT} in {EXERCISE_YEAR}.",
                   f"True to magnetic: East is least, so subtract. {lead:.1f}° − {VAR_TXT[:-1]} ≈ {round(lead_m):03d}° magnetic.",
                   "Steering in, keep the two lights one above the other. If the rear light opens to the right of the front, you have strayed to the right of the line: come back to the left until they close up. The reverse if it opens to the left."],
        "assumptions": [f"Variation in {EXERCISE_YEAR} is {VAR_TXT}."],
        "review_status": "needs_expert_review"})

    # 3 three-bearing fix
    hid = (4.5, 1.8)
    assert clear_of_land([hid], 0.5)
    hp = F.pos(*hid)
    bw, bm, be = (round(F.bearing_true(hp, m)) for m in (west, middle, east))
    ex.append({
        "id": f"{CHART_ID}.three-bearing-fix", "tickets": TICKETS, "kind": "cross-bearing-fix", "difficulty": "medium",
        "prompt": f"South of the islands a vessel takes three bearings in quick succession: West Island Light {bw:03d}° true, Middle Island Light {bm:03d}° true and East Island Light {be:03d}° true. Plot the fix.",
        "givens": {"bearings": [{"mark_id": "west-island-light", "bearing_true": bw},
                                {"mark_id": "middle-island-light", "bearing_true": bm},
                                {"mark_id": "east-island-light", "bearing_true": be}]},
        "answers": [{"label": "Position of the vessel", "kind": "position", "value": hp, "tolerance": 0.15, "unit": "nautical miles"}],
        "method": ["Draw all three position lines, each through its light and back towards the vessel.",
                   "Three lines rarely meet at one point. They usually make a small triangle, the cocked hat.",
                   "A small cocked hat means good bearings; take the fix in its middle, or at the corner nearest danger if you are close to a hazard.",
                   "A large cocked hat means a mistake: a wrong light, a misread bearing or a compass error. Take the bearings again.",
                   f"Here the lines meet at about {fmt_pos(hp)}, with a very small cocked hat."],
        "assumptions": ["Bearings are true and rounded to the nearest degree. Taking them quickly, the run between them is ignored."],
        "review_status": "needs_expert_review"})

    # 4 distance off by vertical sextant angle, with a bearing for a fix
    v4 = (0.3, 2.2)
    wxy = F.xy(west)
    d_true = math.hypot(wxy[0] - v4[0], wxy[1] - v4[1])
    h = 42.0
    alpha_min = round(math.degrees(math.atan(h / (1852 * d_true))) * 60, 1)
    d4 = h / (1852 * math.tan(math.radians(alpha_min / 60)))
    brg4 = round(F.bearing_true(F.pos(*v4), west))
    back = math.radians(brg4 + 180)
    p4 = F.pos(wxy[0] + d4 * math.sin(back), wxy[1] + d4 * math.cos(back))
    assert clear_of_land([F.xy(p4)], 0.4)
    ex.append({
        "id": f"{CHART_ID}.vertical-sextant-angle", "tickets": TICKETS, "kind": "distance-off", "difficulty": "hard",
        "prompt": f"West Island Light is charted 42 m high. A vessel measures its vertical sextant angle as 0°{alpha_min:.1f}′ (index error already applied) and its bearing as {brg4:03d}° true. How far off the light is she, and where is she?",
        "givens": {},
        "answers": [{"label": "Distance off the light (nautical miles)", "kind": "number", "value": round(d4, 2), "tolerance": 0.05, "unit": "nautical miles"},
                    {"label": "Position of the vessel", "kind": "position", "value": p4, "tolerance": 0.12, "unit": "nautical miles"}],
        "method": ["The light's height and the angle it makes above the shoreline give the distance: distance = height ÷ tan(angle).",
                   f"Angle = {alpha_min:.1f}′ = {alpha_min / 60:.4f}°. tan of that is {math.tan(math.radians(alpha_min / 60)):.5f}.",
                   f"Distance = 42 m ÷ {math.tan(math.radians(alpha_min / 60)):.5f} = {h / math.tan(math.radians(alpha_min / 60)):.0f} m, and ÷ 1852 m to the mile = {d4:.2f} nautical miles.",
                   f"From the light, lay off the reciprocal of the bearing, {rot360(brg4 + 180):03.0f}°, for {d4:.2f} miles. That point is the fix: a bearing and a distance from the same mark.",
                   f"She is about {fmt_pos(p4)}."],
        "assumptions": ["Treat the charted height as the height above the water at the time. In practice correct for the height of tide, and check the light's height datum on your chart.",
                        "The shoreline under the light is nearer than the horizon, so the angle is measured to the shoreline."],
        "review_status": "needs_expert_review"})

    # 5 four-point bearing
    mxy = F.xy(middle)
    x5, abeam = mxy[0] + 0.8, 0.8
    y45 = mxy[1] - abeam
    assert segment_clear((x5, y45 - 0.2), (x5, mxy[1] + 0.2), 0.35, 0.4)
    mins5 = abeam / 6 * 60
    t5a = 16 * 60 + 12
    t5b = t5a + round(mins5)
    ex.append({
        "id": f"{CHART_ID}.four-point-bearing", "tickets": TICKETS, "kind": "distance-off", "difficulty": "medium",
        "prompt": f"East of Middle Island a vessel steers 000° true at 6 knots with no current. At {hhmm(t5a)} Middle Island Light is 45° on the port bow. At {hhmm(t5b)} it is abeam to port. How far off the light is she when it is abeam?",
        "givens": {"course_true": 0, "speed_kn": 6,
                   "bearings": [{"mark_id": "middle-island-light", "bearing_true": 315, "time": hhmm(t5a)},
                                {"mark_id": "middle-island-light", "bearing_true": 270, "time": hhmm(t5b)}]},
        "answers": [{"label": "Distance off when abeam (nautical miles)", "kind": "number", "value": round(abeam, 1), "tolerance": 0.1, "unit": "nautical miles"}],
        "method": ["The four-point bearing is a special case of doubling the angle on the bow: 45° doubles to 90°, abeam.",
                   "The triangle has a right angle and two 45° angles, so the distance off when abeam equals the distance run.",
                   f"Run = 6 knots × {round(mins5)} minutes = {abeam:.1f} nautical miles, so she passes {abeam:.1f} miles off the light.",
                   "It tells you the passing distance only once you are abeam. To know it sooner, use 22½° and 45°, or 30° and 60°."],
        "assumptions": ["No current and no leeway."],
        "review_status": "needs_expert_review"})

    # 6 clearing bearing, not less than
    margin_pt = (BRANT_SHOAL[0] - 0.3, BRANT_SHOAL[1])
    clr = F.bearing_true(F.pos(*margin_pt), middle)
    on_line_x = MID_PASSAGE[0] - (FRONT[0] - MID_PASSAGE[0]) * (MID_PASSAGE[1] - BRANT_SHOAL[1]) / (FRONT[1] - MID_PASSAGE[1])
    safe = F.bearing_true(F.pos(on_line_x, BRANT_SHOAL[1]), middle)
    assert safe > clr, "safe side should show a larger bearing"
    ex.append({
        "id": f"{CHART_ID}.clearing-bearing-nlt", "tickets": TICKETS, "kind": "clearing-bearing", "difficulty": "medium",
        "prompt": "Approaching Middle Passage from the south, you want to keep at least 0.3 nautical miles west of Brant Shoal. Using Middle Island Light, find the clearing bearing and decide whether the light must bear not more than or not less than it.",
        "givens": {},
        "answers": [{"label": "Clearing bearing on Middle Island Light", "kind": "bearing", "value": round(clr), "tolerance": 2, "unit": "degrees true"}],
        "method": ["Mark a point 0.3 nautical miles west of Brant Shoal.",
                   "Draw a line from that point to Middle Island Light and read its bearing on the true ring.",
                   f"The clearing bearing is about {round(clr):03d}° true. Hatch the side towards the shoal.",
                   f"On the safe side, west of the line, the light bears more (about {round(safe):03d}° from the leading line abreast the shoal). So the light must bear not less than {round(clr):03d}° true.",
                   "Compare the Coastal Leg chart: there the danger was to port and the bearing was 'not more than'. Which one it is depends on which side the danger lies and where the mark is, so always check by looking at the chart."],
        "review_status": "needs_expert_review"})

    # 7 holding the leading line against a cross current
    start = F.pos(*line_start)
    track = F.bearing_true(start, front)
    set7, rate7, v7 = 80.0, 1.2, 6.0
    tr = math.radians(track)
    c = (rate7 * math.sin(math.radians(set7)), rate7 * math.cos(math.radians(set7)))
    c_along = c[0] * math.sin(tr) + c[1] * math.cos(tr)
    c_cross = c[0] * math.cos(tr) - c[1] * math.sin(tr)  # positive pushes to the right of the track
    ang = math.degrees(math.asin(c_cross / v7))
    cts = rot360(track - ang)
    smg = v7 * math.cos(math.radians(ang)) + c_along
    ex.append({
        "id": f"{CHART_ID}.hold-the-leading-line", "tickets": TICKETS, "kind": "current-effect", "difficulty": "hard",
        "prompt": f"A vessel on the leading line south of Middle Passage, at {fmt_pos(start)}, makes 6 knots through the water. A cross current sets 080° true at 1.2 knots. What true course must she steer to stay on the leading line, and what is her speed made good?",
        "givens": {"start_position": start, "speed_kn": v7, "current": {"set_true": set7, "rate_kn": rate7}},
        "answers": [{"label": "Course to steer", "kind": "bearing", "value": round(cts), "tolerance": 2, "unit": "degrees true"},
                    {"label": "Speed made good (knots)", "kind": "number", "value": round(smg, 1), "tolerance": 0.2, "unit": "knots"}],
        "method": [f"The track to make good is the leading line, {round(track):03d}° true.",
                   "From the start, lay off one hour of current: 080° true, 1.2 miles.",
                   "From the end of the current line, swing 6 miles (one hour at her speed) to cut the leading line.",
                   f"The line from the end of the current to that cut is the course to steer: about {round(cts):03d}° true, into the current.",
                   f"The start to the cut is the speed made good, about {smg:.1f} knots.",
                   "On the water you would simply steer to keep the leading lights in line, and the heading that does it shows you the allowance. The chart work tells you what to expect."],
        "assumptions": ["The current is steady and the same along the line. No leeway."],
        "review_status": "needs_expert_review"})

    # 8 rule of twelfths between whole hours
    lw, hw = 0.7, 4.7
    rise = [1, 2, 3, 3, 2, 1]
    q = lw + (hw - lw) * (1 + 2 + 1.5) / 12
    ex.append({
        "id": f"{CHART_ID}.tide-height-half-hour", "tickets": TICKETS, "kind": "tide-height", "difficulty": "medium",
        "prompt": "Low water is at 11:00, height 0.7 m. High water is at 17:00, height 4.7 m. Use the rule of twelfths to find the height of tide at 13:30.",
        "givens": {"low_water": {"time": "11:00", "height_m": lw}, "high_water": {"time": "17:00", "height_m": hw}, "query_time": "13:30"},
        "answers": [{"label": "Height of tide at 13:30", "kind": "height", "value": round(q, 1), "tolerance": 0.1, "unit": "metres"}],
        "method": ["Range = 4.7 − 0.7 = 4.0 m, so one twelfth is about 0.33 m.",
                   "In the first two hours the tide rises 1 + 2 = 3 twelfths. The third hour brings 3 twelfths; half of it is 1½.",
                   "Twelfths by 13:30: 1 + 2 + 1½ = 4½. That is 4.5 × 4.0 ÷ 12 = 1.5 m.",
                   f"Height = 0.7 + 1.5 = {q:.1f} m."],
        "assumptions": ["The rule of twelfths assumes a regular six-hour tide. Within an hour, treat the rise as steady. The tide figures are invented."],
        "review_status": "needs_expert_review"})
    return {"chart_id": CHART_ID, "exercises": ex}


# ---------- drawing ----------
S = 130  # px per nm
X0, Y0 = 90, 90
W_PX, H_PX = int(F.w * S), int(F.h * S)
CANVAS_W, CANVAS_H = X0 + W_PX + 400, Y0 + H_PX + 110
INK = "#1b2a41"


# The leading line as drawn: from the southern start to the rear mark, labelled with its true bearing.
LINE_START_DRAW = (MID_PASSAGE[0] - (FRONT[0] - MID_PASSAGE[0]) * 3.3 / (FRONT[1] - MID_PASSAGE[1]), MID_PASSAGE[1] - 3.3)
LEAD_DEG = math.degrees(math.atan2(REAR[0] - FRONT[0], REAR[1] - FRONT[1])) % 360
LEAD_TXT = f"Leading lights {round(LEAD_DEG):03d}°"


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
    bands = [(0, 2, "#8fc1da"), (2, 5, "#acd2e5"), (5, 10, "#c9e3f0"), (10, 51, "#eef7fb")]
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
    s += text(cx, cy - 6, "VAR 21°10′E", 13, fill="#9b2c6a", weight="bold") + text(cx, cy + 10, "2022", 12, fill="#9b2c6a") + text(cx, cy + 25, "decr. 3′/yr", 11, fill="#9b2c6a")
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
         '<title id="t">Plover Islands, a fictional training chart</title>',
         '<desc id="d">A made-up chart of three islands and an islet, with Middle Passage marked by leading lights, Grey Rock, Brant Shoal and three island lights. Fictional, not for navigation.</desc>',
         f'<rect width="{CANVAS_W}" height="{CANVAS_H}" fill="#ffffff"/>',
         f'<clipPath id="c"><rect x="{X0}" y="{Y0}" width="{W_PX}" height="{H_PX}"/></clipPath><g clip-path="url(#c)">']
    o += band_paths(depth, xs, ys)
    for n, (k, ring) in RINGS.items():
        o.append(f'<path d="{poly_path(ring)}" fill="#f1e3b3" stroke="#6b5b2a" stroke-width="2"/>')
    for n, (lx, ly, size) in {"West Island": (1.8, 4.3, 15), "Middle Island": (4.6, 4.7, 15), "East Island": (7.4, 2.4, 15),
                               "Beacon Islet": (3.55, 6.55, 12)}.items():
        x, y = px(lx, ly)
        o.append(text(x, y, n, size, fill="#6b5b2a", style="italic", anchor="start" if n == "Beacon Islet" else "middle"))
    fx, fy = px(*LINE_START_DRAW)
    rx_, ry_ = px(*REAR)
    o.append(f'<line x1="{fx:.1f}" y1="{fy:.1f}" x2="{rx_:.1f}" y2="{ry_:.1f}" stroke="{INK}" stroke-width="1.4"/>')

    def along(y_nm, side, label, colour):
        """A label written along the leading line, on the left (-1) or right (+1) of it."""
        x_nm = MID_PASSAGE[0] + (FRONT[0] - MID_PASSAGE[0]) * (y_nm - MID_PASSAGE[1]) / (FRONT[1] - MID_PASSAGE[1])
        tx, ty = px(x_nm + side * 0.1, y_nm)
        o.append(text(tx, ty, label, 12, anchor="middle", fill=colour, style="italic",
                      extra=f'transform="rotate({LEAD_DEG - 450:.1f} {tx:.1f} {ty:.1f})"'))

    along(1.7, -1, LEAD_TXT, INK)
    along(4.05, 1, "Middle Passage", "#27506b")
    for s_ in chart["soundings"]:
        x, y = ppos(s_["position"])
        o.append(text(x, y + 4, f"{s_['depth_m']:g}", 13, fill="#27506b", style="italic"))
    for h in chart["hazards"]:
        x, y = ppos(h["position"])
        if h["kind"] == "drying-rock":
            o.append(f'<path d="M{x-8} {y} h16 M{x} {y-8} v16 M{x-6} {y-6} l12 12 M{x+6} {y-6} l-12 12" stroke="{INK}" stroke-width="1.6"/>')
            o.append(text(x + 24, y - 6, f"{h['drying_height_m']:g}", 14, fill=INK, style="italic", extra='text-decoration="underline"'))
            o.append(text(x, y + 26, h["name"], 13, style="italic"))
        elif h["kind"] == "rock":
            o.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="16" fill="none" stroke="#27506b" stroke-width="1.6" stroke-dasharray="2 3"/><path d="M{x-6} {y} h12 M{x} {y-6} v12" stroke="{INK}" stroke-width="1.6"/>')
            o.append(text(x + 20, y + 16, f"{h['depth_m']:g}", 14, anchor="start", fill="#27506b", style="italic"))
            o.append(text(x, y + 36, h["name"], 13, style="italic"))
        else:
            o.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="30" fill="none" stroke="#27506b" stroke-width="1.6" stroke-dasharray="2 4"/>')
            o.append(text(x, y + 4, f"{h['depth_m']:g}", 14, fill="#27506b", style="italic"))
            o.append(text(x, y + 48, h["name"], 13, style="italic"))
    for a in chart["aids"]:
        x, y = ppos(a["position"])
        if a["kind"] in ("light", "range-mark"):
            o.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="4" fill="{INK}"/><path d="M{x} {y} l-9 -22 a30 30 0 0 1 22 0 z" fill="#c2399a" stroke="#c2399a" stroke-width="1" opacity="0.85"/>')
            o.append(text(x + 16, y - 6, a["name"], 14, anchor="start", weight="bold"))
            o.append(text(x + 16, y + 11, f"{a['characteristic']} {a['height_m']}m {a['range_nm']}M", 13, anchor="start", fill="#9b2c6a"))
        else:
            o.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="9" fill="#ffffff" stroke="#c0392b" stroke-width="3"/><path d="M{x-4} {y-8} v16 M{x+4} {y-8} v16" stroke="#c0392b" stroke-width="3"/>')
            o.append(text(x + 16, y - 2, a["name"], 14, anchor="start", weight="bold"))
            o.append(text(x + 16, y + 14, a["characteristic"], 13, anchor="start", fill="#9b2c6a"))
    for r_ in chart["compass_roses"]:
        x, y = ppos(r_["position"])
        o.append(rose(x, y, 0.45 * S, 21 + 10 / 60))
    o.append("</g>")
    o.append(scale_frame())
    rx = X0 + W_PX + 120
    o.append(text(rx, Y0 + 18, "PLOVER ISLANDS", 26, anchor="start", weight="bold"))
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
    short = ["Light: Fl flashing, Fl(2) group of two, LFl long flash, Q quick, Iso equal light and dark; then period, height (m), range (M)",
             "Leading line: front and rear lights in line", "Rock below the surface; number is least depth (m)",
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
