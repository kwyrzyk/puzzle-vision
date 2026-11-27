import math
from pathlib import Path
import random

import pytest

from puzzle_vision.annotations import Region, parse_cvat, set_photo
from puzzle_vision.puzzles.geometry import Point, grid_order
from puzzle_vision.puzzles.puzzle_3x3 import (
    FACELETS_PER_FACE,
    UNSET,
    Face,
    Puzzle3x3,
)
from puzzle_vision.puzzles.puzzle_clock import Face as ClockFace
from puzzle_vision.puzzles.puzzle_clock import PuzzleClock

FIXTURE_3X3 = Path(__file__).parent / "fixtures" / "cvat_3x3.xml"
FIXTURE_CLOCK = Path(__file__).parent / "fixtures" / "cvat_clock.xml"


def test_parse_cvat_3x3() -> None:
    photo, empty = parse_cvat(FIXTURE_3X3, Puzzle3x3)
    assert (photo.cube_id, photo.file_name, photo.size) == ("cube_0001", "1_white.jpg", (300, 300))
    assert (photo.face, len(photo.regions)) == (Face.U, 9)
    assert photo.regions[0] == Region("green", [(200, 100), (300, 100), (300, 200), (200, 200)])
    assert photo.outlines == [[(0, 0), (300, 0), (300, 300), (0, 300)]]
    assert (empty.file_name, empty.face, empty.regions) == ("2_green.jpg", Face.F, [])
    assert empty.outlines == []


def test_parse_cvat_clock() -> None:
    front, back = parse_cvat(FIXTURE_CLOCK, PuzzleClock)
    assert (front.cube_id, front.file_name, front.face) == (
        "cube_0001",
        "1_front.jpg",
        ClockFace.FRONT,
    )
    assert front.regions[0] == Region("3", [(0, 0), (100, 0), (100, 100), (0, 100)])
    assert front.outlines == [[(0, 0), (300, 0), (300, 300), (0, 300)]]
    assert (back.face, len(back.regions)) == (ClockFace.BACK, 9)


def test_region_center() -> None:
    assert Region("white", [(0, 0), (4, 0), (4, 2), (0, 2)]).center == (2, 1)


def skewed_grid(angle: float) -> list[Point]:
    """3x3 sticker centers rotated by angle (radians), lower rows wider (perspective)"""
    cos, sin = math.cos(angle), math.sin(angle)
    points = []
    for row in range(3):
        for col in range(3):
            x, y = (col - 1) * (100 + 10 * row), (row - 1) * 100
            points.append((x * cos - y * sin, x * sin + y * cos))
    return points


@pytest.mark.parametrize("angle", [0.0, 0.2, -0.2])
def test_grid_order(angle: float) -> None:
    points = skewed_grid(angle)
    shuffled = list(range(9))
    random.Random(0).shuffle(shuffled)
    order = grid_order([points[i] for i in shuffled])
    assert [shuffled[i] for i in order] == list(range(9))


@pytest.mark.parametrize("count", [0, 1, 8, 10])
def test_grid_needs_square_grid(count: int) -> None:
    with pytest.raises(ValueError):
        grid_order((skewed_grid(0) * 2)[:count])


def test_set_photo_3x3() -> None:
    state = Puzzle3x3()
    set_photo(state, parse_cvat(FIXTURE_3X3, Puzzle3x3)[0])
    after_r = str(Puzzle3x3.from_scramble("R"))
    assert str(state) == after_r[:FACELETS_PER_FACE] + UNSET * 45


def test_set_photo_clock() -> None:
    state = PuzzleClock()
    for image in parse_cvat(FIXTURE_CLOCK, PuzzleClock):
        set_photo(state, image)
    assert str(state) == "3 8 2 5 12 8 8 12 9 | 10 9 9 9 12 6 3 2 4"


def test_set_photo_needs_all_cells_3x3() -> None:
    with pytest.raises(ValueError):
        set_photo(Puzzle3x3(), parse_cvat(FIXTURE_3X3, Puzzle3x3)[1])
