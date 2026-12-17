"""The knots guide drawings: one function per knot, each returning (title, [(caption, Panel), ...]).

Coordinates are in panel pixels; z on each point says which strand is on top where ropes cross (see rope.py).
Build with: python3 tools/knots/build.py   (writes content/figures/knot-<id>.svg; then tools/render_figures.py)
"""
from __future__ import annotations

import math

import numpy as np

from rope import Panel, Rope, post

W = 640


def rope(pts, **k):
    k.setdefault("end_start", "none")
    k.setdefault("width", 15)
    return Rope(pts, **k)


def flip(pts):
    """The same rope seen from the other side: every over becomes an under."""
    return [(x, y, -z) for x, y, z in pts]


# --- Figure of eight ---------------------------------------------------------------------------------------------
def figure_of_eight():
    H = 260
    a = [(30, 170, 0), (200, 170, 0), (300, 165, 0), (360, 120, 0), (330, 60, 0), (260, 60, 0), (225, 110, 1), (215, 170, 2), (210, 230, 1)]
    b = [(205, 225, 1), (160, 240, 0), (120, 200, -1), (115, 170, -2), (120, 130, -1), (150, 110, 0)]
    c = [(160, 105, 1), (250, 100, 2), (290, 130, 0), (320, 190, -2), (330, 240, -1)]
    s1 = Panel(W, H); s1.add(rope(a[:-1] + [(210, 230, 1)])); s1.label(40, 150, "standing part"); s1.label(225, 252, "end")
    s1.arrow([(205, 236), (160, 246), (118, 210)])
    s2 = Panel(W, H); s2.add(rope(a[:-1] + b)); s2.arrow([(170, 100), (230, 95), (285, 125), (312, 180)])
    s3 = Panel(W, H); s3.add(rope(a[:-1] + b + c))
    # Pulled snug: the same path drawn tighter round the middle.
    cx, cy = 230, 165
    tight = [(cx + (x - cx) * 0.72, cy + (y - cy) * 0.72, z) for x, y, z in a[1:-1] + b + c[:-1]]
    s4 = Panel(W, H); s4.add(rope([(30, 170, 0)] + tight + [(330, 250, -1)]))
    return "Figure of eight", [
        ("Make a loop: end over the standing part", s1),
        ("Take the end round behind the standing part", s2),
        ("Then down through the loop from the front", s3),
        ("Pull both parts: it should look like an 8", s4),
    ]


# --- Bowline -----------------------------------------------------------------------------------------------------
# The small loop sits to the right of the standing part, crossing at X (300, 130) with the eye side on top. The eye leg
# leaves X to the left, the end comes up through the loop, round behind the standing part, and back down over the
# eye leg and the loop's left side, then under its bottom. The crossings are spread out so each one reads on its own.
BOW_SP = [(300, 0, 0), (300, 60, 0), (300, 128, 0)]
BOW_LOOP = [(292, 178, 0), (300, 228, 0), (340, 264, 0), (402, 252, 0), (426, 204, 0), (412, 152, 0), (372, 128, 0),
            (330, 126, 0), (300, 130, 1), (265, 133, 0)]
BOW_EYE = [(225, 142, 0), (202, 185, 0), (196, 262, 0), (215, 348, 0), (268, 408, 0), (340, 424, 0), (410, 400, 0),
           (448, 345, 0), (456, 302, 0)]
BOW_UP = [(440, 266, 0), (415, 236, -1), (392, 200, 0), (380, 160, 0), (376, 127, 1), (373, 84, 0), (366, 48, 0)]
BOW_ROUND = [(346, 24, 0), (300, 20, -1), (258, 30, 0), (242, 62, 0)]
BOW_DOWN = [(246, 96, 0), (256, 131, 2), (264, 168, 1), (284, 202, 2), (316, 232, 0), (350, 262, -1), (352, 326, 0)]


def bowline():
    H = 440
    s1 = Panel(W, H); s1.add(rope(BOW_SP + BOW_LOOP + BOW_EYE))
    s1.arrow([(470, 306), (452, 262), (412, 222)])
    s1.label(312, 34, "standing part"); s1.label(440, 150, "small loop"); s1.label(474, 330, "end")
    s1.label(60, 250, "the eye", size=18); s1.label(30, 272, "(the loop you keep)", size=16, weight="400")
    s2 = Panel(W, H); s2.add(rope(BOW_SP + BOW_LOOP + BOW_EYE + BOW_UP)); s2.arrow([(374, 36), (352, 10), (300, 8), (258, 18)])
    s3 = Panel(W, H); s3.add(rope(BOW_SP + BOW_LOOP + BOW_EYE + BOW_UP + BOW_ROUND)); s3.arrow([(236, 76), (250, 130), (300, 186), (330, 226)])
    s4 = Panel(W, H); s4.add(rope(BOW_SP + BOW_LOOP + BOW_EYE + BOW_UP + BOW_ROUND + BOW_DOWN)); s4.label(340, 372, "end inside the eye", anchor="middle", size=18)
    return "Bowline", [
        ("Make a small loop, end side on top", s1),
        ("End up through the loop from underneath", s2),
        ("Round behind the standing part", s3),
        ("Back down through the small loop", s4),
    ]


# --- Sheet bend: a bight in the thick (blue) rope, crown at the top; the thin (tan) rope comes up through it ---------
SB_BLUE = [(392, 340, 0), (388, 262, 0), (380, 170, 0), (374, 112, 0), (350, 74, 0), (316, 64, 0), (282, 72, 0),
           (262, 100, 0), (256, 160, 0), (258, 236, 0), (262, 300, 0)]
# Up between the legs and out over the crown, as if from behind the bight.
SB_UP = [(322, 345, 0), (322, 260, 0), (321, 170, 0), (321, 110, 0), (321, 66, 2), (320, 36, 0)]
# Over to the right, down outside the right leg, then back left behind both legs and out to the left.
SB_ROUND = [(338, 16, 0), (384, 18, 0), (420, 52, 0), (428, 110, 0), (414, 172, 0), (384, 196, -2), (322, 204, 0),
            (258, 206, -2), (226, 198, 0), (204, 172, 0)]
# Up and in over the left leg, then under its own standing part: the end lies inside the bight.
SB_TUCK = [(200, 142, 0), (214, 118, 0), (240, 124, 0), (258, 128, 2), (290, 132, 0), (321, 136, -2), (352, 138, 0)]


