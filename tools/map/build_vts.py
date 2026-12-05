#!/usr/bin/env python3
"""Read the Pacific VTS calling-in points from the Canadian Coast Guard's Radio Aids to Marine Navigation, Part 3
(Vessel Traffic Services), and write vts.json for the learning map.

  python3 build_vts.py RAMN_PART3.html OUT.json DEBUG.txt

Every HTML table on the page is read. A table belongs to a Pacific zone when the heading before it names Victoria or
Prince Rupert (North or South). Calling-in point tables have a number, a name, a description of the line, arc or
position, and a sector. Each description is turned into a shape for the map:
  - two or more positions: a line through them;
  - one position and a pair of bearings ("090°-270° (T) through ..."): a line through the position both ways;
  - one position and one bearing ("220° (T) from ..."): a line out from the position on that bearing;
  - "N NM arc" or "N NM circle" around a position: a circle.
A point whose description has no position (for example "3 NM arc around Virago Rock") is kept in the debug file and
left off the map. Sector channel tables give each sector's VHF channel.

Reproduced for non-commercial use from Radio Aids to Marine Navigation 2026, Part 3, Canadian Coast Guard
(https://www.canada.ca/en/canadian-coast-guard/corporate/publications/radio-aids-marine-navigation/vessel-traffic-services.html).
Learning map only. Not for navigation, and not kept up to date with the publication.
"""
from __future__ import annotations

import html
import json
import re
import sys
from html.parser import HTMLParser

ZONES = [("Prince Rupert", "North"), ("Prince Rupert", "South"), ("Victoria", "")]
# Degrees, minutes and seconds, as the publication writes them (48°17'54"N or 48°17′54″N; seconds may be decimal).
DMS = re.compile(r"""(\d{2,3})\s*°\s*(\d{1,2})\s*['′’]\s*(?:(\d{1,2}(?:\.\d+)?)\s*["″”])?\s*([NSEW])""")
PAIR = re.compile(r"(\d{3})\s*°?\s*[–-]\s*(\d{3})\s*°?\s*\(?T\)?")
ONE = re.compile(r"(\d{3})\s*°\s*\(T\)")
RADIUS = re.compile(r"(?:radius\s*(\d+(?:\.\d+)?)\s*(?:NM|nautical miles?))|(?:(\d+(?:\.\d+)?)\s*(?:NM|nautical miles?)\s*(?:arc|circle|radius))", re.I)
SEAWARD = re.compile(r"from seaward\s*(\d{3})\s*°?\s*[–-]\s*(\d{3})", re.I)
CHANNEL = re.compile(r"\b(?:Ch(?:annel)?\.?\s*)?(\d{1,2}A?)\b")


class Tables(HTMLParser):
    """Collects every table as rows of cell text, with the last heading seen before it."""

    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.tables, self.heading, self._h = [], "", None
        self._rows = self._row = self._cell = None
        self._caption = None

    def handle_starttag(self, tag, attrs):
        if tag in ("h2", "h3", "h4", "h5"):
            self._h = []
        elif tag == "table":
            self._rows = []
            self._caption = ""
        elif tag == "caption" and self._rows is not None:
            self._cell = []
        elif tag == "tr" and self._rows is not None:
            self._row = []
        elif tag in ("td", "th") and self._row is not None:
            self._cell = []
        elif tag == "br" and self._cell is not None:
            self._cell.append(" ")

    def handle_endtag(self, tag):
        if tag in ("h2", "h3", "h4", "h5") and self._h is not None:
            self.heading = " ".join("".join(self._h).split())
            self._h = None
        elif tag == "caption" and self._cell is not None and self._rows is not None:
            self._caption = " ".join("".join(self._cell).split())
            self._cell = None
        elif tag in ("td", "th") and self._cell is not None and self._row is not None:
            self._row.append(" ".join("".join(self._cell).split()))
            self._cell = None
        elif tag == "tr" and self._row is not None:
            if self._row:
                self._rows.append(self._row)
            self._row = None
        elif tag == "table" and self._rows is not None:
            self.tables.append({"heading": self.heading, "caption": self._caption or "", "rows": self._rows})
            self._rows = None

    def handle_data(self, data):
        if self._h is not None:
            self._h.append(data)
        if self._cell is not None:
            self._cell.append(data)


