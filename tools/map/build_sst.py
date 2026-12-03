#!/usr/bin/env python3
"""BC lightstation sea surface temperature and salinity (DFO, Open Government Licence - Canada) into sst.json.

  python3 build_sst.py OUT.json DEBUG.txt

Finds the current file links through the open.canada.ca catalogue (the "active sites" zip has a date in its name),
reads the site list for names and positions and each station's daily CSV, and keeps monthly averages: the
1991-2020 normal for each month, and the most recent 12 months. Samples are taken once a day near the daytime
high tide, so monthly values are what is worth showing.

Contains information licensed under the Open Government Licence - Canada.
"""
from __future__ import annotations

import csv
import io
import json
import re
import sys
import urllib.request
import zipfile
from collections import defaultdict

PACKAGE = "https://open.canada.ca/data/api/action/package_show?id=719955f2-bf8e-44f7-bc26-6bd623e82884"
dbg = None


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "NauticleBC learning map builder"})
    with urllib.request.urlopen(req, timeout=300) as r:
        return r.read()


def text_of(b):
    for enc in ("utf-8-sig", "cp1252", "latin-1"):
        try:
            return b.decode(enc)
        except UnicodeDecodeError:
            pass
    return b.decode("utf-8", "replace")


def find(cols, *keys, exclude=()):
    for i, c in enumerate(cols):
        u = c.upper()
        if all(k in u for k in keys) and not any(x in u for x in exclude):
            return i
    return None


def norm(s):
    return re.sub(r"[^a-z]", "", s.lower().replace("lightstation", "").replace("point", "pt"))


def main(out_path, debug_path):
    global dbg
    dbg = open(debug_path, "w")
    pkg = json.loads(get(PACKAGE))["result"]
    urls = [r["url"] for r in pkg["resources"]]
    for u in urls:
        dbg.write(f"resource {u}\n")
    dbg.flush()
    sites_url = next(u for u in urls if "Sample_Sites" in u and u.endswith("_EN.csv"))
    active_url = next(u for u in urls if re.search(r"/Data_Active_Sites[^/]*\.zip$", u, re.I))
    sites_txt = text_of(get(sites_url))
    dbg.write("\n--- sites csv head ---\n" + sites_txt[:3000] + "\n")
    rows = list(csv.reader(io.StringIO(sites_txt)))
    hrow = next((k for k, r in enumerate(rows[:10]) if any(c.strip().upper().startswith("LATITUDE") for c in r)), 0)
    rows = rows[hrow:]
    head = rows[0]
    i_name = 0
    i_lat = find(head, "LAT")
    i_lon = find(head, "LON")
    sites = {}
    for r in rows[1:]:
        if len(r) <= max(i_name, i_lat or 0, i_lon or 0):
            continue
        try:
            lat = float(r[i_lat]); lon = float(r[i_lon])
        except (TypeError, ValueError):
            continue
        sites[norm(r[i_name])] = (r[i_name].strip(), lat, -abs(lon))
    dbg.write(f"\n{len(sites)} sites: {list(sites.values())[:30]}\n")

    z = zipfile.ZipFile(io.BytesIO(get(active_url)))
    stations = []
    for name in z.namelist():
        low = name.lower()
        if not low.endswith(".csv") or "daily_sea_surface_temperature" not in low or "french" in low:
            continue
        txt = text_of(z.read(name))
        lines = txt.splitlines()
        dbg.write(f"\n--- {name}: {len(lines)} lines ---\n" + "\n".join(lines[:12]) + "\n")
        # Find the header row: the first one that names a temperature column.
        # (The title row above it also says "temperature", so look for a row that starts with the date column.)
        hi = next((k for k, l in enumerate(lines[:40]) if l.strip().upper().startswith(("DATE", "YEAR"))), None)
        if hi is None:
            continue
        rdr = list(csv.reader(lines[hi:]))
        cols = rdr[0]
        i_t = find(cols, "TEMP", exclude=("FLAG",))
        i_s = find(cols, "SALIN", exclude=("FLAG",))
        i_date = find(cols, "DATE")
        i_y, i_m = find(cols, "YEAR"), find(cols, "MONTH")
        i_la, i_lo = find(cols, "LATITUDE"), find(cols, "LONGITUDE")
        pos = None
        by_month = defaultdict(list)
        sal_month = defaultdict(list)
        years = set()
        for r in rdr[1:]:
            try:
                if i_date is not None and r[i_date]:
                    m = re.match(r"(\d{4})-(\d{1,2})", r[i_date]) or re.match(r"\d{1,2}/(\d{1,2})/(\d{4})", r[i_date])
                    if not m:
                        continue
                    y, mo = (int(m.group(1)), int(m.group(2))) if "-" in r[i_date] else (int(m.group(2)), int(m.group(1)))
                else:
                    y, mo = int(r[i_y]), int(r[i_m])
                t = float(r[i_t])
            except (ValueError, IndexError, TypeError):
                continue
            if not (-3 < t < 30) or not (1 <= mo <= 12):
                continue
            if i_la is not None and i_lo is not None:
                try:
                    la, lo = float(r[i_la]), -abs(float(r[i_lo]))
                    if 47 < la < 57 and -137 < lo < -122:  # one file has a garbled latitude; the site list covers it
                        pos = (la, lo)
                except (ValueError, IndexError):
                    pass
            by_month[(y, mo)].append(t)
            years.add(y)
            if i_s is not None:
                try:
                    s = float(r[i_s])
                    if 0 < s < 40:
                        sal_month[(y, mo)].append(s)
                except (ValueError, IndexError):
                    pass
        if not by_month:
            continue
        monthly = {k: sum(v) / len(v) for k, v in by_month.items() if len(v) >= 10}
        normal = []
        for mo in range(1, 13):
            vals = [v for (y, m), v in monthly.items() if m == mo and 1991 <= y <= 2020]
            normal.append(round(sum(vals) / len(vals), 1) if len(vals) >= 10 else None)
        latest = sorted(monthly)[-12:]
        recent = [{"y": y, "m": m, "t": round(monthly[(y, m)], 1),
                   "s": round(sum(sal_month[(y, m)]) / len(sal_month[(y, m)]), 1) if sal_month.get((y, m)) else None}
                  for (y, m) in latest]
        folder = name.split("/")[-2] if "/" in name else name.split("_-_")[0]
        nice = folder.replace("_", " ").replace(" PBS", " (Pacific Biological Station)")
        site = sites.get(norm(folder.replace("_", " ")))
        if pos is None and site:
            pos = (site[1], site[2])
        dbg.write(f"station file {name} -> {nice!r} at {pos}\n")
        if pos is None:
            continue
        site = (nice, pos[0], pos[1])
        stations.append({"name": site[0], "lat": site[1], "lon": site[2], "from": min(years), "to": max(years),
                         "normal": normal, "recent": recent})
    json.dump({"source": "Fisheries and Oceans Canada, BC Lightstation Sea-Surface Temperature and Salinity Data",
               "licence": "Contains information licensed under the Open Government Licence - Canada.",
               "stations": stations}, open(out_path, "w"), ensure_ascii=False, separators=(",", ":"))
    print(f"{len(stations)} stations:", [s["name"] for s in stations])
    dbg.close()


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