def sheet_bend():
    H = 340

    def blue():
        return Rope(SB_BLUE, colour="blue", width=19, end_start="none")
    s1 = Panel(W, H); s1.add(blue()); s1.label(408, 300, "thicker rope", size=18); s1.label(272, 30, "the bight", anchor="end", size=18)
    s1.label(238, 318, "end", anchor="end", size=18)
    s1.arrow([(322, 336), (322, 240), (322, 150), (322, 40)])
    s2 = Panel(W, H); s2.add(blue()); s2.add(rope(SB_UP)); s2.label(306, 330, "thinner rope", anchor="end", size=18)
    s2.arrow([(340, 22), (392, 26), (424, 80)])
    s3 = Panel(W, H); s3.add(blue()); s3.add(rope(SB_UP + SB_ROUND))
    s3.arrow([(196, 160), (198, 126), (228, 112)])
    s4 = Panel(W, H); s4.add(blue()); s4.add(rope(SB_UP + SB_ROUND + SB_TUCK)); s4.label(372, 146, "end", size=18)
    return "Sheet bend", [
        ("Make a bight in the thicker rope", s1),
        ("Pass the thin end up through the bight from underneath", s2),
        ("Round behind both parts of the bight", s3),
        ("Tuck it under its own standing part", s4),
    ]


# --- Clove hitch on a post --------------------------------------------------------------------------------------
# Three clear levels on the post: the first turn high, the riding turn crossing it diagonally, the tuck low down.
CL_SP = [(30, 168, 0), (200, 166, 0), (262, 166, 1), (320, 166, 1), (378, 168, 1), (404, 158, 0), (392, 140, -1),
         (320, 134, -1), (252, 130, -1), (236, 122, 0)]
CL_DIAG = [(248, 128, 1), (290, 156, 2), (320, 180, 2), (352, 206, 2), (384, 246, 1), (408, 252, 0), (394, 240, -1),
           (320, 236, -1), (256, 234, -1), (236, 232, 0)]
CL_TUCK = [(246, 220, 0.5), (290, 214, 0.5), (330, 213, 0), (360, 212, 0), (400, 210, 0), (470, 208, 0), (560, 208, 0)]


def clove_hitch():
    H = 300

    def P():
        p = Panel(W, H); p.add(post(320, 20, 290, w=120)); return p
    s1 = P(); s1.add(rope(CL_SP, width=14)); s1.label(36, 152, "standing part"); s1.arrow([(226, 132), (262, 160), (300, 190)])
    s2 = P(); s2.add(rope(CL_SP + CL_DIAG[:5], width=14)); s2.arrow([(398, 268), (434, 262), (428, 234)])
    s3 = P(); s3.add(rope(CL_SP + CL_DIAG, width=14)); s3.arrow([(226, 238), (262, 220), (320, 214)])
    s4 = P(); s4.add(rope(CL_SP + CL_DIAG + CL_TUCK, width=14)); s4.label(470, 194, "end")
    return "Clove hitch", [
        ("Take a turn round the post", s1),
        ("Cross the end over the standing part", s2),
        ("Round the post again, back to the crossing", s3),
        ("Tuck the end under the crossing", s4),
    ]


# --- Reef knot and granny -----------------------------------------------------------------------------------------
def _flat(blue_up, blue_low):
    """Two interlocked bights, flat: blue opens to the left with its nose on the right, tan opens to the right with its
    nose wrapped round both blue parts on the left. blue_up / blue_low: +1 if that blue part goes over the outer side
    of the tan nose, -1 if under. Reef: both the same. Granny: one each way. Laid out wide so every crossing shows."""
    bu, bl = blue_up, blue_low
    tu, tl = -bu, -bl
    blue = [(14, 80, 0), (120, 80, 0), (165, 80, bu), (230, 80, 0), (290, 80, -bu), (380, 80, 0), (430, 92, 0),
            (452, 122, -tu), (460, 165, 0), (452, 208, -tl), (430, 238, 0), (380, 250, 0), (290, 250, -bl), (230, 250, 0),
            (165, 250, bl), (110, 250, 0), (30, 250, 0)]
    tan = [(630, 122, 0), (520, 122, 0), (454, 122, tu), (390, 120, 0), (330, 114, 0), (300, 98, 0), (290, 80, bu),
           (276, 50, 0), (240, 30, 0), (196, 34, 0), (170, 62, 0), (164, 80, -bu), (158, 165, 0), (164, 250, -bl),
           (170, 268, 0), (196, 296, 0), (240, 300, 0), (276, 280, 0), (290, 250, bl), (300, 232, 0), (330, 216, 0),
           (390, 210, 0), (454, 208, tl), (520, 208, 0), (590, 208, 0)]
    return (Rope(blue, colour="blue", width=16, end_start="none"), Rope(tan, width=16, end_start="none"))


def reef_knot():
    H = 250
    # Half knot: the left (blue) end goes over the right (tan) and under it, ends pointing up.
    b1 = [(80, 230, 0), (250, 200, 0), (320, 180, 1), (380, 150, 0), (395, 105, -1), (350, 80, -1), (300, 60, 0)]
    t1 = [(560, 230, 0), (390, 200, 0), (320, 180, -1), (265, 150, 0), (300, 110, 1), (360, 95, 1), (420, 60, 0)]
    s1 = Panel(W, H); s1.add(Rope(b1, colour="blue", width=16, end_start="none")); s1.add(rope(t1, width=16))
    s1.label(60, 210, "left end", size=18); s1.label(500, 210, "right end", size=18)
    # Second half knot the other way: now the end on the right goes over the left and under.
    s2 = Panel(W, H); s2.add(Rope(b1[:-1] + [(300, 60, 0), (270, 40, 0)], colour="blue", width=16, end_start="none"))
    s2.add(rope(t1[:-1] + [(420, 60, 0), (440, 40, 0)], width=16))
    s2.arrow([(440, 36), (360, 16), (290, 30), (300, 50)]); s2.label(320, 244, "now this end goes over, then under", anchor="middle", size=16, weight="400")
    blue, tan = _flat(-1, -1)
    s3 = Panel(W, 330); s3.add(blue); s3.add(tan)
    s3.label(14, 66, "standing part", size=16, weight="400"); s3.label(14, 280, "end", size=16, weight="400")
    s3.label(626, 108, "standing part", anchor="end", size=16, weight="400"); s3.label(590, 238, "end", anchor="end", size=16, weight="400")
    gb, gt = _flat(-1, 1)
    s4 = Panel(W, 330); s4.add(gb); s4.add(gt); s4.label(320, 326, "Granny: ends on opposite sides. It slips. Retie it.", anchor="middle", size=18, colour="#b3261e")
    return "Reef knot", [
        ("Left end over the right end and under", s1),
        ("Then the right end over the left and under", s2),
        ("Pull tight: flat, each rope's two parts side by side", s3),
        ("Wrong: a granny knot", s4),
    ]


# --- Round turn and two half hitches -----------------------------------------------------------------------------
RT_TURNS = [(630, 120, 0), (300, 120, 0), (262, 122, 1), (200, 126, 1), (138, 130, 1), (118, 142, 0), (140, 152, -1),
            (200, 156, -1), (258, 160, -1), (278, 168, 0), (258, 174, 1), (200, 178, 1), (138, 182, 1), (118, 194, 0),
            (140, 204, -1), (200, 208, -1), (258, 212, -1), (282, 222, 0), (330, 230, 0)]
RT_HH1 = [(370, 216, 0), (398, 160, 1), (406, 96, 0), (386, 64, 0), (352, 70, 0), (338, 98, 0), (336, 120, -1),
          (344, 160, 0), (380, 186, -1), (426, 204, 0)]
