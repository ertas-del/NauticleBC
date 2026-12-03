#!/usr/bin/env python3
"""Developer aid: dump the first pages of each List of Lights PDF, as laid-out text and as words with positions,
so the parser in build_lights.py can be written against the real layout.  python3 dump_pdf_text.py DIR OUT.txt"""
import pathlib
import sys

import pdfplumber

src, out = pathlib.Path(sys.argv[1]), open(sys.argv[2], "w")
for pdf_path in sorted(src.glob("*.pdf")):
    if pdf_path.read_bytes()[:4] != b"%PDF":
        out.write(f"\n\n######## {pdf_path.name}: not a PDF, skipped\n")
        continue
    with pdfplumber.open(pdf_path) as pdf:
        out.write(f"\n\n######## {pdf_path.name}: {len(pdf.pages)} pages\n")
        for i, page in enumerate(pdf.pages[:3] if pdf_path.name != "pac2652e.pdf" else pdf.pages[:6]):
            out.write(f"\n=== page {i + 1} ({page.width} x {page.height})\n")
            out.write(page.extract_text(layout=True) or "")
            if i == 1:
                out.write("\n--- words (x0, top, text) ---\n")
                for w in page.extract_words()[:400]:
                    out.write(f"{w['x0']:.1f}\t{w['top']:.1f}\t{w['text']}\n")
                out.write("\n--- lines/rects ---\n")
                out.write(f"lines {len(page.lines)} rects {len(page.rects)}\n")
                for l in page.lines[:40]:
                    out.write(f"line x0 {l['x0']:.1f} x1 {l['x1']:.1f} top {l['top']:.1f} bottom {l['bottom']:.1f}\n")
out.close()
