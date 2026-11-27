"""Layout of the Rubik's Clock: faces, dials and pins.

Two faces of 3x3 dials, each seen from its own side with 12 at the top; dials are numbered row
by row, index 0..8 on the face. A dial shows an hour, kept as hour % 12 (12 -> 0). Four pins
between the dials are named by their corner as seen on the front; a pin out on one face is in
on the other:

        front (12 at the top)            back, after y2 (12 at the top)
         0     1     2                    0     1     2
            UL    UR                         UR    UL
         3     4     5                    3     4     5
            DL    DR                         DR    DL
         6     7     8                    6     7     8

Each corner dial is the same wheel on both faces, so it shows opposite hours on them (sum 0
mod 12): front 0 = back 2, front 2 = back 0, front 6 = back 8, front 8 = back 6.
"""

from enum import IntEnum


class Face(IntEnum):
    FRONT = 0
    BACK = 1


HOURS = 12
DIALS_PER_FACE = 9
PINS = ("UL", "UR", "DL", "DR")

# Pin -> 2x2 block of front dials around it
BLOCK = {"UL": (0, 1, 3, 4), "UR": (1, 2, 4, 5), "DL": (3, 4, 6, 7), "DR": (4, 5, 7, 8)}
# Pin -> its corner wheel: dial index on the front and on the back
FRONT_CORNER = {"UL": 0, "UR": 2, "DL": 6, "DR": 8}
BACK_CORNER = {"UL": 2, "UR": 0, "DL": 8, "DR": 6}