def dms(m):
    d, mi, s, h = m.groups()
    v = int(d) + int(mi) / 60 + (float(s) if s else 0.0) / 3600
    return -v if h in "SW" else v


def positions(text):
    """Latitude and longitude pairs, in order, from a description."""
    vals = [(m.group(4), dms(m)) for m in DMS.finditer(text)]
    out, lat = [], None
    for h, v in vals:
        if h in "NS":
            lat = v
        elif lat is not None:
            out.append([round(lat, 6), round(v, 6)])
            lat = None
    return out


def shape(desc):
    pts = positions(desc)
    if not pts:
        return None
    r = RADIUS.search(desc)
    if r and len(pts) == 1:
        radius = float(r.group(1) or r.group(2))
        arc = SEAWARD.search(desc)
        if arc:
            return {"kind": "arc", "points": pts, "radius_nm": radius, "bearings": [int(arc.group(1)), int(arc.group(2))]}
        return {"kind": "circle", "points": pts, "radius_nm": radius}
    pair = PAIR.search(desc)
    if len(pts) == 1 and pair:
        return {"kind": "through", "points": pts, "bearings": [int(pair.group(1)), int(pair.group(2))]}
    one = ONE.search(desc)
    if len(pts) == 1 and one:
        return {"kind": "from", "points": pts, "bearings": [int(one.group(1))]}
    if len(pts) >= 2:
        return {"kind": "line", "points": pts}
    return {"kind": "point", "points": pts}


def zone_of(text):
    t = text.lower()
    for name, part in ZONES:
        if name.lower() in t and (not part or part.lower() in t):
            return f"{name} {part}".strip()
    return None


def main(src, out, debug):
    p = Tables()
    p.feed(html.unescape(open(src, encoding="utf-8", errors="replace").read()))
    dbg, points, channels = [], [], {}
    for t in p.tables:
        ctx = f"{t['heading']} | {t['caption']}"
        zone = zone_of(ctx)
        dbg.append(f"#### table: {ctx} ({len(t['rows'])} rows) zone={zone}")
        for row in t["rows"][:200]:
            dbg.append("   " + " || ".join(row))
        if not zone:
            continue
        head = " ".join(t["rows"][0]).lower() if t["rows"] else ""
        if "sector" in head and ("channel" in head or "frequency" in head) and "calling" not in head:
            for row in t["rows"][1:]:
                sec = re.search(r"\d+", row[0] or "")
                ch = next((c for c in row[1:] if re.fullmatch(r"\d{1,2}A?", c.strip())), None)
                if sec and ch:
                    channels[(zone, sec.group(0))] = ch.strip()
            continue
        if "calling" not in head and "calling" not in ctx.lower():
            continue
        cols = [c.lower() for c in t["rows"][0]]

        def col(word, default):
            return next((i for i, c in enumerate(cols) if word in c), default)
        i_sec, i_name, i_gen, i_geo = col("sector", 1), col("name", 2), col("general", 3), col("geographic", 4)
        for row in t["rows"][1:]:
            if len(row) <= max(i_name, i_sec) or not re.match(r"^\d{1,2}[A-Z]?$", row[0].strip()):
                continue
            no, name, sector = row[0].strip(), row[i_name].strip(), row[i_sec].strip()
            geo = row[i_geo] if i_geo < len(row) else ""
            gen = row[i_gen] if i_gen < len(row) else ""
            sh = shape(geo) or shape(gen)
            desc = geo or gen
            dbg.append(f"  -> {zone} {no} {name}: {json.dumps(sh)}")
            if sh:
                points.append({"zone": zone, "no": no, "name": name, "sector": sector, "desc": desc, **sh})
    for pt in points:
        m = re.search(r"\d+", pt["sector"])
        pt["channel"] = channels.get((pt["zone"], m.group(0))) if m else None
    json.dump({"source": "Canadian Coast Guard, Radio Aids to Marine Navigation 2026, Part 3: Vessel Traffic Services",
               "url": "https://www.canada.ca/en/canadian-coast-guard/corporate/publications/radio-aids-marine-navigation/vessel-traffic-services.html",
               "points": points}, open(out, "w"), ensure_ascii=False, indent=0)
    dbg.append(f"{len(points)} calling-in points with a position; channels: {channels}")
    open(debug, "w").write("\n".join(dbg))
    print(dbg[-1])


if __name__ == "__main__":
    main(*sys.argv[1:4])
