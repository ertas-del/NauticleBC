#!/usr/bin/env python3
"""Read the Canadian Coast Guard List of Lights, Buoys and Fog Signals (Pacific Coast) PDFs into lights.json for
the learning map.

  python3 build_lights.py PDF_DIR OUT.json

The PDFs are tables with fixed columns. Each page's words are read with their positions (pdfplumber), grouped into
rows, and split into entries at each list number in the left column. Within an entry the columns are:
number, name, location and position (degrees minutes seconds), characteristic, focal height, nominal range,
description of the structure, and remarks (which often give the exact flash and eclipse times).

Contains information published by the Canadian Coast Guard and Department of Fisheries and Oceans, licensed under the
Canadian Coast Guard Open Information Licence. Learning map only, not for navigation.
"""
from __future__ import annotations

import json
import pathlib
import re
import sys

# Column left edges in PDF points, read from the 2026 edition's layout.
COL_NAME = 70
COL_LOC = 165
COL_CHAR = 228
COL_HEIGHT = 300
COL_RANGE = 340
COL_DESC = 368
COL_REM = 460
TOP_OF_TABLE = 120

NUMBER = re.compile(r"^\d{1,4}(\.\d{1,3})?$")
INTL = re.compile(r"^[A-Z]\d{3,5}(\.\d+)?$")
LAT = re.compile(r"^(4[6-9]|5[0-9]) (\d\d) (\d\d(?:\.\d)?)$")
LON = re.compile(r"^(1[2-3]\d) (\d\d) (\d\d(?:\.\d)?)$")
NUM = re.compile(r"^\d+(\.\d+)?$")
KIND = re.compile(r"^(Al\.?)?(F|Fl|LFl|Q|VQ|UQ|Iso|Oc|Mo)(\(.*\))?(\+L?Fl)?$")
EDITION = re.compile(r"(\d{4} Edition[^P]*?Edn \d+/\d{4})")


def rows_of(words):
    """Group words into rows by their top, then sort each row left to right."""
    rows = []
    for w in sorted(words, key=lambda w: (round(w["top"]), w["x0"])):
        if rows and abs(rows[-1][0] - w["top"]) < 2.5:
            rows[-1][1].append(w)
        else:
            rows.append([w["top"], [w]])
    return [sorted(r[1], key=lambda w: w["x0"]) for r in rows]


def text(ws):
    return " ".join(w["text"] for w in ws).strip()


def in_col(row, lo, hi):
    return [w for w in row if lo <= w["x0"] < hi]


def dms(m, west=False):
    d, mi, s = float(m.group(1)), float(m.group(2)), float(m.group(3))
    v = d + mi / 60 + s / 3600
    return round(-v if west else v, 6)


def number_or_none(ws):
    t = text(ws)
    return float(t) if NUM.match(t) else None


def char_string(rows):
    """The characteristic: kind, colours (more on later rows for sector lights), and period."""
    first = in_col(rows[0], COL_CHAR, COL_HEIGHT)
    toks = [w["text"] for w in first if w["text"] != "....."]
    if not toks or not KIND.match(toks[0]):
        return None
    kind = toks[0]
    rest = toks[1:]
    # "Q(6) + W 15s" with "LFl" on the next row: the south cardinal rhythm.
    if "+" in rest:
        rest = [t for t in rest if t != "+"]
        later = " ".join(w["text"] for r in rows[1:3] for w in in_col(r, COL_CHAR, COL_HEIGHT))
        if "LFl" in later:
            kind += "+LFl"
    period = next((t for t in rest if re.match(r"^\d+(\.\d+)?s$", t)), None)
    colours = [t for t in rest if re.match(r"^[WRGYBu]+$", t)]
    for r in rows[1:4]:
        for w in in_col(r, COL_CHAR + 15, COL_HEIGHT):
            if re.match(r"^[WRGY]$", w["text"]) and w["text"] not in colours:
                colours.append(w["text"])
    out = kind + (" " + "".join(colours) if colours else "")
    return out + (" " + period if period else "")


