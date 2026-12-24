"""Rubik's Clock as a Puzzle: hours of the dials, photos and labels.

Photos: one per face, both with 12 at the top (data/raw/README.md); labels are hours '1'..'12'.
"""

from enum import IntEnum
from pathlib import Path
from typing import Self

from puzzle_vision.config import PUZZLE_CLOCK
from puzzle_vision.puzzles.base import UNKNOWN, Puzzle
from puzzle_vision.puzzles.geometry import Point, center, grid_order
from puzzle_vision.puzzles.puzzle_clock.layout import DIALS_PER_FACE, HOURS, Face
from puzzle_vision.puzzles.puzzle_clock.mechanics import (
    Defect,
    Move,
    apply_move,
    defects,
    parse_moves,
)


class PuzzleClock(Puzzle[Move]):
    """Hours of the 18 dials; any of them may not be read yet. Solved = all 12."""

    type = PUZZLE_CLOCK
    faces = Face
    classes = ("clock", *(str(hour) for hour in range(1, HOURS + 1)))

    @classmethod
    def cell_count(cls, face: IntEnum) -> int:
        return DIALS_PER_FACE

    @classmethod
    def value(cls, label: str) -> int:
        """Hour label '1'..'12' -> 1..11, 0"""
        hour = int(label)
        if not 1 <= hour <= HOURS:
            raise ValueError(f"invalid hour: {label!r}")
        return hour % HOURS

    @classmethod
    def photo_face(cls, file_name: str) -> Face:
        """'1_front.jpg' -> FRONT"""
        return Face[Path(file_name).stem.split("_")[1].upper()]

    @classmethod
    def locate(cls, face: IntEnum, polygons: list[list[Point]]) -> list[int]:
        """Dials in reading order of the photo: both faces are photographed with 12 at the top"""
        if len(polygons) != DIALS_PER_FACE:
            raise ValueError(f"expected {DIALS_PER_FACE} dials, got {len(polygons)}")
        indices = [0] * DIALS_PER_FACE
        for index, i in enumerate(grid_order([center(polygon) for polygon in polygons])):
            indices[i] = index
        return indices

    @classmethod
    def parse_moves(cls, moves: str) -> list[Move]:
        """WCA notation, e.g. "UR3+ ALL2- y2" -> [("UR", 3), ("ALL", -2), None]"""
        return parse_moves(moves)

    @classmethod
    def solved(cls) -> Self:
        state = cls()
        state._values[:] = 0
        return state

    def __str__(self) -> str:
        """Hours, front then back, row by row; '-' for unknown"""
        hours = ["-" if v == UNKNOWN else str(v or HOURS) for v in self._values.tolist()]
        return " | ".join(" ".join(hours[i : i + DIALS_PER_FACE]) for i in (0, DIALS_PER_FACE))

    def defects(self) -> list[Defect]:
        """Corners read on both faces that cannot be the same wheel, see mechanics"""
        return defects(self._values)

    def _apply_move(self, move: Move) -> None:
        self._values = apply_move(self._values, move)
