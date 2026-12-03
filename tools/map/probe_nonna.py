#!/usr/bin/env python3
"""Developer aid: find the CHS NONNA coverage on the WCS and try one small request, so build_depth.py can be
written against what the service really returns.  python3 probe_nonna.py OUT.txt"""
import re
import sys
import urllib.parse
import urllib.request

BASE = "https://nonna-geoserver.data.chs-shc.ca/geoserver/wcs"
out = open(sys.argv[1], "w")


def get(url, limit=None):
    req = urllib.request.Request(url, headers={"User-Agent": "NauticleBC map builder (github.com/ertas-del/NauticleBC)"})
    with urllib.request.urlopen(req, timeout=300) as r:
        data = r.read()
        return r.headers.get("Content-Type", ""), data


ct, caps = get(BASE + "?service=WCS&version=2.0.1&request=GetCapabilities")
caps = caps.decode("utf-8", "replace")
out.write(f"capabilities {ct} {len(caps)} bytes\n")
ids = re.findall(r"<wcs:CoverageId>([^<]+)</wcs:CoverageId>", caps)
out.write("coverage ids: " + repr(ids) + "\n")
fmts = re.findall(r"<wcs:formatSupported>([^<]+)</wcs:formatSupported>", caps)
out.write("formats: " + repr(fmts) + "\n")
out.write(caps[:4000] + "\n")
for cid in ids:
    try:
        ct, d = get(BASE + f"?service=WCS&version=2.0.1&request=DescribeCoverage&coverageId={urllib.parse.quote(cid)}")
        out.write(f"\n==== describe {cid} ({ct})\n" + d.decode("utf-8", "replace")[:5000] + "\n")
    except Exception as e:
        out.write(f"describe {cid} failed: {e}\n")
for cid in ids:
    if "100" not in cid:
        continue
    for axes in (("Long", "Lat"), ("Lon", "Lat"), ("E", "N"), ("x", "y")):
        url = (BASE + f"?service=WCS&version=2.0.1&request=GetCoverage&coverageId={urllib.parse.quote(cid)}&format=image/tiff"
               f"&subset={axes[0]}(-130.5,-130.3)&subset={axes[1]}(54.2,54.3)")
        try:
            ct, d = get(url)
            out.write(f"\nGetCoverage {cid} axes {axes}: {ct} {len(d)} bytes, starts {d[:8]!r}\n")
            if d[:2] in (b"II", b"MM"):
                open(f"/tmp/sample-{cid.replace(':', '_')}.tif", "wb").write(d)
                try:
                    import rasterio
                    with rasterio.open(f"/tmp/sample-{cid.replace(':', '_')}.tif") as src:
                        a = src.read(1)
                        out.write(f"  crs {src.crs} transform {src.transform} shape {a.shape} dtype {a.dtype} nodata {src.nodata}\n")
                        out.write(f"  min {a.min()} max {a.max()} sample row {a[a.shape[0] // 2, :12]}\n")
                except Exception as e:
                    out.write(f"  rasterio: {e}\n")
                break
            else:
                out.write(d[:600].decode("utf-8", "replace") + "\n")
        except Exception as e:
            out.write(f"GetCoverage {cid} {axes} failed: {e}\n")
out.close()
