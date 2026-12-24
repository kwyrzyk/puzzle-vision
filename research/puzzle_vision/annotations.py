"""CVAT annotations of the raw dataset, read into puzzle states.

Format: 'CVAT for images 1.1' XML, one CVAT project per puzzle type, one task per cube,
task name = cube_id. Labels: Puzzle.classes, the outline first, then cell values (3x3: colors,
polygons; clock: hours, boxes). Photo convention: data/raw/README.md.
"""

from enum import IntEnum
from pathlib import Path
from typing import NamedTuple
import xml.etree.ElementTree as ET

from puzzle_vision.puzzles.base import Puzzle
from puzzle_vision.puzzles.geometry import Point, center


class Region(NamedTuple):
    """Annotated cell on a photo: a sticker (3x3), a dial (clock)"""

    label: str
    polygon: list[Point]

    @property
    def center(self) -> Point:
        return center(self.polygon)


class ImageAnnotation(NamedTuple):
    cube_id: str  # e.g. cube_0001
    file_name: str  # e.g. 1_white.jpg
    size: tuple[int, int]  # width, height of the displayed image (EXIF applied)
    face: IntEnum  # photographed face
    regions: list[Region]
    outlines: list[list[Point]]  # polygons labeled with the outline label, one expected


def _points(text: str) -> list[Point]:
    return [(float(x), float(y)) for x, y in (p.split(",") for p in text.split(";"))]


def _box(element: ET.Element) -> list[Point]:
    left, top, right, bottom = (float(element.attrib[k]) for k in ("xtl", "ytl", "xbr", "ybr"))
    return [(left, top), (right, top), (right, bottom), (left, bottom)]


def _file_name(cvat_name: str) -> str:
    """CVAT project export adds a suffix: '1_white_7.jpg' -> '1_white.jpg'"""
    path = Path(cvat_name)
    return "_".join(path.stem.split("_")[:2]) + path.suffix


def parse_cvat(path: Path, puzzle: type[Puzzle]) -> list[ImageAnnotation]:
    """Photos of the CVAT export of a puzzle type; boxes are read as 4-point polygons"""
    root = ET.parse(path).getroot()
    cube_ids = {task.findtext("id"): task.findtext("name") or "" for task in root.iter("task")}
    images = []
    for image in root.iter("image"):
        shapes = [(p.attrib["label"], _points(p.attrib["points"])) for p in image.iter("polygon")]
        shapes += [(box.attrib["label"], _box(box)) for box in image.iter("box")]
        outline = puzzle.outline_label()
        regions = [Region(label, points) for label, points in shapes if label != outline]
        outlines = [points for label, points in shapes if label == outline]
        cube_id = cube_ids[image.attrib["task_id"]]
        file_name = _file_name(image.attrib["name"])
        size = int(image.attrib["width"]), int(image.attrib["height"])
        face = puzzle.photo_face(file_name)
        images.append(ImageAnnotation(cube_id, file_name, size, face, regions, outlines))
    return images


def set_photo(state: Puzzle, image: ImageAnnotation) -> None:
    """Set values of the photographed face; ValueError if the regions do not fit its cells"""
    cells = state.locate(image.face, [region.polygon for region in image.regions])
    for index, region in zip(cells, image.regions, strict=True):
        state.set(image.face, index, state.value(region.label))
