"""The knots guide drawings: one function per knot, each returning (title, [(caption, Panel), ...]).

Coordinates are in panel pixels; z on each point says which strand is on top where ropes cross (see rope.py).
Build with: python3 tools/knots/build.py   (writes content/figures/knot-<id>.svg; then tools/render_figures.py)
"""
from __future__ import annotations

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
BOW_SP = [(290, 0, 0), (290, 60, 0), (289, 120, 0), (283, 190, 0)]
BOW_LOOP = [(312, 258, 0), (372, 270, 0), (416, 222, 0), (408, 152, 0), (352, 114, 0), (288, 120, 1), (238, 142, 0)]
BOW_EYE = [(208, 222, 0), (204, 330, 0), (240, 405, 0), (330, 430, 0), (420, 385, 0), (440, 330, 0)]
BOW_UP = [(418, 290, 0), (398, 250, -1), (380, 190, 0), (366, 123, 1), (362, 62, 0)]
BOW_ROUND = [(330, 32, 0), (290, 38, -1), (252, 52, 0)]
BOW_DOWN = [(252, 95, 0), (264, 130, 2), (287, 160, 2), (312, 205, 0), (326, 262, -1), (328, 335, 0)]


def bowline():
    H = 440
    s1 = Panel(W, H); s1.add(rope(BOW_SP + BOW_LOOP + BOW_EYE))
    s1.arrow([(444, 318), (420, 280), (392, 220)])
    s1.label(302, 30, "standing part"); s1.label(428, 170, "small loop"); s1.label(456, 345, "end")
    s1.label(100, 250, "the eye", size=18); s1.label(70, 272, "(the loop you keep)", size=16, weight="400")
    s2 = Panel(W, H); s2.add(rope(BOW_SP + BOW_LOOP + BOW_EYE + BOW_UP)); s2.arrow([(366, 54), (350, 22), (300, 18), (256, 38)])
    s3 = Panel(W, H); s3.add(rope(BOW_SP + BOW_LOOP + BOW_EYE + BOW_UP + BOW_ROUND)); s3.arrow([(246, 62), (254, 106), (290, 160), (314, 214)])
    s4 = Panel(W, H); s4.add(rope(BOW_SP + BOW_LOOP + BOW_EYE + BOW_UP + BOW_ROUND + BOW_DOWN)); s4.label(340, 350, "end inside the eye", size=18)
    return "Bowline", [
        ("Make a small loop, end side on top", s1),
        ("End up through the loop from underneath", s2),
        ("Round behind the standing part", s3),
        ("Back down through the small loop", s4),
    ]


# --- Sheet bend: the bowline with the eye cut, seen from the other side -------------------------------------------
def sheet_bend(double=False):
    H = 340
    # Thin rope (tan): its standing part runs up through the bight, then the loop round both legs, tucked under itself.
    thin_sp = flip(BOW_SP + BOW_LOOP)[:]
    thin = thin_sp + [(222, 175, 0), (215, 215, 0)]
    # Thick rope (blue): the bight. Its standing part leaves to the lower right, its end lower down inside.
    thick = flip([(470, 335, 0), (440, 300, 0)] + BOW_UP + BOW_ROUND + BOW_DOWN[:-1]) + [(330, 330, 0)]
    blue = lambda pts: Rope(pts, colour="blue", width=19, end_start="none")
    s1 = Panel(W, H); s1.add(blue(thick)); s1.label(470, 300, "thicker rope", size=18); s1.label(340, 54, "the bight", size=18)
    s1.arrow([(290, 330), (292, 250), (290, 170), (300, 60)])
    s2 = Panel(W, H); s2.add(blue(thick)); s2.add(rope(flip(BOW_SP))); s2.label(150, 30, "thinner rope", size=18)
    s2.arrow([(282, 196), (300, 250), (370, 272), (418, 222)])
    s3 = Panel(W, H); s3.add(blue(thick)); s3.add(rope(flip(BOW_SP + BOW_LOOP[:-2]) + [(330, 112, 0)]))
    s3.arrow([(320, 110), (288, 118), (240, 142)])
    s4 = Panel(W, H); s4.add(blue(thick)); s4.add(rope(thin)); s4.label(150, 230, "end", size=18)
    steps = [
        ("Make a bight in the thicker rope", s1),
        ("Pass the thin end through the bight from underneath", s2),
        ("Round behind both parts of the bight", s3),
        ("Tuck it under its own standing part", s4),
    ]
    return "Sheet bend", steps


