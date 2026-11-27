import csv
from pathlib import Path

import pytest

from puzzle_vision.puzzles import Point
from puzzle_vision.puzzles.puzzle_clock import (
    Defect,
    Face,
    PuzzleClock,
)

# States drawn by TNoodle (WCA scramble program) on its scramble sheets, hours row by row
TNOODLE = Path(__file__).parent / "fixtures" / "tnoodle_clock.csv"
with TNOODLE.open(newline="") as f:
    TNOODLE_STATES = [
        (row["scramble"], f"{row['front']} | {row['back']}") for row in csv.DictReader(f)
    ]

SOLVED = "12 12 12 12 12 12 12 12 12 | 12 12 12 12 12 12 12 12 12"


def test_parse_moves() -> None:
    assert PuzzleClock.parse_moves("UR3+ ALL2- y2 D0+") == [("UR", 3), ("ALL", -2), None, ("D", 0)]


@pytest.mark.parametrize("moves", ["UR7+", "UR3", "X1+", "y", "ur3+"])
def test_invalid_moves(moves: str) -> None:
    with pytest.raises(ValueError):
        PuzzleClock.parse_moves(moves)


@pytest.mark.parametrize("label", ["0", "13", "x"])
def test_invalid_hour(label: str) -> None:
    with pytest.raises(ValueError):
        PuzzleClock.value(label)


def test_value() -> None:
    assert [PuzzleClock.value(str(hour)) for hour in (1, 11, 12)] == [1, 11, 0]


def test_photo_face() -> None:
    assert PuzzleClock.photo_face("2_back.jpg") is Face.BACK


def test_locate() -> None:
    # dials of the bottom row, the top row and the middle row, each from the right
    squares: list[list[Point]] = [
        [(x, y), (x + 1, y), (x + 1, y + 1), (x, y + 1)] for y in (2, 0, 1) for x in (2, 1, 0)
    ]
    assert PuzzleClock.locate(Face.FRONT, squares) == [8, 7, 6, 2, 1, 0, 5, 4, 3]
    with pytest.raises(ValueError):
        PuzzleClock.locate(Face.FRONT, squares[:-1])


def test_solved() -> None:
    assert str(PuzzleClock.solved()) == SOLVED
    assert str(PuzzleClock()) == " | ".join(["- - - - - - - - -"] * 2)


@pytest.mark.parametrize(
    ("move", "expected"),
    [
        # 2x2 block of the pin on the front, its corner the other way on the back (mirrored)
        ("UR1+", "12 1 1 12 1 1 12 12 12 | 11 12 12 12 12 12 12 12 12"),
        ("DL2-", "12 12 12 10 10 12 10 10 12 | 12 12 12 12 12 12 12 12 2"),
        ("U1+", "1 1 1 1 1 1 12 12 12 | 11 12 11 12 12 12 12 12 12"),
        ("ALL1+", "1 1 1 1 1 1 1 1 1 | 11 12 11 12 12 12 11 12 11"),
        ("y2", SOLVED),
        ("UR1+ y2", "11 12 12 12 12 12 12 12 12 | 12 1 1 12 1 1 12 12 12"),
    ],
)
def test_moves(move: str, expected: str) -> None:
    assert str(PuzzleClock.from_scramble(move)) == expected


@pytest.mark.parametrize(("scramble", "expected"), TNOODLE_STATES)
def test_scrambles_match_tnoodle(scramble: str, expected: str) -> None:
    assert str(PuzzleClock.from_scramble(scramble)) == expected


@pytest.mark.parametrize(("scramble", "_"), TNOODLE_STATES)
def test_scrambled_has_no_defects(scramble: str, _: str) -> None:
    assert PuzzleClock.from_scramble(scramble).defects() == []


def test_moves_need_all_dials() -> None:
    with pytest.raises(ValueError):
        PuzzleClock().apply("UR1+")


def test_corner_defect() -> None:
    state = PuzzleClock()
    state.set(Face.FRONT, 0, 3)  # UL on the front is UR on the back
    state.set(Face.BACK, 0, 9)  # any value: other corner
    assert state.defects() == []
    state.set(Face.BACK, 2, 9)
    assert state.defects() == []
    state.set(Face.BACK, 2, 8)
    assert state.defects() == [Defect.CORNERS]


def test_differences() -> None:
    state = PuzzleClock.from_scramble("UR1+")
    state.set(Face.BACK, 4, 5)
    assert state.differences(PuzzleClock.from_scramble("UR1+")) == [(Face.BACK, 4)]
