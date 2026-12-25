#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Makes content/assets/map/land.bin, the outline of the land for the Qibla map.

Source: Natural Earth 1:110m land (public domain),
https://github.com/nvkelso/natural-earth-vector/blob/master/geojson/ne_110m_land.geojson

Usage: python3 build_coast.py ne_110m_land.geojson

Format, big endian: for every ring the number of points (u16), then for every point
longitude and latitude in hundredths of a degree (i16 each).
"""
import json
import pathlib
import struct
import sys

out = pathlib.Path(__file__).resolve().parent.parent / "assets/map/land.bin"
rings = []
for feature in json.load(open(sys.argv[1]))["features"]:
    shape = feature["geometry"]
    for polygon in shape["coordinates"] if shape["type"] == "MultiPolygon" else [shape["coordinates"]]:
        rings += polygon
data = b""
for ring in rings:
    points = [(round(x * 100), round(y * 100)) for x, y in ring]
    points = [p for i, p in enumerate(points) if i == 0 or p != points[i - 1]]
    data += struct.pack(">H", len(points)) + b"".join(struct.pack(">hh", *p) for p in points)
out.parent.mkdir(exist_ok=True)
out.write_bytes(data)
print(f"{out.name}: {len(rings)} rings, {len(data)} bytes")