RT_HH2 = [(470, 206, 0), (500, 160, 1), (508, 96, 0), (488, 64, 0), (454, 70, 0), (440, 98, 0), (438, 120, -1),
          (446, 160, 0), (482, 186, -1), (530, 204, 0), (610, 206, 0)]


def round_turn_two_half_hitches():
    H = 280

    def P():
        p = Panel(W, H); p.add(post(200, 20, 270, w=120)); return p
    s1 = P(); s1.add(rope(RT_TURNS, width=14)); s1.label(470, 106, "standing part"); s1.arrow([(334, 236), (372, 222), (396, 160)])
    s2 = P(); s2.add(rope(RT_TURNS + RT_HH1, width=14)); s2.arrow([(430, 208), (472, 208), (498, 160)])
    s3 = P(); s3.add(rope(RT_TURNS + RT_HH1 + RT_HH2, width=14)); s3.label(560, 230, "end")
    return "Round turn and two half hitches", [
        ("Take a round turn: twice round the post", s1),
        ("A half hitch round the standing part", s2),
        ("A second half hitch the same way, slid up snug", s3),
    ]


KNOTS = {
    "figure-of-eight": figure_of_eight,
    "bowline": bowline,
    "sheet-bend": sheet_bend,
    "clove-hitch": clove_hitch,
    "reef-knot": reef_knot,
    "round-turn-two-half-hitches": round_turn_two_half_hitches,
}


# --- Timber hitch on a log ----------------------------------------------------------------------------------------
def log_shape(x0, x1, y0, y1):
    from rope import Shape
    g = (f'<rect x="{x0}" y="{y0}" width="{x1 - x0}" height="{y1 - y0}" rx="14" fill="#b98b5e" stroke="#5c3d22" stroke-width="3"/>'
         f'<rect x="{x0 + 10}" y="{y0 + 10}" width="{x1 - x0 - 20}" height="{(y1 - y0) * 0.16:.0f}" rx="5" fill="#d8b48c" opacity="0.7"/>'
         f'<line x1="{x0 + 20}" y1="{(y0 + y1) / 2 + 12:.0f}" x2="{x1 - 40}" y2="{(y0 + y1) / 2 + 12:.0f}" stroke="#8a6440" stroke-width="2" opacity="0.6"/>')
    return Shape(g, (x0 - 2, y0 - 2, x1 + 2, y1 + 2))


# Seen from the front. The standing part comes in from above right and drops down the front of the log; the end goes
# under the log, up the back, over the top on the left, round the standing part, then twists back round the part
# that goes round the log. z: behind the log < 0 < front parts; the twists go over (3) and under (1) the front part (2).
TB_SP = [(630, 40, 2), (470, 40, 2), (400, 42, 2), (370, 58, 2), (360, 100, 2), (360, 180, 2), (360, 250, 2),
         (354, 274, 0), (336, 282, 0), (318, 262, -1), (290, 170, -1), (262, 96, -1), (252, 72, 0), (236, 66, 0),
         (226, 82, 0.5), (232, 100, 1)]
TB_ROUND = [(262, 104, 1), (320, 100, 1.5), (360, 104, 3), (388, 112, 1.5), (394, 128, 1.5), (360, 128, 1), (332, 130, 1.5)]
TB_TWIST = [(332, 138, 1.5), (360, 150, 3), (388, 162, 1.5), (360, 178, 1), (332, 190, 1.5), (360, 204, 3), (388, 216, 1.5),
            (360, 230, 1), (334, 240, 1.5), (360, 252, 3), (384, 260, 1.5)]


def timber_hitch():
    H = 300

    def P():
        p = Panel(W, H); p.add(log_shape(40, 600, 80, 266)); return p
    s1 = P(); s1.add(rope(TB_SP, width=12)); s1.label(470, 28, "standing part", size=18); s1.arrow([(240, 112), (290, 118), (336, 112)])
    s2 = P(); s2.add(rope(TB_SP + TB_ROUND, width=12)); s2.arrow([(326, 140), (352, 156), (382, 160)])
    s3 = P(); s3.add(rope(TB_SP + TB_ROUND + TB_TWIST, width=12)); s3.label(420, 294, "twisted round its own part", size=16, weight="400")
    return "Timber hitch", [
        ("Pass the end round the log", s1),
        ("Take it round the standing part", s2),
        ("Twist it round its own part three or more times", s3),
    ]


# --- Sheepshank ---------------------------------------------------------------------------------------------------
SS_TOP, SS_MID, SS_BOT = 90, 160, 230
# The rope folded in three: top part from the left standing part to the right bight, middle part between the bights,
# bottom part from the left bight to the right standing part.
SS_FOLD_MID = [(520, SS_TOP, 0), (552, 125, 0), (520, SS_MID, 0), (320, SS_MID, 0), (120, SS_MID, 0), (88, 195, 0),
               (120, SS_BOT, 0), (300, SS_BOT, 0), (430, SS_BOT, 0)]
# The right half hitch, made in the bottom part: up in front of the top two parts, over, down behind them, under the
# bottom part, and away to the right as the standing part.
SS_RIGHT = [(478, SS_BOT, 0), (494, SS_BOT - 16, 0.5), (490, SS_MID + 20, 1), (488, SS_MID, 1), (486, SS_TOP, 1),
            (478, SS_TOP - 28, 0), (456, SS_TOP - 34, 0), (440, SS_TOP - 14, -1), (436, SS_TOP, -1), (436, SS_MID, -1),
            (438, SS_BOT, -1), (448, SS_BOT + 22, 0), (490, SS_BOT + 30, 0), (630, SS_BOT + 30, 0)]


def _ss_mirror(pts):
    """The left hitch is the right one turned end for end: round the bottom two parts, made in the top part."""
    return [(640 - x, SS_TOP + SS_BOT - y, z) for x, y, z in pts][::-1]


def sheepshank():
    H = 300
    fold = [(10, SS_TOP, 0), (300, SS_TOP, 0)] + SS_FOLD_MID + [(630, SS_BOT, 0)]
    s1 = Panel(W, H); s1.add(rope(fold, width=13)); s1.label(20, SS_TOP - 14, "standing part", size=16, weight="400")
    s1.label(626, SS_BOT + 26, "standing part", anchor="end", size=16, weight="400")
    s1.label(566, 130, "bight", size=16, weight="400"); s1.label(76, 200, "bight", anchor="end", size=16, weight="400")
    s2 = Panel(W, H); s2.add(rope([(10, SS_TOP, 0), (300, SS_TOP, 0)] + SS_FOLD_MID + SS_RIGHT, width=13))
    s2.label(300, 296, "half hitch over the bight", anchor="middle", size=16, weight="400")
    s3 = Panel(W, H); s3.add(rope(_ss_mirror(SS_RIGHT) + [(250, SS_TOP, 0), (300, SS_TOP, 0)] + SS_FOLD_MID + SS_RIGHT, width=13))
    return "Sheepshank", [
        ("Fold the rope into three parts, a bight at each end", s1),
        ("A half hitch in one standing part, dropped over its bight", s2),
        ("The same at the other end; pull both standing parts", s3),
    ]