# --- Clove hitch on a post --------------------------------------------------------------------------------------
CL_SP = [(30, 200, 0), (200, 200, 0), (258, 202, 1), (320, 205, 1), (382, 208, 1), (410, 196, 0), (392, 170, -1), (320, 160, -1), (250, 152, -1), (232, 146, 0)]
CL_DIAG = [(246, 156, 1), (285, 175, 2), (320, 202, 2), (356, 230, 2), (392, 250, 1), (412, 240, 0), (392, 228, -1), (320, 226, -1), (250, 232, -1), (230, 240, 0)]
CL_TUCK = [(250, 226, 0.4), (290, 214, 0.4), (320, 206, 0.4), (360, 208, 0.4), (430, 214, 0), (560, 214, 0)]


def clove_hitch():
    H = 300

    def P():
        p = Panel(W, H); p.add(post(320, 20, 290, w=120)); return p
    s1 = P(); s1.add(rope(CL_SP, width=14)); s1.label(36, 186, "standing part"); s1.arrow([(226, 150), (262, 168), (300, 190)])
    s2 = P(); s2.add(rope(CL_SP + CL_DIAG[:5], width=14)); s2.arrow([(398, 252), (414, 236), (404, 222)])
    s3 = P(); s3.add(rope(CL_SP + CL_DIAG, width=14)); s3.arrow([(226, 244), (262, 226), (300, 210)])
    s4 = P(); s4.add(rope(CL_SP + CL_DIAG + CL_TUCK, width=14)); s4.label(470, 176, "end")
    return "Clove hitch", [
        ("Take a turn round the post", s1),
        ("Cross the end over the standing part", s2),
        ("Round the post again, back to the crossing", s3),
        ("Tuck the end under the crossing", s4),
    ]


# --- Reef knot and granny -----------------------------------------------------------------------------------------
def _flat(blue_up, blue_low):
    """Two interlocked bights, flat: blue opens to the left, tan to the right. blue_up / blue_low say whether each
    part of the blue rope goes over (+1) or under (-1) the nose of the tan bight. Every strand passes through the
    other's bight, so the rest follows: where the legs cross, and how the tan parts lie on the blue nose.
    Reef: both blue parts on the same side. Granny: one over, one under."""
    bu, bl = blue_up, blue_low
    tu, tl = -bu, -bl
    blue = [(20, 120, 0), (200, 120, 0), (238, 120, bu), (265, 120, 0), (291, 120, -bu), (330, 120, 0), (352, 126, 0),
            (364, 140, -tu), (368, 155, 0), (364, 170, -tl), (352, 184, 0), (330, 190, 0), (291, 190, -bl), (265, 190, 0),
            (238, 190, bl), (200, 190, 0), (120, 192, 0)]
    tan = [(620, 142, 0), (420, 142, 0), (380, 141, tu), (360, 140, tu), (330, 140, 0), (310, 136, bu), (294, 122, bu),
           (278, 104, 0), (250, 104, -bu), (234, 135, -bu), (234, 175, -bl), (250, 206, -bl), (278, 206, 0),
           (294, 188, bl), (310, 174, bl), (330, 170, 0), (360, 170, tl), (380, 169, tl), (420, 168, 0), (520, 168, 0)]
    # Drawn small above, then spread out so the gaps at the crossings do not swallow the noses.
    def big(pts):
        return [(min(630, max(10, 300 + (x - 300) * 1.9)), 150 + (y - 155) * 1.9, z) for x, y, z in pts]
    return (Rope(big(blue), colour="blue", width=16, end_start="none"), Rope(big(tan), width=16, end_start="none"))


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
    s2.arrow([(440, 36), (360, 16), (290, 30), (300, 50)]); s2.label(456, 40, "now this end goes over, then under", size=16, weight="400")
    blue, tan = _flat(-1, -1)
    s3 = Panel(W, 330); s3.add(blue); s3.add(tan)
    s3.label(14, 70, "standing part", size=16, weight="400"); s3.label(14, 250, "end", size=16, weight="400")
    s3.label(500, 110, "standing part", size=16, weight="400"); s3.label(560, 200, "end", size=16, weight="400")
    gb, gt = _flat(-1, 1)
    s4 = Panel(W, 330); s4.add(gb); s4.add(gt); s4.label(110, 322, "Granny: ends on opposite sides. It slips. Retie it.", size=18, colour="#b3261e")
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
