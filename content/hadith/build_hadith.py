#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Writes ../assets/dua/hadith.tsv from the files that HadeethEnc.com publishes.

Usage: python3 -I build_hadith.py ar.csv en.csv bn.csv
The files: https://hadeethenc.com/en/browse/download/{ar,en,bn}/csv
Text, grade and source are taken over character by character (only a line break is written as \\n). The places of the
words to recite are positions in the unchanged Arabic text; they are found by the words given in choice.tsv.
"""
import csv, io, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "assets", "dua", "hadith.tsv")
SECTIONS = "morning_evening night prayer daily need always".split()


def read(path, code):
    csv.field_size_limit(10**8)
    rows = list(csv.reader(io.StringIO(open(path, encoding="utf-8-sig", newline="").read())))
    head = next(i for i, r in enumerate(rows) if r and r[0] == "id")
    about = "\n".join(c for r in rows[:head] for c in r)
    version = re.search(r"Last update: (\S+) \S+ \((v[\d.]+)\)", about)
    assert f"hadeethenc.com/{code}" in about, path
    return {r[0]: dict(zip(rows[head], r)) for r in rows[head + 1:]}, version[1], version[2]


def plain(s):
    """The letters without signs, and for each the place in s."""
    out, at = [], []
    for i, c in enumerate(s):
        if re.match("[\u0610-\u061a\u064b-\u065f\u0670\u0640\u200c-\u200f]", c): continue
        c = {"أ": "ا", "إ": "ا", "آ": "ا", "ٱ": "ا"}.get(c, c)
        if not ("\u0621" <= c <= "\u064a"): c = " "
        if c == " " and out and out[-1] == " ": continue
        out.append(c); at.append(i)
    return "".join(out), at


def places(text, wanted, qid):
    p, at = plain(text)
    found, start = [], 0
    for part in filter(None, wanted.split(";")):
        a, b = (x.strip() for x in part.split("…"))
        i = p.index(a, start); j = p.index(b, i) + len(b)
        end = at[j - 1] + 1
        while end < len(text) and re.match("[\u0610-\u061a\u064b-\u065f\u0670]", text[end]): end += 1
        found.append(f"{at[i]}-{end}"); start = j
    return ";".join(found)


(ar, ar_day, ar_v), (en, en_day, en_v), (bn, bn_day, bn_v) = (read(p, c) for p, c in zip(sys.argv[1:4], ("ar", "en", "bn")))
keep = lambda s: s.strip().replace("\r\n", "\n").replace("\n", "\\n")
out = []
for line in open(os.path.join(HERE, "choice.tsv"), encoding="utf-8"):
    if line.startswith("#"): continue
    c = line.rstrip("\n").split("|"); assert len(c) == 9, line
    q, section, words = c[0], c[1], c[5]; assert section in SECTIONS
    a, e, b = ar[q], en[q], bn[q]
    col = lambda r, *names: next(r[n] for n in names if n in r)
    text = keep(col(a, "hadith_text_ar", "hadith_text"))
    assert text == keep(e["hadith_text_ar"]) == keep(b["hadith_text_ar"]), q
    fields = [q, section, "-", c[2], c[3], c[4], places(text, words, q), text, keep(e["hadith_text"]), keep(b["hadith_text"]),
              keep(col(a, "grade_ar", "grade")), keep(e["grade"]).strip("[]"), keep(b["grade"]).strip("[]"),
              keep(col(a, "takhrij_ar", "takhrij")).strip("[]"), keep(e["takhrij"]).strip("[]"), keep(b["takhrij"]).strip("[]"), *c[6:9]]
    assert all("\t" not in f for f in fields) and all(fields[:6]) and all(fields[7:16]), q
    out.append("\t".join(fields))
with open(OUT, "w", encoding="utf-8", newline="\n") as f:
    f.write("# Hadiths with supplications and adhkar, unchanged from HadeethEnc.com\n"
            "# source: https://hadeethenc.com\n"
            f"# version: ar {ar_v} ({ar_day}); en {en_v} ({en_day}); bn {bn_v} ({bn_day})\n"
            "# licence: HadeethEnc.com, Terms and Policies: may be downloaded and republished unchanged, with publisher, source and version\n"
            "# columns: id, section, scholar's review, label bn en ar (the app's), words to recite (places in the Arabic), text ar en bn, grade ar en bn, collected by ar en bn, note bn en ar (the app's)\n"
            '# scholar\'s review: "-" until a qualified scholar has reviewed the row, then "name; yyyy-mm-dd"\n')
    f.write("\n".join(out) + "\n")
print(len(out))