# --- Cleat hitch, seen from above ----------------------------------------------------------------------------------
def cleat_shape():
    from rope import Shape
    g = ('<rect x="250" y="138" width="140" height="44" rx="10" fill="#7e8a99" stroke="#3b4552" stroke-width="3"/>'
         '<rect x="190" y="146" width="260" height="28" rx="14" fill="#a9b4c2" stroke="#3b4552" stroke-width="3"/>'
         '<rect x="205" y="152" width="230" height="6" rx="3" fill="#d5dce5" opacity="0.8"/>')
    return Shape(g, (188, 136, 452, 184))


CT_IN = [(20, 268, 0), (200, 240, 0), (400, 212, 0), (452, 190, 0), (440, 160, -1), (452, 128, 0), (400, 110, 0),
         (320, 104, 0), (240, 110, 0), (186, 130, 0), (200, 160, -1), (188, 192, 0), (220, 206, 0)]
CT_FIG1 = [(270, 190, 1), (320, 160, 1), (372, 130, 1), (420, 118, 0), (446, 140, -1), (440, 178, 0), (418, 196, 0)]
CT_FIG2 = [(372, 184, 2), (320, 160, 2), (268, 134, 2), (222, 120, 0), (196, 140, -1), (200, 178, 0), (226, 192, 0),
           (250, 186, 1)]


def cleat_hitch():
    H = 300

    def P():
        p = Panel(W, H); p.add(cleat_shape()); return p
    s1 = P(); s1.add(rope(CT_IN, width=13)); s1.label(24, 254, "from the boat", size=16, weight="400")
    s1.arrow([(226, 210), (300, 176), (380, 126)])
    s2 = P(); s2.add(rope(CT_IN + CT_FIG1, width=13)); s2.arrow([(414, 204), (360, 182), (276, 136)])
    s3 = P(); s3.add(rope(CT_IN + CT_FIG1 + CT_FIG2, width=13)); s3.label(220, 260, "a figure of eight over the top", size=16, weight="400")
    return "Cleat hitch", [
        ("Lead to the far horn and take a turn round the base", s1),
        ("Over the top and under the other horn", s2),
        ("Back over the top and under the first horn", s3),
    ]


KNOTS.update({
    "timber-hitch": timber_hitch,
    "sheepshank": sheepshank,
    "cleat-hitch": cleat_hitch,
})


# --- Rolling hitch on a spar, pull to the left --------------------------------------------------------------------
def spar_shape():
    from rope import Shape
    g = ('<rect x="40" y="118" width="560" height="64" rx="32" fill="#a9b4c2" stroke="#4a5568" stroke-width="3"/>'
         '<rect x="60" y="128" width="520" height="10" rx="5" fill="#d5dce5" opacity="0.8"/>')
    return Shape(g, (38, 116, 602, 184))


# The standing part lies low on the front of the spar (y 170); each turn's front part climbs up and to the left across
# it. The end then comes out across the middle (y 142), over the turns and over the standing part where it rises at the right,
# round the spar there and under itself.
RH_SP = [(20, 170, 1), (200, 170, 1), (330, 170, 1), (384, 170, 1), (402, 160, 1), (408, 138, 1), (404, 116, 0.5),
         (394, 100, 0), (384, 98, 0), (378, 112, -1), (372, 172, -1), (366, 194, 0), (354, 200, 0), (346, 186, 2),
         (336, 170, 3), (326, 140, 2), (318, 116, 1), (310, 100, 0), (300, 97, 0)]
RH_TURN2 = [(294, 112, -1), (288, 172, -1), (282, 194, 0), (270, 200, 0), (262, 186, 2), (252, 170, 3), (242, 140, 2),
            (234, 116, 1), (228, 104, 1)]
RH_HITCH = [(232, 116, 2), (246, 132, 3), (270, 140, 4), (300, 142, 4), (340, 143, 4), (400, 143, 4), (438, 138, 2), (456, 120, 1),
            (464, 98, 0), (474, 110, -1), (482, 170, -1), (486, 194, 0), (498, 200, 0), (506, 186, 1), (496, 160, 1),
            (476, 136, 0.5), (456, 116, 0.5), (440, 96, 0.3), (430, 76, 0), (426, 56, 0)]


def rolling_hitch():
    H = 260

    def P():
        p = Panel(W, H); p.add(spar_shape()); return p
    s1 = P(); s1.add(rope(RH_SP, width=13)); s1.label(150, 228, "pull", size=18); s1.arrow([(140, 222), (40, 222)])
    s1.label(40, 108, "standing part", size=16)
    s1.arrow([(296, 84), (284, 150), (276, 214)])
    s2 = P(); s2.add(rope(RH_SP + RH_TURN2, width=13)); s2.arrow([(226, 86), (330, 104), (440, 104)])
    s3 = P(); s3.add(rope(RH_SP + RH_TURN2 + RH_HITCH, width=13)); s3.label(440, 52, "end", size=18)
    return "Rolling hitch", [
        ("A turn round the spar, over the standing part", s1),
        ("A second turn over it, working towards the pull", s2),
        ("Out over the standing part, round, and under itself", s3),
    ]


KNOTS["rolling-hitch"] = rolling_hitch


# --- Fisherman's (anchor) bend on a post: round turn, end under the standing part and the turns, half hitch --------
FB_TUCK = [(372, 214, 0), (394, 172, 0), (392, 136, 1), (382, 100, 0), (356, 82, 0), (300, 84, 0), (256, 92, 0.5),
           (236, 110, 0.5), (232, 150, 0.5), (232, 190, 0.5), (236, 226, 0.5), (252, 248, 0), (300, 256, 0),
           (400, 246, 0), (450, 222, 0)]
FB_HH = [(x + 30, y, z) for x, y, z in RT_HH2]


def fishermans_bend():
    H = 290

    def P():
        p = Panel(W, H); p.add(post(200, 20, 280, w=120)); return p
    s1 = P(); s1.add(rope(RT_TURNS, width=14)); s1.label(470, 106, "standing part"); s1.arrow([(334, 236), (380, 210), (398, 150)])
    s2 = P(); s2.add(rope(RT_TURNS + FB_TUCK, width=14)); s2.arrow([(460, 230), (500, 200), (520, 150)])
    s3 = P(); s3.add(rope(RT_TURNS + FB_TUCK + FB_HH, width=14)); s3.label(580, 236, "end")
    return "Fisherman's bend", [
        ("Take two turns round the post", s1),
        ("Back over the standing part, under it and the second turn", s2),
        ("Secure the end with a half hitch round the standing part", s3),
    ]


KNOTS["fishermans-bend"] = fishermans_bend


