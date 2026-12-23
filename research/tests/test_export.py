from pathlib import Path

import pytest

from puzzle_vision.annotations import parse_cvat
from puzzle_vision.export import WRITERS, export, register, shapes
from puzzle_vision.export.yolo import YoloSegWriter, read_labels
from puzzle_vision.puzzles.puzzle_3x3 import COLOR, Puzzle3x3
from puzzle_vision.puzzles.puzzle_clock import PuzzleClock

FIXTURE_3X3 = Path(__file__).parent / "fixtures" / "cvat_3x3.xml"
FIXTURE_CLOCK = Path(__file__).parent / "fixtures" / "cvat_clock.xml"
CLASSES_3X3 = Puzzle3x3.classes


def test_classes() -> None:
    assert sorted(CLASSES_3X3) == sorted(["face", *COLOR.values()])
    assert PuzzleClock.classes == ("clock", *(str(hour) for hour in range(1, 13)))


def test_shapes_3x3() -> None:
    photo = parse_cvat(FIXTURE_3X3, Puzzle3x3)[0]
    found = shapes(photo, CLASSES_3X3)
    assert found[0] == (CLASSES_3X3.index("face"), photo.outlines[0])
    assert found[1] == (CLASSES_3X3.index("green"), photo.regions[0].polygon)
    assert len(found) == 10


def test_shapes_clock() -> None:
    photo = parse_cvat(FIXTURE_CLOCK, PuzzleClock)[0]
    found = shapes(photo, PuzzleClock.classes)
    assert found[0] == (0, photo.outlines[0])
    assert found[1] == (PuzzleClock.classes.index("3"), photo.regions[0].polygon)
    assert found[5] == (12, photo.regions[4].polygon)  # hour 12


def test_writers_registered() -> None:
    assert {"yolo-seg": YoloSegWriter} == WRITERS


def test_register_twice_fail() -> None:
    with pytest.raises(ValueError):
        register("yolo-seg")(YoloSegWriter)


@pytest.fixture
def images_dir_3x3(tmp_path: Path) -> Path:
    """Fake photos of the 3x3 fixture cube"""
    cube_dir = tmp_path / "raw" / "cube_0001"
    cube_dir.mkdir(parents=True)
    for name in ("1_white.jpg", "2_green.jpg"):
        (cube_dir / name).write_bytes(name.encode())
    return tmp_path / "raw"


def test_yolo_export_3x3(tmp_path: Path, images_dir_3x3: Path) -> None:
    out = tmp_path / "yolo"
    photo = parse_cvat(FIXTURE_3X3, Puzzle3x3)[0]
    export([photo], {"cube_0001": "val"}, YoloSegWriter(out, CLASSES_3X3), images_dir_3x3)

    assert (out / "images" / "val" / "cube_0001_1_white.jpg").read_bytes() == b"1_white.jpg"
    labels = (out / "labels" / "val" / "cube_0001_1_white.txt").read_text().splitlines()
    assert len(labels) == 10
    assert labels[0] == "0 0.000000 0.000000 1.000000 0.000000 1.000000 1.000000 0.000000 1.000000"
    assert (out / "data.yaml").read_text() == (
        "val: images/val\nnames:\n"
        "  0: face\n  1: white\n  2: green\n  3: orange\n  4: blue\n  5: red\n  6: yellow\n"
    )


def test_yolo_labels_roundtrip_3x3(tmp_path: Path, images_dir_3x3: Path) -> None:
    photo = parse_cvat(FIXTURE_3X3, Puzzle3x3)[0]
    writer = YoloSegWriter(tmp_path / "yolo", CLASSES_3X3)
    export([photo], {"cube_0001": "train"}, writer, images_dir_3x3)
    found = read_labels(
        tmp_path / "yolo" / "labels" / "train" / "cube_0001_1_white.txt", photo.size
    )
    expected = shapes(photo, CLASSES_3X3)
    assert [class_id for class_id, _ in found] == [class_id for class_id, _ in expected]
    for (_, polygon), (_, expected_polygon) in zip(found, expected, strict=True):
        assert polygon == [pytest.approx(point, abs=0.01) for point in expected_polygon]
