"""Mechanics of the Rubik's Clock: moves and which states they can reach.

A move in WCA notation, e.g. UR3+: the letters name the pins out on the front (U = UL and UR,
ALL = all four, ...), 3 the hours turned, + clockwise as seen on the front. A pin out joins its
corner wheel with the 2x2 block of front dials around it, so the blocks of all these pins turn
together; on the back only the corners of these wheels turn, the other way. UR3+ turns front
dials 1 2 4 5 by +3 and back dial 0 by -3. y2 turns the puzzle over (12 stays at the top):
back becomes front.

Every state with corners showing opposite hours on both faces is reachable. Values are hours
% 12 of the front, then the back dials, -1 = unknown.
"""

from enum import Enum
import re

import numpy as np
import numpy.typing as npt

from puzzle_vision.puzzles.base import UNKNOWN
from puzzle_vision.puzzles.puzzle_clock.layout import (
    BACK_CORNER,
    BLOCK,
    DIALS_PER_FACE,
    FRONT_CORNER,
    HOURS,
    PINS,
)

type Move = tuple[str, int] | None  # (pin letters, hours, < 0 counterclockwise); None = y2

FLIP = "y2"


class Defect(Enum):
    CORNERS = "a corner shows hours that do not add up to 12 on front and back"


def parse_moves(moves: str) -> list[Move]:
    """WCA notation, e.g. "UR3+ ALL2- y2" -> [("UR", 3), ("ALL", -2), None]"""
    parsed: list[Move] = []
    for token in moves.split():
        if token == FLIP:
            parsed.append(None)
            continue
        token_match = _MOVE.fullmatch(token)
        if token_match is None:
            raise ValueError(f"invalid move: {token!r}")
        sign = 1 if token_match[3] == "+" else -1
        parsed.append((token_match[1], sign * int(token_match[2])))
    return parsed


def apply_move(hours: npt.NDArray[np.int8], move: Move) -> npt.NDArray[np.int8]:
    """Hours of all dials after the move; all hours known"""
    if move is None:  # y2: back becomes front
        return np.roll(hours, DIALS_PER_FACE)
    letters, turned = move
    pins = _PINS_OUT[letters]
    front = sorted({dial for pin in pins for dial in BLOCK[pin]})
    back = [DIALS_PER_FACE + BACK_CORNER[pin] for pin in pins]
    after = hours.copy()
    after[front] = (hours[front].astype(int) + turned) % HOURS
    after[back] = (hours[back].astype(int) - turned) % HOURS
    return after


def defects(hours: npt.NDArray[np.int8]) -> list[Defect]:
    """Corners read on both faces that cannot be the same wheel; empty = reachable state"""
    front = hours[[FRONT_CORNER[pin] for pin in PINS]].astype(int)
    back = hours[[DIALS_PER_FACE + BACK_CORNER[pin] for pin in PINS]]
    known = (front != UNKNOWN) & (back != UNKNOWN)
    return [Defect.CORNERS] if np.any(known & ((front + back) % HOURS != 0)) else []


# Pins out on the front for each move letter
_PINS_OUT = {
    **{pin: (pin,) for pin in PINS},
    "U": ("UL", "UR"),
    "R": ("UR", "DR"),
    "D": ("DL", "DR"),
    "L": ("UL", "DL"),
    "ALL": PINS,
}
_MOVE = re.compile(r"(UR|DR|DL|UL|U|R|D|L|ALL)([0-6])([+-])")
