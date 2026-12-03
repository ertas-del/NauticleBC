# BC learning map data

The learning map is drawn in the app from data built here. It is a **learning map, not for navigation**.

`.github/workflows/map-data.yml` (run by hand from the Actions tab) downloads the open data, runs the builders in
this folder and uploads the results to the `map-data` release. The Android workflows download those files into
`app/src/main/assets/map/` before building (`tools/map/fetch_map_data.sh`). Nothing generated is committed.

| File | Built by | Source and licence |
|---|---|---|
| `coast.bin` | `build_coast_tiles.py` | OpenStreetMap land polygons (osmdata.openstreetmap.de), (c) OpenStreetMap contributors, ODbL 1.0. The derived file is published openly on the release, as ODbL asks. |
| `lights.json` | `build_lights.py` from the PDFs in `lights_pdfs.txt` | Canadian Coast Guard List of Lights, Buoys and Fog Signals, Pacific Coast, under the Canadian Coast Guard Open Information Licence. Lights and lighted buoys with position, characteristic, height, range, structure and remarks. |
| `depth.bin` | `build_depth.py` | CHS NONNA-100 bathymetry (non-navigational) from the CHS WCS, under the CHS NONNA Licence: derivative products must show the CHS notice (clause 7), which the app shows on the map's credits and in the depth line. Bands 0–5, 5–10, 10–20, 20–50, 50–100, 100–200, 200–500 and 500 m and deeper. |
| `sst.json` | `build_sst.py` | DFO BC Lightstation sea-surface temperature and salinity, Open Government Licence – Canada. Monthly normals (1991–2020) and the latest 12 months per station. |
| `names.json` | `names_from_pbf.py` and `build_names.py` | OpenStreetMap place names from the Geofabrik extracts for BC, Washington and Alaska, cut down with `osmium tags-filter`. ODbL 1.0, published openly on the release. |

`tilecodec.py` describes the tile format and checks itself (`python3 tilecodec.py`). The Kotlin reader is
`app/src/main/java/ca/nauticlebc/app/map/MapTiles.kt`.

Licence decisions are in `docs/licence-checklist.md`.
