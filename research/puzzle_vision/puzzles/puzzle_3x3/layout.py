"""Layout of the 3x3 cube: faces, facelets and pieces.

Facelets are ordered as in Kociemba's facelet string: faces U, R, F, D, L, B, nine
facelets each, numbered row by row as seen on the cube net (U1 = index 0 on U):

                U1 U2 U3
                U4 U5 U6
                U7 U8 U9
       L1 L2 L3 F1 F2 F3 R1 R2 R3 B1 B2 B3
       L4 L5 L6 F4 F5 F6 R4 R5 R6 B4 B5 B6
       L7 L8 L9 F7 F8 F9 R7 R8 R9 B7 B8 B9
                D1 D2 D3
                D4 D5 D6
                D7 D8 D9

A facelet is a Cell (face, index 0..8); its position in the state, 0..53, is its id.
Geometry uses cubie coordinates in {-1, 0, 1}^3: x points to R, y to U, z to F.
Corners and edges are named by their faces as in Kociemba's model (URF, UR, ...).
"""

from enum import IntEnum

import numpy as np

from puzzle_vision.puzzles.base import Cell

# Integer 3D vector (x -> R, y -> U, z -> F): cubie position or face normal
type Vector = tuple[int, int, int]


class Face(IntEnum):
    U = 0
    R = 1
    F = 2
    D = 3
    L = 4
    B = 5


NORMAL: dict[Face, Vector] = {
    Face.U: (0, 1, 0),
    Face.R: (1, 0, 0),
    Face.F: (0, 0, 1),
    Face.D: (0, -1, 0),
    Face.L: (-1, 0, 0),
    Face.B: (0, 0, -1),
}

# Face adjacent to the top edge of each face on Kociemba's net; defines facelet numbering
TOP: dict[Face, Face] = {
    Face.U: Face.B,
    Face.R: Face.U,
    Face.F: Face.U,
    Face.D: Face.F,
    Face.L: Face.U,
    Face.B: Face.U,
}

SIZE = 3
FACELETS_PER_FACE = SIZE**2
CENTER_IDX = 4

# Pieces in Kociemba's order; letters in clockwise order, the U/D (or F/B) face first
CORNERS = ("URF", "UFL", "ULB", "UBR", "DFR", "DLF", "DBL", "DRB")
EDGES = ("UR", "UF", "UL", "UB", "DR", "DF", "DL", "DB", "FR", "FL", "BL", "BR")
CORNER_FACES = 3
EDGE_FACES = 2


def position(facelet: Cell) -> Vector:
    """Cubie the facelet belongs to"""
    return _position(Face(facelet.face), TOP[Face(facelet.face)], facelet.index)


def facelet_id(cubie: Vector, face: Face) -> int:
    """Id of the facelet of the cubie on the face"""
    return _FACELET_ID[cubie, face]


def face_view(face: Face, up: Face) -> list[int]:
    """Facelet indices (0..8) of face in reading order, seen with face up at the top"""
    return [
        facelet_id(_position(face, up, cell), face) % FACELETS_PER_FACE
        for cell in range(FACELETS_PER_FACE)
    ]


def face_of_normal(normal: Vector) -> Face:
    return _FACE_OF_NORMAL[normal]


def cross(a: Vector, b: Vector) -> Vector:
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def dot(a: Vector, b: Vector) -> int:
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def _position(face: Face, up: Face, cell: int) -> Vector:
    """Cubie of a cell (0..8, row-major) of face, seen with face up at the top"""
    normal, top = NORMAL[face], NORMAL[up]
    right = cross(top, normal)
    row, col = divmod(cell, SIZE)
    dx, dy = col - 1, 1 - row
    return (
        normal[0] + dx * right[0] + dy * top[0],
        normal[1] + dx * right[1] + dy * top[1],
        normal[2] + dx * right[2] + dy * top[2],
    )


def _piece_facelets(name: str) -> list[int]:
    """Facelet ids of the place of a piece, in name order"""
    faces = [Face[letter] for letter in name]
    x, y, z = (sum(NORMAL[face][axis] for face in faces) for axis in range(3))
    cubie = (x, y, z)
    return [_FACELET_ID[cubie, face] for face in faces]


FACELETS: tuple[Cell, ...] = tuple(
    Cell(face, i) for face in Face for i in range(FACELETS_PER_FACE)
)
_FACE_OF_NORMAL = {normal: face for face, normal in NORMAL.items()}
_FACELET_ID = {(position(f), f.face): i for i, f in enumerate(FACELETS)}

# Facelet ids of the places of the pieces: [piece, k] = k-th face of the name
CORNER_FACELETS = np.array([_piece_facelets(name) for name in CORNERS])
EDGE_FACELETS = np.array([_piece_facelets(name) for name in EDGES])
