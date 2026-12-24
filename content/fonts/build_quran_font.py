#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Builds app/src/main/res/font/quran_madina.ttf from DigitalKhatt Old Madina (SIL OFL 1.1).

Three things change, none of them the shape of a letter:
 1. The regular weight is taken out of the variable font.
 2. The hollow rhombus of the printed Mushaf is added for U+06EA (11:41) and U+06EB (12:11).
    The original font has no glyph for them, and a phone would borrow one from another font.
    The no-break space, which keeps an ayah number with its ayah, gets the glyph of the space.
 3. Glyphs that no text of the app can reach are left out.
Afterwards every word of the Quran text is shaped with the original and with the new font and must come out the same.

Usage: pip install fonttools uharfbuzz
       python3 build_quran_font.py DigitalKhattOldMadina-VF.ttf
Source: https://github.com/DigitalKhatt/typesetting/releases/tag/fonts-v0.1.0
"""
import copy
import hashlib
import io
import re
import sys
from pathlib import Path

import uharfbuzz as hb
from fontTools import subset
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer

SOURCE_SHA256 = "3d9e680655a5412816abb4f75fc3df9bd8f42ab69c0af686a3478f2aa526ba37"
ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "app/src/main/res/font/quran_madina.ttf"
NAME = "Deen First Quran (from DigitalKhatt Old Madina)"
# New glyph: character, name, a mark of the font that stands in the same place, and where its middle lies from that mark's anchor.
RHOMBUS = [(0x06EA, "rhombuslow", "roundedfilledlow", (0, -150)), (0x06EB, "rhombushigh", "roundedfilledhigh", (140, 507))]
OUTER, INNER = 105, 55
PAUSE = re.compile(" (?=[\u06d6-\u06dc])")


def rhombus(middle):
    pen = TTGlyphPen(None)
    for r, turn in ((OUTER, 1), (INNER, -1)):
        points = [(OUTER, middle + r), (OUTER + r, middle), (OUTER, middle - r), (OUTER - r, middle)][::turn]
        pen.moveTo(points[0])
        for p in points[1:]:
            pen.lineTo(p)
        pen.closePath()
    return pen.glyph()


def add_marks(font):
    order = font.getGlyphOrder()
    for char, name, model, (aside, middle) in RHOMBUS:
        order = order + [name]
        font.setGlyphOrder(order)
        font["glyf"].glyphs[name] = rhombus(middle)
        font["glyf"].glyphOrder = order
        font["hmtx"][name] = (0, 0)
        for table in font["cmap"].tables:
            if table.isUnicode():
                table.cmap[char] = name
        gdef = font["GDEF"].table
        gdef.GlyphClassDef.classDefs[name] = 3
        attach = getattr(gdef, "MarkAttachClassDef", None)
        if attach and model in attach.classDefs:
            attach.classDefs[name] = attach.classDefs[model]
        sets = getattr(gdef, "MarkGlyphSetsDef", None)
        for cov in (sets.Coverage if sets else []):
            if cov and model in cov.glyphs:
                cov.glyphs.append(name)
        for lookup in font["GPOS"].table.LookupList.Lookup:
            for sub in lookup.SubTable:
                sub = getattr(sub, "ExtSubTable", sub)
                if sub.LookupType not in (4, 5, 6):
                    continue
                cov, marks = (sub.Mark1Coverage, sub.Mark1Array) if sub.LookupType == 6 else (sub.MarkCoverage, sub.MarkArray)
                if model in cov.glyphs:
                    record = copy.deepcopy(marks.MarkRecord[cov.glyphs.index(model)])
                    record.MarkAnchor.XCoordinate, record.MarkAnchor.YCoordinate = OUTER - aside, 0
                    cov.glyphs.append(name)
                    marks.MarkRecord.append(record)
                    marks.MarkCount = len(marks.MarkRecord)
    font["maxp"].numGlyphs = len(order)
    for table in font["cmap"].tables:
        if table.isUnicode():
            table.cmap[0xA0] = table.cmap[0x20]


def shaper(data):
    face = hb.Face(data)
    font = hb.Font(face)
    names = TTFont(io.BytesIO(data), lazy=True).getGlyphOrder()

    def shape(text):
        buf = hb.Buffer()
        buf.add_str(text)
        buf.direction, buf.script, buf.language = "rtl", "Arab", "ar"
        hb.shape(font, buf)
        return [(names[i.codepoint], p.x_advance, p.y_advance, p.x_offset, p.y_offset) for i, p in zip(buf.glyph_infos, buf.glyph_positions)]

    return shape


def dump(font):
    out = io.BytesIO()
    font.save(out)
    return out.getvalue()


def main():
    source = Path(sys.argv[1]).read_bytes()
    if hashlib.sha256(source).hexdigest() != SOURCE_SHA256:
        sys.exit("This is not the file of release fonts-v0.1.0")
    regular = instancer.instantiateVariableFont(TTFont(io.BytesIO(source)), {"wght": 400})
    before = shaper(dump(regular))
    add_marks(regular)

    ayahs = [l.split("|", 2)[2] for l in (ROOT / "content/assets/tanzil/quran-uthmani.txt").read_text("utf-8").splitlines() if re.match(r"\d+\|\d+\|", l)]
    assert len(ayahs) == 6236
    names = re.findall(r'<sura [^>]*?name="([^"]+)"', (ROOT / "content/assets/tanzil/quran-data.xml").read_text("utf-8"))
    chars = set("".join(ayahs + names)) | {"\u06dd", "\u00a0"} | {chr(c) for c in range(0x0660, 0x066A)}
    missing = [hex(ord(c)) for c in chars if ord(c) not in regular.getBestCmap()]
    assert not missing, missing

    options = subset.Options(layout_features=["*"], name_IDs=["*"], glyph_names=True, notdef_outline=True, hinting=False)
    cut = subset.Subsetter(options)
    cut.populate(unicodes=[ord(c) for c in chars])
    cut.subset(regular)
    for record in regular["name"].names:
        if record.nameID in (1, 4, 16):
            record.string = NAME
        elif record.nameID == 6:
            record.string = "DeenFirstQuran-Regular"
        elif record.nameID == 3:
            record.string = "DeenFirstQuran-Regular-1"
    data = dump(regular)

    after = shaper(data)
    words = {w for a in ayahs + names for w in PAUSE.sub("", a).split(" ")} | {"\u06dd" + "".join(chr(0x660 + int(d)) for d in str(n)) for n in range(1, 287)}
    added = 0
    for w in words | {PAUSE.sub("", a) for a in ayahs}:
        got = after(w)
        assert all(g[0] != ".notdef" for g in got), w
        if any(chr(c) in w for c, *_ in RHOMBUS):
            added += 1
        else:
            assert got == before(w), w
    # Glyph names help nobody on a phone.
    small = TTFont(io.BytesIO(data))
    small["post"].formatType = 3.0
    data = dump(small)
    OUT.write_bytes(data)
    print(f"{OUT.name}: {len(data)} bytes, {len(regular.getGlyphOrder())} glyphs, {len(words)} different words the same as before, {added} with an added mark")


if __name__ == "__main__":
    main()
