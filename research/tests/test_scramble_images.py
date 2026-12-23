"""metadata/scrambles.csv and metadata/scramble_images.csv (scramble OCR set)"""

import csv
import itertools
import re

import pytest

from puzzle_vision.config import (
    PUZZLE_3X3,
    PUZZLE_CLOCK,
    PUZZLE_TYPES,
    RAW_METADATA_DIR,
    RAW_SCRAMBLES_DIR,
)
from puzzle_vision.puzzles.puzzle_3x3 import Puzzle3x3
from puzzle_vision.puzzles.puzzle_clock import PuzzleClock

SETS = "ABCDEFGHIJKLMNOPQRSTUVWXY"
NUMBERS = ("1", "2", "3", "4", "5", "E1", "E2")
KIND_SETS = {"sheet": SETS[:15], "scramble": SETS[15:20], "timer": SETS[20:]}
EXTENSIONS = {"photo": "jpg", "screenshot": "png"}
# TNoodle Clock: always these 15 tokens, only the amount (0-6) and its sign vary
CLOCK_TEMPLATE = [
    "UR",
    "DR",
    "DL",
    "UL",
    "U",
    "R",
    "D",
    "L",
    "ALL",
    "y2",
    "U",
    "R",
    "D",
    "L",
    "ALL",
]


def read_csv(name: str) -> list[dict[str, str]]:
    with (RAW_METADATA_DIR / name).open(newline="") as f:
        return list(csv.DictReader(f))


SCRAMBLES = read_csv("scrambles.csv")
IMAGES = read_csv("scramble_images.csv")


def test_scrambles_are_all_sets_of_both_types() -> None:
    keys = [(row["type"], row["set"], row["number"]) for row in SCRAMBLES]
    assert sorted(keys) == sorted(itertools.product(PUZZLE_TYPES, SETS, NUMBERS))


def test_3x3_scrambles_are_tnoodle_like() -> None:
    for row in SCRAMBLES:
        if row["type"] != PUZZLE_3X3:
            continue
        moves = Puzzle3x3.parse_moves(row["scramble"])  # ValueError on an invalid move
        assert 16 <= len(moves) <= 21, row
        assert all(a[0] != b[0] for a, b in itertools.pairwise(moves)), row


def test_clock_scrambles_follow_the_template() -> None:
    for row in SCRAMBLES:
        if row["type"] != PUZZLE_CLOCK:
            continue
        PuzzleClock.parse_moves(row["scramble"])  # ValueError on an invalid move
        pins = [re.sub(r"[0-6][+-]$", "", token) for token in row["scramble"].split()]
        assert pins == CLOCK_TEMPLATE, row


def test_image_names_are_unique_and_tell_the_item() -> None:
    names = [row["file"] for row in IMAGES]
    assert len(names) == len(set(names))
    for row in IMAGES:
        item = row["set"] + (f"-{row['number']}" if row["number"] else "")
        stem = f"{row['type']}_{row['kind']}_{item}"
        assert row["file"] == f"{stem}.{EXTENSIONS[row['source']]}", row


def test_images_point_to_scrambles() -> None:
    cameras = {row["camera_id"] for row in read_csv("cameras.csv")}
    for row in IMAGES:
        assert row["type"] in PUZZLE_TYPES, row
        assert row["set"] in KIND_SETS[row["kind"]], row
        # a whole sheet has no number (all 7 scrambles), the rest one scramble
        assert (row["number"] in NUMBERS) != (row["kind"] == "sheet"), row
        assert (row["layout"] in "12345" and row["layout"] != "") == (row["kind"] == "timer"), row
        assert (row["camera_id"] in cameras) == (row["source"] == "photo"), row


def test_every_item_has_a_photo_and_a_screenshot() -> None:
    items: dict[tuple[str, ...], set[str]] = {}
    for row in IMAGES:
        key = (row["type"], row["kind"], row["set"], row["number"], row["layout"])
        items.setdefault(key, set()).add(row["source"])
    assert all(sources == set(EXTENSIONS) for sources in items.values())
    # the whole plan: 15 sheets, 35 single scrambles, 35 timer scrambles per type
    for puzzle in PUZZLE_TYPES:
        kinds = [key[1] for key in items if key[0] == puzzle]
        assert sorted(kinds) == ["scramble"] * 35 + ["sheet"] * 15 + ["timer"] * 35, puzzle


def test_visible_moves_belong_to_the_scramble() -> None:
    truth = {(r["type"], r["set"], r["number"]): r["scramble"].split() for r in SCRAMBLES}
    for row in IMAGES:
        if not row["visible"]:
            continue
        assert row["number"], f"{row['file']}: visible only for a single scramble"
        visible = row["visible"].split()
        moves = truth[row["type"], row["set"], row["number"]]
        assert any(moves[i : i + len(visible)] == visible for i in range(len(moves))), (
            f"{row['file']}: visible moves are not a run of the scramble"
        )


@pytest.mark.skipif(not RAW_SCRAMBLES_DIR.is_dir(), reason="scramble images not pulled")
def test_every_image_exists() -> None:
    assert {p.name for p in RAW_SCRAMBLES_DIR.iterdir()} == {row["file"] for row in IMAGES}
