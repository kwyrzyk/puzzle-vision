"""State of a puzzle, base class of all puzzle types.

Each face of a puzzle is photographed on its own and has a fixed set of cells; a cell holds a
value (a sticker color, a dial hour). A state holds the values of all cells, any of them may be
unknown, so a state can be filled photo by photo and compared with the scrambled puzzle.
How cells are laid out on a face, and so found on a photo, depends on the puzzle.

A cell is given by its face and its index on the face, 0..cell_count(face) - 1; the numbering
on a face is defined by the puzzle.
"""

from abc import ABC, abstractmethod
from collections.abc import Sequence
from enum import Enum, IntEnum
from itertools import accumulate
from typing import ClassVar, NamedTuple, Self

import numpy as np

from puzzle_vision.puzzles.geometry import Point

UNKNOWN = -1


class Cell(NamedTuple):
    face: IntEnum
    index: int  # on the face, 0..cell_count(face) - 1


class Puzzle[Move](ABC):
    """Values of the cells of all faces; subclasses describe one puzzle type.

    Move: one parsed move of the puzzle's notation.
    """

    type: ClassVar[str]  # 'type' in metadata/puzzles.csv
    faces: ClassVar[type[IntEnum]]  # faces in state order
    # CVAT labels, also YOLO classes in this order: the outline first, then cell values
    classes: ClassVar[tuple[str, ...]]

    __hash__ = None  # type: ignore[assignment]

    def __init__(self) -> None:
        self._values = np.full(self._offset(len(self.faces)), UNKNOWN, dtype=np.int8)

    # Description of the puzzle type

    @classmethod
    @abstractmethod
    def cell_count(cls, face: IntEnum) -> int:
        """Number of cells of the face"""

    @classmethod
    def outline_label(cls) -> str:
        return cls.classes[0]

    @classmethod
    @abstractmethod
    def value(cls, label: str) -> int:
        """Cell value of a CVAT label of a cell"""

    @classmethod
    @abstractmethod
    def photo_face(cls, file_name: str) -> IntEnum:
        """Face on the photo"""

    @classmethod
    @abstractmethod
    def locate(cls, face: IntEnum, polygons: list[list[Point]]) -> list[int]:
        """Index on the face of each region on a photo of the face, in the order of polygons.

        ValueError if the regions do not fit the cells of the face.
        """

    @classmethod
    @abstractmethod
    def parse_moves(cls, moves: str) -> list[Move]:
        """Moves in WCA notation of the puzzle; ValueError on an invalid move"""

    # States

    @classmethod
    @abstractmethod
    def solved(cls) -> Self: ...

    @classmethod
    def from_scramble(cls, scramble: str) -> Self:
        state = cls.solved()
        state.apply(scramble)
        return state

    def apply(self, moves: str) -> None:
        """Apply moves in WCA notation, e.g. a scramble; all values must be known"""
        if not self.is_complete():
            raise ValueError("all cells must be known before moves")
        for move in self.parse_moves(moves):
            self._apply_move(move)

    @abstractmethod
    def _apply_move(self, move: Move) -> None: ...

    @abstractmethod
    def defects(self) -> Sequence[Enum]:
        """Everything wrong that can be detected with the values set so far"""

    def __eq__(self, other: object) -> bool:
        return (
            isinstance(other, Puzzle)
            and type(other) is type(self)
            and np.array_equal(self._values, other._values)
        )

    def set(self, face: IntEnum, index: int, value: int) -> None:
        self._values[self._position(face, index)] = value

    def get(self, face: IntEnum, index: int) -> int | None:
        value = self._values[self._position(face, index)]
        return None if value == UNKNOWN else int(value)

    def is_complete(self) -> bool:
        return bool(np.all(self._values != UNKNOWN))

    def differences(self, other: Self) -> list[Cell]:
        """Cells with known values in both states, but different"""
        known = (self._values != UNKNOWN) & (other._values != UNKNOWN)
        return [
            self._cell(i) for i in np.flatnonzero(known & (self._values != other._values)).tolist()
        ]

    # Position of a cell in the state: faces in order, cells of a face by index

    @classmethod
    def _offset(cls, face: int) -> int:
        """Position of the first cell of the face; len(faces) -> number of all cells"""
        return [0, *accumulate(cls.cell_count(f) for f in cls.faces)][face]

    def _position(self, face: IntEnum, index: int) -> int:
        if not 0 <= index < self.cell_count(face):
            raise ValueError(f"cell index out of range: {index}")
        return self._offset(face) + index

    def _cell(self, position: int) -> Cell:
        face = next(f for f in reversed(self.faces) if self._offset(f) <= position)
        return Cell(face, position - self._offset(face))
