#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Writes the Bengali sura names from Wikidata labels (CC0 1.0).

Usage: python3 -I build_suras_bn.py entities.json
entities.json: the "entities" of wbgetentities (labels, claims, info) for all items that are an instance of surah (Q234262).
A label is taken only if number and Arabic name agree with Tanzil. The leading word "sura" is taken off, because the
app writes the names without it, and the few spellings in suras.bn.corrections.tsv replace the label.
"""
import json, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
XML = os.path.join(HERE, "..", "assets", "tanzil", "quran-data.xml")
OUT = os.path.join(HERE, "..", "assets", "names", "suras.bn.tsv")


def plain(s):
    s = re.sub("[\u064b-\u065f\u0670\u0640]", "", s)
    for a, b in (("أ", "ا"), ("إ", "ا"), ("آ", "ا"), ("ٱ", "ا"), ("ى", "ي")):
        s = s.replace(a, b)
    return s.replace("سورة", "").strip()


entities = json.load(open(sys.argv[1], encoding="utf-8"))
by_number = {}
for qid, e in entities.items():
    numbers = {v["datavalue"]["value"] for p in ("P31", "P361") for c in e["claims"].get(p, []) for v in c.get("qualifiers", {}).get("P1545", [])}
    assert len(numbers) == 1, qid
    n = int(numbers.pop())
    assert n not in by_number, n
    by_number[n] = (qid, e)
assert sorted(by_number) == list(range(1, 115))

fixes = {int(n): (a, b) for n, a, b in (l.rstrip("\n").split("\t") for l in open(os.path.join(HERE, "suras.bn.corrections.tsv"), encoding="utf-8") if l[0] != "#")}
names, origin = [], []
for m in re.finditer(r"<sura ([^>]*)/>", open(XML, encoding="utf-8").read()):
    t = dict(re.findall(r'(\w+)="([^"]*)"', m[1]))
    qid, e = by_number[int(t["index"])]
    assert plain(e["labels"]["ar"]["value"]) == plain(t["name"]), t["index"]
    label = e["labels"]["bn"]["value"]
    name = label.removeprefix("সূরা ").strip()
    if int(t["index"]) in fixes:
        old, new = fixes[int(t["index"])]
        assert name in (old, new), name
        name = new
    names.append("|".join((t["index"], t["name"], t["tname"], name)))
    origin.append("\t".join((t["index"], qid, str(e["lastrevid"]), label)))

os.makedirs(os.path.dirname(OUT), exist_ok=True)
with open(OUT, "w", encoding="utf-8") as f:
    f.write("# Bengali names of the 114 suras\n"
            "# source: Wikidata, Bengali labels of the items that are an instance of surah (Q234262); 10 spellings from the article titles of the Bengali Wikipedia; see content/names/\n"
            "# licence: CC0 1.0\n"
            "# checked by: content/names/build_suras_bn.py (number and Arabic name against Tanzil). The spelling was compared with the list in the Bengali Wikipedia on 2026-12-26; no scholar or language editor has reviewed it.\n")
    f.write("\n".join(names) + "\n")
with open(os.path.join(HERE, "suras.bn.origin.tsv"), "w", encoding="utf-8") as f:
    f.write("number\titem\trevision\tlabel as published\n" + "\n".join(origin) + "\n")
