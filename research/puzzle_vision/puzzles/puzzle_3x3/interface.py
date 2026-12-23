"""3x3 cube as a Puzzle: state of the facelets, photos and labels.

Colors are given as the face whose center has them (WCA orientation: white up, green front).
Photos: one per face, file names and orientation in data/raw/README.md (PHOTO_TOP).
"""

from enum import IntEnum
from pathlib import Path
from typing import Self

from puzzle_vision.config import PUZZLE_3X3
from puzzle_vision.puzzles.base import UNKNOWN, Puzzle
from puzzle_vision.puzzles.geometry import Point, center, grid_order
from puzzle_vision.puzzles.puzzle_3x3.layout import FACELETS_PER_FACE, Face, face_view
from puzzle_vision.puzzles.puzzle_3x3.mechanics import (
    Defect,
    Move,
    apply_move,
    defects,
    parse_moves,
)

type Facelets = str  # Kociemba's facelet string: URFDLB letters, UNSET for an unknown color

UNSET = "-"
SOLVED: Facelets = "".join(face.name * FACELETS_PER_FACE for face in Face)

COLOR: dict[Face, str] = {
    Face.U: "white",
    Face.R: "red",
    Face.F: "green",
    Face.D: "yellow",
    Face.L: "orange",
    Face.B: "blue",
}

# Face at the top of the photo of each face
PHOTO_TOP: dict[Face, Face] = {
    Face.U: Face.B,
    Face.R: Face.U,
    Face.F: Face.U,
    Face.D: Face.R,
    Face.L: Face.U,
    Face.B: Face.U,
}


class Puzzle3x3(Puzzle[Move]):
    """Colors of the 54 facelets; any of them may not be assigned yet.

    Colors can be set one by one; defects() checks everything checkable so far.
    """

    type = PUZZLE_3X3
    faces = Face
    # order fixed: it matches the weights of trained models
    classes = ("face", "white", "green", "orange", "blue", "red", "yellow")

    @classmethod
    def cell_count(cls, face: IntEnum) -> int:
        return FACELETS_PER_FACE

    @classmethod
    def value(cls, label: str) -> Face:
        return _FACE_OF_COLOR[label]

    @classmethod
    def photo_face(cls, file_name: str) -> Face:
        """'1_white.jpg' -> U"""
        return cls.value(Path(file_name).stem.split("_")[1])

    @classmethod
    def locate(cls, face: IntEnum, polygons: list[list[Point]]) -> list[int]:
        """Stickers sorted into rows and columns of the photo, PHOTO_TOP[face] at the top"""
        if len(polygons) != FACELETS_PER_FACE:
            raise ValueError(f"expected {FACELETS_PER_FACE} stickers, got {len(polygons)}")
        order = grid_order([center(polygon) for polygon in polygons])
        indices = [0] * FACELETS_PER_FACE
        for index, i in zip(face_view(Face(face), PHOTO_TOP[Face(face)]), order, strict=True):
            indices[i] = index
        return indices

    @classmethod
    def parse_moves(cls, moves: str) -> list[Move]:
        """WCA notation, e.g. "R U2 F'" -> [(R, 1), (U, 2), (F, 3)]"""
        return parse_moves(moves)

    @classmethod
    def solved(cls) -> Self:
        return cls.from_facelets(SOLVED)

    @classmethod
    def from_facelets(cls, facelets: Facelets) -> Self:
        state = cls()
        if len(facelets) != len(state._values):
            raise ValueError(f"expected {len(state._values)} facelets, got {len(facelets)}")
        for i, letter in enumerate(facelets):
            if letter == UNSET:
                continue
            if letter not in Face.__members__:
                raise ValueError(f"invalid facelet {letter!r} at {i}")
            state._values[i] = Face[letter]
        return state

    def __str__(self) -> Facelets:
        return "".join(UNSET if v == UNKNOWN else Face(v).name for v in self._values)

    def get(self, face: IntEnum, index: int) -> Face | None:
        value = super().get(face, index)
        return None if value is None else Face(value)

    def defects(self) -> list[Defect]:
        """Everything wrong that can be detected with the colors set so far, see mechanics"""
        return defects(self._values)

    def _apply_move(self, move: Move) -> None:
        self._values = apply_move(self._values, move)


_FACE_OF_COLOR = {color: face for face, color in COLOR.items()}