# --- Bowline on a bight: the bowline tied with the rope doubled -------------------------------------------------------
def doubled(center, d=7.0, cap=None, every=6, loop=0):
    """Two parallel strands either side of a centreline, joined at the far end by `cap` (a list of points from the end
    of the left strand to the start of the right one) or by a round U-turn. Returns one rope's points."""
    from rope import catmull
    s = catmull(center, step=2)
    t = np.gradient(s[:, :2], axis=0)
    t /= np.linalg.norm(t, axis=1, keepdims=True) + 1e-9
    n = np.stack([-t[:, 1], t[:, 0]], axis=1)
    left = [(x + nx * d, y + ny * d, z) for (x, y, z), (nx, ny) in zip(s, n)][::every]
    right = [(x - nx * d, y - ny * d, z) for (x, y, z), (nx, ny) in zip(s, n)][::every]
    if loop:
        # Open the bight out into a round, teardrop loop of radius `loop` beyond the end of the centreline.
        (x, y, z), (tx, ty) = s[-1], t[-1]
        cx, cy = x + tx * loop * 1.25, y + ty * loop * 1.25
        al = math.atan2(left[-1][1] - cy, left[-1][0] - cx)
        ar = math.atan2(right[-1][1] - cy, right[-1][0] - cx)
        at = math.atan2(ty, tx)
        sweep = (ar - al) % (2 * math.pi)
        mid = al + sweep / 2
        if math.cos(mid - at) < 0:      # that way round goes back through the knot: go the other way
            sweep -= 2 * math.pi
        cap = [(cx + loop * math.cos(al + sweep * i / 14), cy + loop * math.sin(al + sweep * i / 14), z) for i in range(1, 14)]
    if cap is None:
        (x, y, z), (tx, ty), (nx, ny) = s[-1], t[-1], n[-1]
        cap = [(x + tx * d * 1.2 + nx * d * 0.6, y + ty * d * 1.2 + ny * d * 0.6, z),
               (x + tx * d * 1.6, y + ty * d * 1.6, z),
               (x + tx * d * 1.2 - nx * d * 0.6, y + ty * d * 1.2 - ny * d * 0.6, z)]
    return left + list(cap) + right[::-1]


BB_UP = BOW_UP[:4] + [(364, 100, 1)]
# The bight opened out above the knot, ready to go down over the eyes.
BB_OPEN = [(372, 70, 0), (420, 30, 0), (500, 30, 0), (530, 80, 0), (500, 124, 0), (440, 120, 0), (380, 104, 0)]
# Finished: the bight lies round the two standing parts like a collar, in front low down and behind higher up.
BB_COLLAR = [(352, 80, 1), (320, 76, 2), (290, 74, 2), (252, 70, 1), (224, 54, 0), (240, 30, 0), (270, 24, -1), (290, 22, -1), (330, 24, -1), (370, 32, 0), (390, 56, 0), (384, 80, 0.5)]


def bowline_on_a_bight():
    H = 440

    def R(pts):
        return Rope(pts, width=11, end_start="none", end_finish="none")
    base = BOW_SP + BOW_LOOP + BOW_EYE
    s1 = Panel(W, H); s1.add(R(doubled(base)))
    s1.label(316, 30, "rope doubled"); s1.label(476, 330, "the bight"); s1.label(446, 150, "small loop")
    s1.arrow([(470, 306), (452, 262), (412, 222)])
    s2 = Panel(W, H); s2.add(R(doubled(base + BOW_UP)))
    s2.label(176, 270, "two big loops", anchor="end", size=18)
    s3 = Panel(W, H); s3.add(R(doubled(base + BB_UP, cap=BB_OPEN)))
    s3.arrow([(536, 120), (560, 260), (500, 420), (330, 438), (220, 420)])
    s3.label(470, 160, "open the bight", size=18)
    s4 = Panel(W, H); s4.add(R(doubled(base + BB_UP, cap=BB_COLLAR)))
    s4.label(420, 120, "bight round the standing parts", size=16)
    return "Bowline on a bight", [
        ("Double the rope and make a small loop, as for a bowline", s1),
        ("Push the bight up through the small loop", s2),
        ("Open the bight and pass it down over the two big loops", s3),
        ("Draw it up so it sits round the standing parts", s4),
    ]


KNOTS["bowline-on-a-bight"] = bowline_on_a_bight


# --- Overhand knot, and the overhand and figure of eight tied with the rope doubled (on a bight) ---------------------
OH_A = [(30, 170, 0), (200, 170, 0), (300, 165, 0), (360, 120, 0), (330, 60, 0), (260, 60, 0), (225, 110, 1),
        (215, 170, 2), (210, 228, 1)]
OH_THRU = [(222, 244, 0), (262, 222, 0), (282, 166, -2), (292, 118, 0), (300, 60, 2), (310, 22, 0)]


def _tight(pts, cx=262, cy=140, k=0.62):
    return [(cx + (x - cx) * k, cy + (y - cy) * k, z) for x, y, z in pts]


def trefoil_open(cx, cy, sc, x_left, x_right, gap=0.8):
    """An overhand knot pulled snug: the trefoil curve, opened at its bottom lobe into two tails that run out level to
    x_left and x_right. Every crossing comes out evenly spaced, which shrinking the loose drawing never did."""
    ts = np.arange(3 * math.pi - gap, math.pi + gap, -0.12)
    pts = [(cx + sc * (math.sin(t) + 2 * math.sin(2 * t)), cy - sc * (math.cos(t) - 2 * math.cos(2 * t)),
            -2 * math.sin(3 * t)) for t in ts]
    yb = cy + 3 * sc
    return [(x_left, yb, 0), (cx - 3.0 * sc, yb, 0), (cx - 1.9 * sc, yb - 0.25 * sc, 0)] + pts + [(cx + 1.9 * sc, yb - 0.25 * sc, 0), (cx + 3.0 * sc, yb, 0), (x_right, yb, 0)]


def overhand():
    H = 260
    s1 = Panel(W, H); s1.add(rope(OH_A)); s1.label(40, 150, "standing part"); s1.label(160, 236, "end")
    s1.arrow([(228, 238), (262, 222), (276, 180)])
    s2 = Panel(W, H); s2.add(rope(OH_A + OH_THRU))
    s3 = Panel(W, H); s3.add(rope(trefoil_open(320, 110, 34, 30, 600)))
    return "Overhand knot", [
        ("Make a loop: end over the standing part", s1),
        ("End up through the loop from behind", s2),
        ("Pull both parts tight", s3),
    ]


def overhand_on_a_bight():
    H = 280

    def R(pts):
        return Rope(pts, width=11, end_start="none", end_finish="none")
    s1 = Panel(W, H); s1.add(R(doubled(OH_A))); s1.label(40, 146, "rope doubled"); s1.label(140, 244, "the bight")
    s1.arrow([(228, 246), (262, 226), (276, 184)])
    s2 = Panel(W, H); s2.add(R(doubled(OH_A + OH_THRU)))
    s3 = Panel(W, H); s3.add(R(doubled(trefoil_open(250, 104, 36, 30, 430), loop=52)))
    s3.label(566, 222, "the loop", size=18)
    return "Overhand knot on a bight", [
        ("Double the rope and make a loop with both parts", s1),
        ("Pass the bight up through the loop from behind", s2),
        ("Pull tight: the bight is now a fixed loop", s3),
    ]


