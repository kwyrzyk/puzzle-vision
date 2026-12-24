"""Geometry of cells on a photo, shared by puzzle types to locate their cells."""

from math import isqrt

type Point = tuple[float, float]  # image coordinates, y grows downwards


def center(polygon: list[Point]) -> Point:
    """Mean of the polygon vertices"""
    xs, ys = zip(*polygon, strict=True)
    return sum(xs) / len(xs), sum(ys) / len(ys)


def grid_order(points: list[Point]) -> list[int]:
    """Indices of the cell centers of a square grid in reading order of the photo.

    Sort by y into rows, then by x within each row; works for moderate perspective
    skew and rotation.
    """
    size = isqrt(len(points))
    if size < 2 or size**2 != len(points):
        raise ValueError(f"expected a square grid of cells, got {len(points)}")
    by_y = sorted(range(len(points)), key=lambda i: points[i][1])
    rows = [by_y[r : r + size] for r in range(0, len(points), size)]
    return [i for row in rows for i in sorted(row, key=lambda i: points[i][0])]
