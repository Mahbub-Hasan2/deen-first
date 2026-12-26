#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Writes ../assets/dua/hadith.tsv and ../assets/dua/parts.tsv from the files that HadeethEnc.com publishes.

Usage: python3 -I build_hadith.py ar.csv en.csv bn.csv
The files: https://hadeethenc.com/en/browse/download/{ar,en,bn}/csv
Text, grade and source are taken over character by character (only a line break is written as \\n). The places of the
words to recite are positions in the unchanged Arabic text; they are found by the words given in choice.tsv. parts.tsv holds what is read directly: the words themselves and their
translation, again only as places in the unchanged texts, so that nothing can be reworded on the way.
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


def letters(s):
    """A few Bengali letters can be written as one sign or as two; both are the same here. With the place of each sign."""
    two = {"\u09dc": "\u09a1\u09bc", "\u09dd": "\u09a2\u09bc", "\u09df": "\u09af\u09bc"}
    signs = [(t, i) for i, c in enumerate(s) for t in two.get(c, c)]
    return "".join(t for t, _ in signs), [i for _, i in signs]


def exact(text, wanted):
    """The same for a translation: its exact words, with the full stop that closes them."""
    t, at = letters(text)
    a, _, b = (letters(x.strip())[0] for x in wanted.partition("…"))
    assert a in t, a
    i = t.index(a); end = i + len(a)
    if b:
        assert b in t[end:], b
        end = t.index(b, end) + len(b)
        if t[end:end + 1] in ("।", ".", "!"): end += 1
    return f"{at[i]}-{at[end - 1] + 1}"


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


SAID = lambda r: keep(r.get("hadith_text_ar") or r["hadith_text"]).replace("\\n", "\n")
MEANT = lambda r: keep(r["hadith_text"]).replace("\\n", "\n")
chosen, parts = {l.split("\t")[0] for l in out}, []
for line in open(os.path.join(HERE, "parts.tsv"), encoding="utf-8"):
    if line.startswith("#"): continue
    c = line.rstrip("\n").split("|"); assert len(c) == 7 and c[0] in chosen and int(c[1]) >= 0, line
    assert c[2] in ("-", "morning", "evening", "morning_begins", "enter", "leave") and bool(c[3]) != bool(c[6]), line
    row = c[:3]
    for code, words, rows in (("ar", c[3], ar), ("bn", c[4], bn), ("en", c[5], en)):
        if not words: row.append(""); continue
        q, words = words[1:].split(":", 1) if words[0] == "@" else (c[0], words)
        text = (SAID if code == "ar" else MEANT)(rows[q])
        place = places(text, words, q) if code == "ar" else exact(text, words)
        # Words of another hadith are written out with its number; the others are places in the text beside them.
        row.append(place if q == c[0] else f"{q}:{text[int(place.split('-')[0]):int(place.split('-')[1])]}")
    assert not any("\t" in f or "\n" in f for f in row), line
    parts.append("\t".join(row + [c[6]]))
assert {p.split("\t")[0] for p in parts} == chosen
with open(os.path.join(HERE, "..", "assets", "dua", "parts.tsv"), "w", encoding="utf-8", newline="\n") as f:
    f.write("# What is said in the hadiths of hadith.tsv, for reading it directly. The words are places in the unchanged texts there.\n"
            "# columns: hadith, how often (0: not named), when, Arabic, Bengali, English, passage of the Quran\n"
            "# Arabic, Bengali, English: from-to, or the number of another hadith of HadeethEnc.com and the words as they stand there\n")
    f.write("\n".join(parts) + "\n")
print(len(parts))
