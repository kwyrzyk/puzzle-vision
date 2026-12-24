"""Mechanics of the 3x3 cube: moves and which states they can reach.

A move is a permutation p of the 54 facelets: new_colors = colors[p].

A state is reachable (solvable) iff its pieces are all different and possible, corner twists
add up to 0 mod 3, edge flips to 0 mod 2, and corner and edge permutations have the same
parity. Orientation as in Kociemba's model, so results can be checked against his RubikTwoPhase
solver. Colors are given as the face whose center has them, -1 = unknown.
"""

from enum import Enum
import re

import numpy as np
import numpy.typing as npt

from puzzle_vision.puzzles.base import UNKNOWN
from puzzle_vision.puzzles.puzzle_3x3.layout import (
    CENTER_IDX,
    CORNER_FACELETS,
    CORNER_FACES,
    CORNERS,
    EDGE_FACELETS,
    EDGE_FACES,
    EDGES,
    FACELETS,
    FACELETS_PER_FACE,
    NORMAL,
    Face,
    Vector,
    cross,
    dot,
    face_of_normal,
    facelet_id,
    position,
)

type Move = tuple[Face, int]  # face, quarter turns clockwise: 1, 2, 3 (3 = ')
type Candidate = tuple[int, int]  # (piece, orientation)


class Defect(Enum):
    CENTERS = "centers are not in WCA orientation (white up, green front)"
    CORNERS = "some corner has impossible colors or appears twice"
    EDGES = "some edge has impossible colors or appears twice"
    CORNER_TWIST = "one corner is twisted"
    EDGE_FLIP = "one edge is flipped"
    PARITY = "two pieces are swapped"


def parse_moves(moves: str) -> list[Move]:
    """WCA notation, e.g. "R U2 F'" -> [(R, 1), (U, 2), (F, 3)]"""
    parsed = []
    for token in moves.split():
        token_match = _MOVE.fullmatch(token)
        if token_match is None:
            raise ValueError(f"invalid move: {token!r}")
        parsed.append((Face[token_match[1]], _TURNS[token_match[2]]))
    return parsed


def apply_move(colors: npt.NDArray[np.int8], move: Move) -> npt.NDArray[np.int8]:
    """Colors of all facelets after the move; all colors known"""
    face, turns = move
    return colors[MOVE_TABLE[face, turns - 1]]


def defects(colors: npt.NDArray[np.int8]) -> list[Defect]:
    """Everything wrong that can be detected with the colors known so far.

    A piece is wrong as soon as its known colors fit no piece, or only pieces
    needed elsewhere. Twist and flip need all pieces of the group identified (two
    colors of a corner are enough), parity needs both groups. Color counts are not
    checked, all pieces being different implies them. Empty list for a complete
    state means solvable.
    """
    found = []
    centers = colors[CENTER_IDX::FACELETS_PER_FACE]
    if np.any((centers != UNKNOWN) & (centers != np.arange(len(Face)))):
        found.append(Defect.CENTERS)

    corners = [_candidates(c, CORNERS) for c in colors[CORNER_FACELETS].tolist()]
    edges = [_candidates(c, EDGES) for c in colors[EDGE_FACELETS].tolist()]
    known_corners = known_edges = None

    if _can_assign(corners):
        known_corners = _identified(corners)  # None if not all corners has single candidate
    else:
        found.append(Defect.CORNERS)
    if _can_assign(edges):
        known_edges = _identified(edges)  # None if not all edges has single candidate
    else:
        found.append(Defect.EDGES)

    if known_corners and sum(known_corners[1]) % CORNER_FACES:
        found.append(Defect.CORNER_TWIST)
    if known_edges and sum(known_edges[1]) % EDGE_FACES:
        found.append(Defect.EDGE_FLIP)
    if known_corners and known_edges and _parity(known_corners[0]) != _parity(known_edges[0]):
        found.append(Defect.PARITY)
    return found


def _rotate(v: Vector, axis: Vector) -> Vector:
    """Rotate v by 90 degrees clockwise, looking at the face along -axis"""
    k, c = dot(axis, v), cross(axis, v)
    return (k * axis[0] - c[0], k * axis[1] - c[1], k * axis[2] - c[2])


def _quarter_turn(face: Face) -> npt.NDArray[np.intp]:
    """Clockwise quarter turn of face"""
    axis = NORMAL[face]
    perm = np.arange(len(FACELETS))
    for i, f in enumerate(FACELETS):
        cubie = position(f)
        if dot(cubie, axis) == 1:
            target = _rotate(cubie, axis), face_of_normal(_rotate(NORMAL[Face(f.face)], axis))
            perm[facelet_id(*target)] = i
    return perm


def _move_table() -> npt.NDArray[np.intp]:
    """table[face, turns - 1]: permutation of a move, turns = 1, 2, 3 (3 = ')"""
    table = np.empty((len(Face), 3, len(FACELETS)), dtype=np.intp)
    for face in Face:
        quarter = _quarter_turn(face)
        table[face, 0] = quarter
        for turns in (2, 3):
            table[face, turns - 1] = table[face, turns - 2][quarter]
    return table


def _candidates(colors: list[int], pieces: tuple[str, ...]) -> set[Candidate]:
    """Pieces and orientations that fit the known colors of one piece place.

    Orientation o puts the k-th color of the piece on facelet (k + o) % n of the place,
    so a corner can only be rotated (a mirrored corner fits nothing) and an edge flipped.

    U and D are reference faces, if facelet of its color in given piece is on U or D face,
    then orientation of the piece is 0. Orientation 1 means rotated once clockwise,
    2 means rotated counterclockwise."""

    n = len(colors)
    return {
        (piece, o)
        for piece, name in enumerate(pieces)
        for o in range(n)
        if all(c == UNKNOWN or c == Face[name[(k - o) % n]] for k, c in enumerate(colors))
    }


def _can_assign(candidates: list[set[Candidate]]) -> bool:
    """Every place gets a different piece (bipartite matching, Kuhn's algorithm)"""
    place_of: dict[int, int] = {}

    def assign(place: int, tried: set[int]) -> bool:
        for piece in {piece for piece, _ in candidates[place]} - tried:
            tried.add(piece)
            if piece not in place_of or assign(place_of[piece], tried):
                place_of[piece] = place
                return True
        return False

    return all(assign(place, set()) for place in range(len(candidates)))


def _identified(candidates: list[set[Candidate]]) -> tuple[list[int], list[int]] | None:
    """Pieces and orientations of all places, if every place has a single candidate"""
    if any(len(c) != 1 for c in candidates):
        return None
    found = [next(iter(c)) for c in candidates]
    return [piece for piece, _ in found], [o for _, o in found]


def _parity(permutation: list[int]) -> int:
    """0 for even, 1 for odd permutation"""
    seen, cycles = set(), 0
    for start in range(len(permutation)):
        if start not in seen:
            cycles += 1
            i = start
            while i not in seen:
                seen.add(i)
                i = permutation[i]
    return (len(permutation) - cycles) % 2


MOVE_TABLE = _move_table()
_MOVE = re.compile(r"([URFDLB])(2|')?")
_TURNS = {None: 1, "2": 2, "'": 3}
