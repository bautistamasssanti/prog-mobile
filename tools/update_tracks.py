"""Writes app/src/main/assets/tracks.json: every circuit layout and the seasons it was used.

Run it from the root of the project when a layout changes or there is a new circuit:
    python tools/update_tracks.py

The drawings are from https://github.com/julesr0y/f1-circuits-svg (CC BY 4.0).
"""
import json
import math
import re
import sys
import time
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

SOURCE = "https://raw.githubusercontent.com/julesr0y/f1-circuits-svg/main"
CALENDAR = "https://api.jolpi.ca/ergast/f1/races/?limit=100&offset="
OUTPUT = Path("app/src/main/assets/tracks.json")
# Las Vegas had two circuits in almost the same place
SAME_CIRCUIT = {"vegas": "las-vegas", "las_vegas": "caesars-palace"}
# The only season with two layouts: the second race used the outer one
SINGLE_RACES = {"bahrain-3": "2020-16"}


def download(url):
    request = urllib.request.Request(url, headers={"User-Agent": "MotorsportStats-tracks/1.0"})
    with urllib.request.urlopen(request, timeout=20) as response:
        return response.read().decode()


def get_races():
    races, total = [], 1
    while len(races) < total:
        page = json.loads(download(CALENDAR + str(len(races))))["MRData"]
        total = int(page["total"])
        races += page["RaceTable"]["Races"]
        time.sleep(0.5)  # the API allows 4 requests per second
    return races


def parse_seasons(text):
    seasons = set()
    for part in text.split(","):
        first, _, last = part.strip().partition("-")
        seasons |= set(range(int(first), int(last or first) + 1))
    return seasons


def join_years(seasons, others):
    """A gap without races does not cut the range, a gap with another layout does."""
    ranges = []
    for season in sorted(seasons):
        if ranges and not others & set(range(ranges[-1][1] + 1, season)):
            ranges[-1][1] = season
        else:
            ranges.append([season, season])
    return ranges


def get_path(layout_id):
    svg = download(f"{SOURCE}/circuits/minimal/black/{layout_id}.svg")
    path = re.findall(r'\bd="([^"]+)"', svg)
    assert len(path) == 1, f"{layout_id} has {len(path)} lines"
    return re.sub(r"-?\d+\.\d+", lambda number: f"{float(number[0]):.1f}".removesuffix(".0"), path[0])


def find_circuit(circuits, race):
    circuit = race["Circuit"]
    if circuit["circuitId"] in SAME_CIRCUIT:
        return next(c for c in circuits if c["id"] == SAME_CIRCUIT[circuit["circuitId"]])
    latitude, longitude = float(circuit["Location"]["lat"]), float(circuit["Location"]["long"])
    return min(circuits, key=lambda c: math.hypot(
        c["latitude"] - latitude, (c["longitude"] - longitude) * math.cos(math.radians(latitude))))


def main():
    circuits, races = json.loads(download(f"{SOURCE}/circuits.json")), get_races()
    last_season = max(int(race["season"]) for race in races)
    used = {race["Circuit"]["circuitId"]: find_circuit(circuits, race) for race in races}
    layout_ids = [layout["layoutId"] for circuit in used.values() for layout in circuit["layouts"]]
    with ThreadPoolExecutor(6) as pool:
        paths = dict(zip(layout_ids, pool.map(get_path, layout_ids)))

    tracks = {}
    for circuit_id, circuit in sorted(used.items()):
        seasons = {layout["layoutId"]: parse_seasons(layout["seasons"]) for layout in circuit["layouts"]}
        tracks[circuit_id] = []
        for layout_id, own in seasons.items():
            others = set().union(*(s for other, s in seasons.items() if other != layout_id and other not in SINGLE_RACES))
            layout = {"years": join_years(own, others), "isCurrent": max(own) >= last_season, "path": paths[layout_id]}
            if layout_id in SINGLE_RACES:
                layout["race"] = SINGLE_RACES[layout_id]
            tracks[circuit_id].append(layout)

    errors = []
    for race in races:
        season, layouts = int(race["season"]), tracks[race["Circuit"]["circuitId"]]
        found = [l for l in layouts if l.get("race") == f"{season}-{race['round']}"] or [
            l for l in layouts if "race" not in l and any(first <= season <= last for first, last in l["years"])]
        if len(found) != 1:
            errors.append(f"{season} {race['raceName']}: {len(found)} layouts")
    if errors:
        sys.exit("Nothing was written.\n" + "\n".join(errors))

    OUTPUT.write_text(json.dumps(tracks, separators=(",", ":")), encoding="utf-8", newline="\n")
    print(f"{len(races)} races, {len(tracks)} circuits, {len(paths)} layouts, {OUTPUT.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