F8_A = [(30, 170, 0), (200, 170, 0), (300, 165, 0), (360, 120, 0), (330, 60, 0), (260, 60, 0), (225, 110, 1),
        (215, 170, 2), (205, 225, 1)]
F8_B = [(160, 240, 0), (120, 200, -1), (115, 170, -2), (120, 130, -1), (150, 110, 0)]
F8_C = [(160, 105, 1), (250, 100, 2), (290, 130, 0), (320, 190, -2), (330, 240, -1)]


def figure_of_eight_on_a_bight():
    H = 280

    def R(pts):
        return Rope(pts, width=11, end_start="none", end_finish="none")
    s1 = Panel(W, H); s1.add(R(doubled(F8_A))); s1.label(40, 146, "rope doubled"); s1.label(226, 262, "the bight")
    s1.arrow([(200, 244), (156, 254), (114, 214)])
    s2 = Panel(W, H); s2.add(R(doubled(F8_A + F8_B))); s2.arrow([(170, 96), (232, 90), (288, 122), (314, 178)])
    s3 = Panel(W, H); s3.add(R(doubled(F8_A + F8_B + F8_C)))
    cx, cy = 230, 165
    # Snug, but not so tight that the doubled strands crowd: the loose shape drawn a little smaller, then out to the loop.
    snug = [(cx + (x - cx) * 0.86, cy + (y - cy) * 0.86, z) for x, y, z in F8_A[1:] + F8_B + F8_C[:-1]]
    s4 = Panel(W, H); s4.add(R(doubled([(30, 170, 0)] + snug + [(350, 212, -1), (392, 206, 0), (440, 204, 0)], loop=42)))
    s4.label(560, 262, "the loop", anchor="middle", size=18)
    return "Figure of eight on a bight", [
        ("Double the rope and make a loop with both parts", s1),
        ("Take the bight round behind the standing parts", s2),
        ("Then down through the loop from the front", s3),
        ("Pull snug: the bight is now a fixed loop", s4),
    ]


KNOTS["overhand"] = overhand
KNOTS["overhand-on-a-bight"] = overhand_on_a_bight
KNOTS["figure-of-eight-on-a-bight"] = figure_of_eight_on_a_bight


# --- Two half hitches: one turn round the post, then two half hitches round the standing part ----------------------
TH_TURN = [(630, 120, 0), (300, 120, 0), (262, 122, 1), (200, 126, 1), (138, 130, 1), (118, 142, 0), (140, 152, -1),
           (200, 156, -1), (258, 160, -1), (282, 172, 0), (326, 200, 0)]


def two_half_hitches():
    H = 260

    def P():
        p = Panel(W, H); p.add(post(200, 20, 250, w=120)); return p
    s1 = P(); s1.add(rope(TH_TURN, width=14)); s1.label(470, 106, "standing part"); s1.arrow([(334, 214), (372, 214), (396, 160)])
    s2 = P(); s2.add(rope(TH_TURN + RT_HH1, width=14)); s2.arrow([(430, 208), (472, 208), (498, 160)])
    s3 = P(); s3.add(rope(TH_TURN + RT_HH1 + RT_HH2, width=14)); s3.label(560, 230, "end")
    return "Two half hitches", [
        ("Take the end round the post", s1),
        ("Over and round the standing part, and under itself", s2),
        ("A second half hitch beside the first, the same way", s3),
    ]


KNOTS["two-half-hitches"] = two_half_hitches


# --- Fisherman's knot: each end tied in an overhand knot round the other rope ----------------------------------------


def fishermans_knot():
    # Each rope ties an even overhand (the trefoil, as in the overhand drawing) round the other, which runs straight
    # through the middle of it. Rope B is rope A turned end for end about the panel centre, so the two match exactly.
    H, sc, cxa = 280, 28, 400
    cy = (H - 3 * sc) / 2           # rope B's line, through the middle of A's knot
    ya = cy + 3 * sc                 # rope A's line, through the middle of B's knot
    end_a = cxa + 3.4 * sc
    tan_knot = trefoil_open(cxa, cy, sc, 10, end_a)
    rot = lambda pts: [(640 - x, H - y, z) for x, y, z in pts]
    blue_knot = rot(tan_knot)
    tan_line = [(10, ya, 0), (300, ya, 0), (end_a, ya, 0)]
    blue_line = [(630, cy, 0), (340, cy, 0), (640 - end_a, cy, 0)]

    def tan(pts):
        return Rope(pts, width=14, end_start="none")

    def blue(pts):
        return Rope(pts, colour="blue", width=14, end_start="none")
    s1 = Panel(W, H); s1.add(tan(tan_line)); s1.add(blue(blue_line))
    s1.label(20, ya + 34, "rope A"); s1.label(626, cy - 18, "rope B", anchor="end")
    s1.label(end_a, ya + 34, "end of A", anchor="middle", size=16, weight="400")
    s1.label(640 - end_a, cy - 18, "end of B", anchor="middle", size=16, weight="400")
    s2 = Panel(W, H); s2.add(tan(tan_knot)); s2.add(blue(blue_line))
    s2.label(end_a + 16, ya + 6, "overhand round B", size=16, weight="400")
    s3 = Panel(W, H); s3.add(tan(tan_knot)); s3.add(blue(blue_knot))
    s3.arrow([(90, ya + 30), (20, ya + 30)]); s3.arrow([(550, cy - 30), (620, cy - 30)])
    return "Fisherman's knot", [
        ("Lay the two ends alongside, facing opposite ways", s1),
        ("Tie an overhand knot with one end round the other rope", s2),
        ("Same with the other end; pull and they slide together", s3),
    ]


KNOTS["fishermans-knot"] = fishermans_knot


# --- Common whipping on a rope's end -------------------------------------------------------------------------------
def rope_end_shape(x0=20, x1=560, cy=150, h=56):
    from rope import Shape
    y0, y1 = cy - h / 2, cy + h / 2
    stripes = "".join(f'<line x1="{x}" y1="{y1}" x2="{x + 22}" y2="{y0}" stroke="#a87a45" stroke-width="2.5" opacity="0.7"/>'
                      for x in range(x0 + 6, x1 - 24, 18))
    g = (f'<rect x="{x0}" y="{y0}" width="{x1 - x0}" height="{h}" rx="6" fill="#e2bd8a" stroke="#6e4724" stroke-width="3"/>'
         + stripes +
         f'<rect x="{x1 - 3}" y="{y0}" width="6" height="{h}" fill="#c9965c" stroke="#6e4724" stroke-width="2"/>')
    return Shape(g, (x0 - 2, y0 - 2, x1 + 4, y1 + 2))


WH_TOP, WH_BOT = 116, 184


