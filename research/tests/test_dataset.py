"""Raw data: CVAT annotations agree with the scrambles in metadata/<type>.csv."""

import csv
from pathlib import Path

from PIL import Image
import pytest

from puzzle_vision.annotations import ImageAnnotation, Region, parse_cvat, set_photo
from puzzle_vision.config import (
    PUZZLE_3X3,
    PUZZLE_CLOCK,
    cvat_annotations,
    raw_images_dir,
    raw_metadata,
)
from puzzle_vision.export import shapes
from puzzle_vision.export.yolo import read_labels, write_labels
from puzzle_vision.puzzles import PUZZLES
from puzzle_vision.puzzles.base import Puzzle

EXIF_ORIENTATION = 0x0112
TRANSPOSED = {5, 6, 7, 8}  # EXIF orientations that swap width and height


def _scrambles(puzzle: str) -> dict[str, str]:
    with raw_metadata(puzzle).open(newline="") as f:
        return {row["cube_id"]: row["scramble"] for row in csv.DictReader(f)}


SCRAMBLES = {puzzle: _scrambles(puzzle) for puzzle in PUZZLES}

# Errors found in the data, to be fixed in CVAT; strict xfail fails once fixed
KNOWN_ERRORS: dict[str, dict[str, str]] = {
    PUZZLE_3X3: {},
    PUZZLE_CLOCK: {},
}

pytestmark = pytest.mark.skipif(
    not all(cvat_annotations(puzzle).exists() for puzzle in PUZZLES),
    reason="annotations not pulled (run `dvc pull`)",
)


@pytest.fixture(scope="module")
def images() -> dict[str, dict[str, list[ImageAnnotation]]]:
    """Puzzle type -> cube_id -> photos"""
    by_puzzle: dict[str, dict[str, list[ImageAnnotation]]] = {}
    for puzzle, scrambles in SCRAMBLES.items():
        by_cube: dict[str, list[ImageAnnotation]] = {cube_id: [] for cube_id in scrambles}
        for image in parse_cvat(cvat_annotations(puzzle), PUZZLES[puzzle]):
            by_cube[image.cube_id].append(image)
        by_puzzle[puzzle] = by_cube
    return by_puzzle


@pytest.mark.parametrize(
    ("puzzle", "cube_id"),
    [
        pytest.param(
            puzzle,
            cube_id,
            marks=pytest.mark.xfail(reason=KNOWN_ERRORS[puzzle][cube_id], strict=True),
        )
        if cube_id in KNOWN_ERRORS[puzzle]
        else (puzzle, cube_id)
        for puzzle, scrambles in SCRAMBLES.items()
        for cube_id in scrambles
    ],
)
def test_annotations_match_scramble(
    images: dict[str, dict[str, list[ImageAnnotation]]], puzzle: str, cube_id: str
) -> None:
    puzzle_class = PUZZLES[puzzle]
    photos = images[puzzle][cube_id]
    assert sorted(image.face for image in photos) == list(puzzle_class.faces)
    state, problems = puzzle_class(), []
    for image in photos:
        if len(image.outlines) != 1:
            problems.append(f"{image.face.name}: {len(image.outlines)} outlines")
        if len(image.regions) == puzzle_class.cell_count(image.face):
            set_photo(state, image)
        else:
            problems.append(f"{image.face.name}: {len(image.regions)} cells")
    differences = state.differences(puzzle_class.from_scramble(SCRAMBLES[puzzle][cube_id]))
    names = [f"{cell.face.name}{cell.index + 1}" for cell in differences]
    assert not names, (names, state.defects())
    assert not problems


@pytest.mark.parametrize("puzzle", PUZZLES)
def test_images_match_annotated_size(
    images: dict[str, dict[str, list[ImageAnnotation]]], puzzle: str
) -> None:
    for image in (image for cube in images[puzzle].values() for image in cube):
        with Image.open(raw_images_dir(puzzle) / image.cube_id / image.file_name) as photo:
            width, height = photo.size
            if photo.getexif().get(EXIF_ORIENTATION) in TRANSPOSED:
                width, height = height, width
        assert (width, height) == image.size, (image.cube_id, image.file_name)


@pytest.mark.parametrize("puzzle", PUZZLES)
def test_yolo_labels_reproduce_scramble(
    images: dict[str, dict[str, list[ImageAnnotation]]], puzzle: str, tmp_path: Path
) -> None:
    """Cell values read back from written YOLO labels give the scrambled puzzle"""
    puzzle_class: type[Puzzle] = PUZZLES[puzzle]
    classes = puzzle_class.classes
    for cube_id in SCRAMBLES[puzzle].keys() - KNOWN_ERRORS[puzzle].keys():
        state = puzzle_class()
        for image in images[puzzle][cube_id]:
            path = tmp_path / f"{cube_id}_{image.file_name}.txt"
            write_labels(path, shapes(image, classes), image.size)
            regions = [
                Region(classes[class_id], polygon)
                for class_id, polygon in read_labels(path, image.size)
                if class_id
            ]
            set_photo(state, image._replace(regions=regions))
        assert state == puzzle_class.from_scramble(SCRAMBLES[puzzle][cube_id]), cube_id