def parse_entry(rows):
    no = rows[0][0]["text"]
    name, loc, desc, rem = [], [], [], []
    lat = lon = None
    for i, r in enumerate(rows):
        racon = bool(r) and r[0]["x0"] >= COL_NAME and r[0]["text"].startswith(("Racon", "X", "S Band"))
        name_ws = [] if racon else in_col(r, COL_NAME, COL_LOC)
        loc_ws = in_col(r, COL_LOC, COL_CHAR)
        lt = text(loc_ws)
        m_lat = LAT.search(lt)
        m_lon = LON.search(lt)
        # Lat and lon sit at the left of the location column, sometimes after a name on the same row.
        if m_lat is None:
            m = re.search(r"(4[6-9]|5[0-9]) (\d\d) (\d\d(?:\.\d)?)$", lt)
            m_lat = m if m and lat is None else None
        if m_lon is None:
            m = re.search(r"(1[2-3]\d) (\d\d) (\d\d(?:\.\d)?)$", lt)
            m_lon = m if m and lat is not None and lon is None else None
        if m_lat and lat is None:
            lat = dms(m_lat)
            lt = lt[: m_lat.start()].strip()
        elif m_lon and lat is not None and lon is None:
            lon = dms(m_lon, west=True)
            lt = lt[: m_lon.start()].strip()
        name.append(text(name_ws))
        if lt:
            loc.append(lt)
        d = text(in_col(r, COL_DESC, COL_REM))
        if d and not (i > 0 and NUM.match(d)):
            desc.append(d)
        rm = text(in_col(r, COL_REM, 1000))
        if rm:
            rem.append(rm)
    ch = char_string(rows)
    if lat is None or lon is None or ch is None:
        return None
    first = rows[0]
    return {
        "no": no,
        "name": re.sub(r"\s+", " ", " ".join(n for n in name if n)).strip(),
        "lat": lat,
        "lon": lon,
        "ch": ch,
        "h": number_or_none(in_col(first, COL_HEIGHT, COL_RANGE)),
        "r": number_or_none(in_col(first, COL_RANGE, COL_DESC)),
        "desc": re.sub(r"\s+", " ", " ".join(desc)).strip(),
        "rem": re.sub(r"\s+", " ", " ".join(rem)).strip(),
        "loc": re.sub(r"\s+", " ", " ".join(loc)).strip(),
    }


def entries_from_rows(rows):
    """Split a page's rows into entries at each list number in the left column."""
    out, current = [], None
    for r in rows:
        if not r or r[0]["top"] < TOP_OF_TABLE:
            continue
        lead = r[0]
        if "Edition" in text(r) and "correction" in text(r):
            break
        if lead["x0"] < COL_NAME - 5:
            if NUMBER.match(lead["text"]) and not (len(r) > 1 and r[1]["text"] == "Edition"):
                if current:
                    out.append(current)
                current = [r]
                continue
            if INTL.match(lead["text"]):
                if current:
                    current.append([w for w in r if w["x0"] >= COL_NAME - 5])
                continue
            # A section heading (a harbour or channel name): ends the entry.
            if current:
                out.append(current)
            current = None
            continue
        if current is not None:
            current.append(r)
    if current:
        out.append(current)
    return out


def main(src, out_path):
    import pdfplumber

    lights, failures, edition = [], [], ""
    for pdf_path in sorted(pathlib.Path(src).glob("*.pdf")):
        if pdf_path.read_bytes()[:4] != b"%PDF" or pdf_path.name == "pacfronte.pdf":
            continue
        got = 0
        with pdfplumber.open(pdf_path) as pdf:
            for page in pdf.pages:
                words = page.extract_words(keep_blank_chars=False, use_text_flow=False)
                if not edition:
                    m = EDITION.search(page.extract_text() or "")
                    edition = m.group(1).strip() if m else ""
                for e in entries_from_rows(rows_of(words)):
                    light = parse_entry(e)
                    if light:
                        lights.append(light)
                        got += 1
                    else:
                        failures.append(f"{pdf_path.name}: " + " | ".join(text(r) for r in e[:3]))
        print(f"{pdf_path.name}: {got} lights", flush=True)
    seen = set()
    unique = []
    for l in lights:
        if l["no"] in seen:
            continue
        seen.add(l["no"])
        unique.append(l)
    json.dump({"source": "Canadian Coast Guard, List of Lights, Buoys and Fog Signals, Pacific Coast",
               "edition": edition, "lights": unique}, open(out_path, "w"), ensure_ascii=False, separators=(",", ":"))
    print(f"{len(unique)} lights, edition '{edition}', {len(failures)} entries not read")
    # Coverage by list number, so a missing section shows up as a gap.
    by_ten = {}
    for l in unique:
        m = re.match(r"\d+", l["no"])
        if m:
            k = int(m.group(0)) // 10 * 10
            by_ten[k] = by_ten.get(k, 0) + 1
    gaps = [k for k in range(min(by_ten), max(by_ten), 10) if k not in by_ten] if by_ten else []
    print("lights per ten list numbers:", " ".join(f"{k}:{v}" for k, v in sorted(by_ten.items())))
    print("list-number decades with no lights:", gaps or "none")
    for f in failures[:80]:
        print("  not read:", f[:200])


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
