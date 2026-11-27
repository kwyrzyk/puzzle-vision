# Puzzle vision
## Naming convention
`cube_id` - one sample (`cube_NNNN`), a scrambled puzzle of any type photographed from all sides
`cell` - fixed place on a face of any puzzle, holds a value (3x3: facelet, clock: dial)
`region` - annotated cell on a photo, polygon with a label (3x3: sticker, clock: dial box)

### 3x3
`face` - one side of cube: U, R, F, D, L or B
`facelet` - fixed place on face, not associated with color, after cube move facelet stays in place and (likely) changes color
`facelets` - Kociemba's cube state format, 54 leters URFDLB, extend in this application with unknown color "-"
`color` - the color of facelet or face, face has color of its center
`sticker` - polygon of color on photo (annotation)

### Clock
`face` - FRONT or BACK, each seen from its own side with 12 at the top
`dial` - one of 9 clocks of a face, value = hour % 12
`pin` - UL, UR, DL, DR, named as seen on the front