def coils(xa, xb, n):
    """n turns of twine round the rope, from x=xa to x=xb: up the front, down the back (hidden)."""
    pts = []
    step = (xb - xa) / n
    for i in range(n):
        x = xa + i * step
        pts += [(x, WH_BOT + 6, 0), (x + step * 0.25, 150, 1), (x + step * 0.5, WH_TOP - 6, 0), (x + step * 0.75, 150, -1)]
    return pts


def common_whipping():
    H = 280

    def P():
        p = Panel(W, H); p.add(rope_end_shape()); return p
    lay = [(470, 140, 1), (420, 140, 1), (384, 140, 1), (370, 132, 0.5)]
    first = coils(372, 432, 7)
    s1 = P(); s1.add(Rope(lay + [(360, 100, 0), (350, 60, 0)], colour="blue", width=5, end_finish="none"))
    s1.label(470, 104, "twine end", size=16, weight="400"); s1.label(500, 226, "rope's end", size=16, weight="400"); s1.arrow([(560, 212), (566, 186)])
    s1.arrow([(330, 86), (362, 200), (390, 214)])
    # Panel 2: the twine end lies under the first turns.
    s2 = P()
    s2.add(Rope([(470, 140, 0.5), (430, 140, 0.5), (380, 140, 0.5), (372, 150, 0)] + first + [(436, 196, 0), (450, 240, 0)],
                colour="blue", width=5, end_finish="none"))
    s2.label(456, 260, "half a dozen or more turns", size=16, weight="400")
    loop = [(436, 196, 0), (470, 200, 0), (520, 164, 2), (512, 140, 2), (470, 136, 2), (400, 136, 2), (330, 136, 2), (300, 150, 0), (290, 190, 0)]
    s3 = P()
    s3.add(Rope([(470, 140, 0.5), (430, 140, 0.5), (380, 140, 0.5), (372, 150, 0)] + first + loop,
                colour="blue", width=5, end_finish="cut"))
    s3.label(250, 220, "end", size=16, weight="400"); s3.label(500, 104, "loop", size=16, weight="400")
    # Panel 4: turns taken with the loop's bight over the end of the rope, binding the loop's other leg.
    s4 = P()
    second = coils(436, 500, 7)
    s4.add(Rope([(470, 140, 0.5), (430, 140, 0.5), (380, 140, 0.5), (372, 150, 0)] + first + second + [(504, 140, 0.4),
               (470, 134, 0.4), (400, 134, 0.4), (330, 134, 0.4), (300, 150, 0), (290, 200, 0)],
                colour="blue", width=5, end_finish="cut"))
    s4.arrow([(286, 214), (260, 250)]); s4.label(160, 250, "pull the end", size=16, weight="400")
    s5 = P()
    s5.add(Rope(first + second[:-1], colour="blue", width=5, end_start="none", end_finish="none"))
    s5.label(200, 240, "both ends drawn under the turns and cut short", size=16, weight="400")
    return "Common whipping", [
        ("Lay the twine's end along the rope", s1),
        ("Turns round rope and twine, working towards the end", s2),
        ("Lay the twine back along the rope in a loop", s3),
        ("More turns over the loop, then pull the end", s4),
        ("Pull snug and cut short: no ends showing", s5),
    ]


KNOTS["common-whipping"] = common_whipping


# --- Cat's paw: a bight thrown back into two eyes, each twisted up, both put on a hook -------------------------------
def hook_shape(pts, t=16):
    """A cargo hook drawn along the centreline `pts` (x, y)."""
    from rope import Shape, catmull
    pts = [(float(x), float(y)) for x, y, _ in catmull([(x, y, 0) for x, y in pts], step=4)]
    d = "M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in pts)
    g = (f'<path d="{d}" fill="none" stroke="#4a5568" stroke-width="{t + 6}" stroke-linecap="round" stroke-linejoin="round"/>'
         f'<path d="{d}" fill="none" stroke="#a9b4c2" stroke-width="{t}" stroke-linecap="round" stroke-linejoin="round"/>'
         f'<circle cx="{pts[0][0]}" cy="{pts[0][1]}" r="{t * 0.9}" fill="#a9b4c2" stroke="#4a5568" stroke-width="3"/>')
    xs, ys = [p[0] for p in pts], [p[1] for p in pts]

    class Hook(Shape):
        def contains(self, x, y):
            for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
                dx, dy = x1 - x0, y1 - y0
                u = max(0, min(1, ((x - x0) * dx + (y - y0) * dy) / (dx * dx + dy * dy)))
                if math.hypot(x - x0 - u * dx, y - y0 - u * dy) <= t / 2 + 4:
                    return True
            return False
    return Hook(g, (min(xs) - t, min(ys) - t, max(xs) + t, max(ys) + t))


def twisted_eye(cx, eye_cy, r, neck, half_twists, sign, w=11):
    """Points up one leg of a twisted neck, round an eye of radius r centred at (cx, eye_cy), and down the other leg.
    half_twists is the number of times the legs cross; sign sets the hand of the twist."""
    y0 = eye_cy + r * 0.8
    y1 = y0 + neck
    n = max(8, half_twists * 6)
    up = []
    for i in range(n + 1):
        f = i / n
        ph = math.pi * half_twists * f
        up.append((cx - w * math.cos(ph), y1 - f * neck, sign * math.sin(ph) * 1.5))
    down = [(2 * cx - x, y, -z) for x, y, z in up][::-1]
    xs, xe = up[-1][0], down[0][0]
    a0 = math.atan2(y0 - eye_cy, xs - cx)
    a1 = math.atan2(y0 - eye_cy, xe - cx)
    if xs < xe:        # round by the top: angles increase through 3*pi/2
        a1 += 2 * math.pi
    else:
        a0 += 2 * math.pi
        a1 = a1
        a0, a1 = a0, a1 - 0
    eye = []
    for i in range(1, 16):
        a = a0 + (a1 - a0) * i / 16
        eye.append((cx + r * math.cos(a), eye_cy + r * math.sin(a), 0))
    return up + eye + down


def _cats_paw(c1, c2, eye_cy, r, neck, ht, on_hook=False):
    left = twisted_eye(c1, eye_cy, r, neck, ht, 1)
    right = twisted_eye(c2, eye_cy, r, neck, ht, -1)
    if on_hook:
        # The top of each eye passes behind the hook.
        left = [(x, y, -1 if y < eye_cy - r * 0.5 else z) for x, y, z in left]
        right = [(x, y, -1 if y < eye_cy - r * 0.5 else z) for x, y, z in right]
    yb = left[0][1]
    # The bit of the bight between the eyes: a shallow dip, or tucked straight across when the eyes are together.
    mid = [((c1 + c2) / 2, yb + (6 if on_hook else 34), 0)]
    pts = [(c1 - 120, 300, 0), (c1 - 40, yb + 30, 0)] + left + mid + right + \
          [(c2 + 40, yb + 30, 0), (c2 + 120, 300, 0)]
    return Rope(pts, width=12, end_start="none", end_finish="none")


