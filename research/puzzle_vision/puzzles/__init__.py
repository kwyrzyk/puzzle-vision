"""Puzzle models: the Puzzle base class and one subpackage per puzzle type."""

from puzzle_vision.puzzles.base import UNKNOWN, Cell, Puzzle
from puzzle_vision.puzzles.geometry import Point
from puzzle_vision.puzzles.puzzle_3x3 import Puzzle3x3
from puzzle_vision.puzzles.puzzle_clock import PuzzleClock

# All puzzle types, by 'type' in metadata/puzzles.csv
PUZZLES: dict[str, type[Puzzle]] = {puzzle.type: puzzle for puzzle in (Puzzle3x3, PuzzleClock)}

__all__ = ["PUZZLES", "UNKNOWN", "Cell", "Point", "Puzzle", "Puzzle3x3", "PuzzleClock"]
