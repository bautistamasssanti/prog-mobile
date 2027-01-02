"""Writes two files in app/src/main/assets:
- tracks.json: every circuit layout and the seasons it was used.
- laps.json: the pole and the fastest lap of every race.

Run it from the root of the project when a layout changes or there is a new circuit:
    python tools/update_tracks.py

The drawings are from https://github.com/julesr0y/f1-circuits-svg and the laps from https://github.com/f1db/f1db,
both CC BY 4.0.
"""
import csv
import io
import json
import math
import re
import sys
import time
import urllib.request
import zipfile
from collections import Counter, defaultdict
from concurrent.futures import ThreadPoolExecutor
from datetime import date, timedelta
from pathlib import Path

SOURCE = "https://raw.githubusercontent.com/julesr0y/f1-circuits-svg/main"
CALENDAR = "https://api.jolpi.ca/ergast/f1/races/?limit=100&offset="
LAPS = "https://github.com/f1db/f1db/releases/latest/download/f1db-csv.zip"
ASSETS = Path("app/src/main/assets")
# Las Vegas had two circuits in almost the same place
SAME_CIRCUIT = {"vegas": "las-vegas", "las_vegas": "caesars-palace"}
# The only season with two layouts: the second race used the outer one
SINGLE_RACES = {"bahrain-3": "2020-16"}


def download(url):
    request = urllib.request.Request(url, headers={"User-Agent": "MotorsportStats-tracks/1.0"})
    with urllib.request.urlopen(request, timeout=60) as response:
        return response.read()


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
    svg = download(f"{SOURCE}/circuits/minimal/black/{layout_id}.svg").decode()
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


def get_laps():
    """The races of F1DB by (season, round), with the pole, the best qualifying lap if it was another, and the fastest lap."""
    with zipfile.ZipFile(io.BytesIO(download(LAPS))) as database:
        def table(name):
            with database.open(f"f1db-{name}.csv") as file:
                yield from csv.DictReader(io.TextIOWrapper(file, encoding="utf-8"))

        drivers = {row["id"]: row for row in table("drivers")}
        teams = {row["id"]: row["name"] for row in table("constructors")}
        races = {(row["year"], row["round"]): row for row in table("races")}

        def laps(name):
            """The best lap of each driver in each race, and the last one too if it was the pole."""
            for row in table(f"races-{name}"):
                times = [int(row[key]) for key in ("q3Millis", "q2Millis", "q1Millis", "timeMillis") if row.get(key)]
                if times:
                    who = row["driverId"], row["constructorId"]
                    yield (row["year"], row["round"]), (min(times), *who), (times[0], *who) if row["positionNumber"] == "1" else None

        poles, best, fastest = {}, {}, {}
        for race, lap, pole in laps("qualifying-results"):
            best[race] = min(lap, best.get(race, lap))
            if pole:
                poles[race] = pole
        for session in ("qualifying-1-results", "qualifying-2-results"):
            for race, lap, _ in laps(session):
                best[race] = min(lap, best.get(race, lap))
                # The pole was the sum of two laps in the first races of 2005
                if race[0] == "2005" and lap[1] == poles[race][1]:
                    poles[race] = min(lap, poles[race])
        for race, lap, _ in laps("fastest-laps"):
            fastest[race] = min(lap, fastest.get(race, lap))

    shown = {lap[1] for group in (poles, best, fastest) for lap in group.values()}
    surnames = Counter(drivers[driver]["lastName"] for driver in shown)

    def describe(lap):
        driver = drivers[lap[1]]
        name = driver["lastName"]
        return {"millis": lap[0], "driver": f"{driver['firstName'][0]}. {name}" if surnames[name] > 1 else name, "team": teams[lap[2]]}

    result = {}
    for race in poles:  # the next races are in the table too
        row = races[race]
        result[race] = {"season": int(race[0]), "round": int(race[1]), "km": float(row["courseLength"]), "pole": describe(poles[race])}
        if best[race][0] < poles[race][0]:
            result[race]["best"] = describe(best[race])
        if race in fastest:
            result[race]["fastest"] = describe(fastest[race])
        if row["driversChampionshipDecider"] == "true":
            result[race]["isDecider"] = True
        if row["constructorsChampionshipDecider"] == "true":
            result[race]["isTeamDecider"] = True
    return races, result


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

    database, laps = get_laps()
    errors, circuits_with_laps, used_by = [], defaultdict(list), defaultdict(set)
    for race in races:
        season, layouts = int(race["season"]), tracks[race["Circuit"]["circuitId"]]
        found = [l for l in layouts if l.get("race") == f"{season}-{race['round']}"] or [
            l for l in layouts if "race" not in l and any(first <= season <= last for first, last in l["years"])]
        if len(found) != 1:
            errors.append(f"{season} {race['raceName']}: {len(found)} layouts")
            continue
        key = race["season"], race["round"]
        if key not in laps:
            if date.fromisoformat(race["date"]) < date.today() - timedelta(days=7):
                errors.append(f"{season} {race['raceName']}: not in F1DB")
            continue
        used_by[id(found[0])].add(database[key]["circuitLayoutId"])
        found[0].update(turns=int(database[key]["turns"]), isClockwise=database[key]["direction"] == "CLOCKWISE")
        circuits_with_laps[race["Circuit"]["circuitId"]].append(laps[key])
    for circuit_id, layouts in tracks.items():
        for layout in layouts:
            if len(used_by[id(layout)]) > 1:
                errors.append(f"{circuit_id} {layout['years']}: {len(used_by[id(layout)])} layouts of F1DB")
    if errors:
        sys.exit("Nothing was written.\n" + "\n".join(errors))

    described = {race["Circuit"]["circuitId"]: race["Circuit"] for race in races}
    histories = {circuit_id: {"name": described[circuit_id]["circuitName"], "url": described[circuit_id]["url"],
                              "country": described[circuit_id]["Location"]["country"], "races": own}
                 for circuit_id, own in sorted(circuits_with_laps.items())}
    for name, content in (("tracks.json", tracks), ("laps.json", histories)):
        text = json.dumps(content, separators=(",", ":"), ensure_ascii=False)
        (ASSETS / name).write_text(text, encoding="utf-8", newline="\n")
        print(f"{name}: {len(text.encode()) // 1024} KB")
    print(f"{len(races)} races, {len(tracks)} circuits, {len(paths)} layouts")


if __name__ == "__main__":
    main()