def cats_paw():
    H = 310
    s1 = Panel(W, H); s1.add(_cats_paw(220, 420, 110, 46, 50, 1))
    s1.label(30, 250, "to the load", size=16, weight="400"); s1.label(520, 250, "to the load", size=16, weight="400")
    s2 = Panel(W, H); s2.add(_cats_paw(220, 420, 92, 40, 110, 4))
    s2.arrow([(170, 74), (200, 40), (240, 40)]); s2.arrow([(470, 74), (440, 40), (400, 40)])
    hook = hook_shape([(320, 14), (320, 60), (322, 100), (334, 124), (360, 134), (388, 126), (402, 102), (404, 74)], t=18)
    s3 = Panel(W, H); s3.add(hook); s3.add(_cats_paw(346, 378, 154, 26, 80, 4, on_hook=True))
    return "Cat's paw", [
        ("Throw back a bight to make two eyes", s1),
        ("Hold one eye in each hand and twist them up", s2),
        ("Bring the eyes together and put them on the hook", s3),
    ]


KNOTS["cats-paw"] = cats_paw


# --- Blackwall hitch on a hook --------------------------------------------------------------------------------------
BH_HOOK = [(300, 20), (300, 80), (302, 130), (318, 170), (352, 190), (392, 180), (414, 152), (420, 118)]
BH_SP = [(404, 340, 0), (394, 262, 0), (384, 204, 1), (372, 166, 1), (350, 132, 1), (322, 116, 0.5), (300, 110, -1),
         (278, 112, 0), (266, 128, 0)]
BH_END = [(278, 148, 1), (302, 156, 1.5), (332, 162, 1), (362, 166, 0.4), (386, 164, 0.4), (402, 158, 0.4)]


def blackwall_hitch():
    H = 350

    def P():
        p = Panel(W, H); p.add(hook_shape(BH_HOOK, t=20)); return p
    s1 = P(); s1.add(rope(BH_SP, width=14)); s1.label(420, 320, "standing part"); s1.arrow([(256, 140), (270, 168), (300, 176)])
    s2 = P(); s2.add(rope(BH_SP + BH_END, width=14)); s2.label(452, 210, "end, nipped", size=16, weight="400")
    s2.arrow([(448, 204), (410, 170)])
    s3 = P(); s3.add(rope(BH_SP + BH_END, width=14)); s3.arrow([(430, 250), (436, 330)]); s3.label(450, 300, "strain")
    return "Blackwall hitch", [
        ("Up in front of the hook and round its back", s1),
        ("Across the throat, under the standing part", s2),
        ("Keep a steady strain: the standing part jams the end", s3),
    ]


KNOTS["blackwall-hitch"] = blackwall_hitch


# --- Cow hitch (lark's head) made with the bight on a rail --------------------------------------------------------
CH_A = [(290, 330, 0), (290, 200, 0.5), (292, 150, 1), (296, 118, 1), (302, 104, 0)]
CH_B = [(340, 104, 0), (346, 118, 1), (350, 150, 1), (350, 200, 0.5), (350, 330, 0)]


def cow_hitch():
    from rope import rail
    H = 340

    def P():
        p = Panel(W, H); p.add(rail(80, 560, 150, h=60)); return p
    behind = [(306, 112, -1), (306, 180, -1), (306, 240, -1), (320, 262, -1), (334, 240, -1), (334, 180, -1), (336, 112, -1)]
    s1 = P(); s1.add(rope(CH_A + behind + CH_B, width=14, end_finish="none"))
    s1.label(150, 322, "to the load", size=16, weight="400"); s1.label(384, 322, "to the load", size=16, weight="400")
    s1.label(352, 270, "bight, behind", size=16, weight="400")
    fwd = [(300, 112, -1), (272, 160, -1), (266, 192, 0), (262, 230, 1), (288, 262, 2), (320, 268, 2), (352, 262, 2),
           (378, 230, 1), (374, 192, 0), (368, 160, -1), (342, 112, -1)]
    s2 = P(); s2.add(rope(CH_A + fwd + CH_B, width=14, end_finish="none")); s2.arrow([(410, 250), (420, 200), (404, 168)])
    done = [(300, 112, -1), (272, 160, -1), (266, 192, 0), (268, 178, 1.5), (296, 162, 2), (320, 160, 2), (344, 162, 2),
            (372, 178, 1.5), (374, 192, 0), (368, 160, -1), (342, 112, -1)]
    s3 = P(); s3.add(rope(CH_A + done + CH_B, width=14, end_finish="none"))
    return "Cow hitch", [
        ("Hang the bight over the rail, behind it", s1),
        ("Bring the bight forward under the rail", s2),
        ("Lift it up over both parts and pull snug", s3),
    ]


KNOTS["cow-hitch"] = cow_hitch


# --- Heaving line knot: a bight in the end, the end wrapped round both parts, then through the bight ---------------
HL_TOP, HL_BOT = 150, 174
HL_SP = [(10, 150, 0), (300, 150, 0), (500, 150, 0), (536, 152, 0), (552, 162, 0), (536, 172, 0), (500, 174, 0),
         (400, 174, 0), (300, 174, 0), (236, 174, 0)]


def wraps(xa, xb, n, top=HL_TOP, bot=HL_BOT):
    pts, s = [], (xb - xa) / n
    for i in range(n):
        x = xa + i * s
        pts += [(x, bot + 14, 0), (x + s * 0.25, (top + bot) / 2, 2), (x + s * 0.5, top - 14, 0),
                (x + s * 0.75, (top + bot) / 2, -2)]
    return pts


def heaving_line_knot():
    H = 250
    s1 = Panel(W, H); s1.add(rope(HL_SP, width=13)); s1.label(20, 130, "standing part"); s1.label(560, 140, "bight")
    s1.label(170, 214, "end"); s1.arrow([(236, 196), (262, 214), (284, 198)])
    turn = [(214, 172, 0), (210, 186, 0), (226, 196, 0), (246, 188, 0)]
    coil = wraps(256, 456, 8)
    s2 = Panel(W, H); s2.add(rope(HL_SP + turn + coil + [(462, 192, 0), (472, 196, 0)], width=13))
    s2.arrow([(480, 206), (520, 200), (532, 168)])
    # Through the bight: under its lower part, over its upper part, and out.
    thru = [(462, 192, 0), (484, 192, 0), (504, 182, -1), (512, 166, 0), (518, 150, 1.5), (528, 132, 0), (560, 118, 0), (600, 112, 0)]
    s3 = Panel(W, H); s3.add(rope(HL_SP + turn + coil + thru, width=13))
    s3.arrow([(130, 120), (40, 120)]); s3.label(90, 104, "pull", size=18)
    return "Heaving line knot", [
        ("Make a long bight in the end of the line", s1),
        ("Wrap the end round both parts, towards the bight", s2),
        ("End through the bight, then pull the standing part", s3),
    ]


KNOTS["heaving-line-knot"] = heaving_line_knot
