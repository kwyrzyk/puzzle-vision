"""Figures of the notebooks: shown light in the notebook, saved sharp for the thesis."""

from pathlib import Path
import re

from matplotlib.figure import Figure
from matplotlib.text import Text
from matplotlib.ticker import Formatter

from puzzle_vision.config import FIGURES_DIR

DPI = 300  # PNG for the thesis
# decimal point between digits, not in a code of a method or a notebook (D1.2, H1.3)
_POINT = re.compile(r"(?<=\d)(?<![A-Za-z]\d)\.(?=\d)")


def comma(text: str) -> str:
    """Decimal comma (Polish) in place of the decimal point: '0.25 / 99.9' -> '0,25 / 99,9'"""
    return _POINT.sub(",", text)


class _CommaFormatter(Formatter):
    """Any tick formatter of matplotlib, its labels with a decimal comma"""

    def __init__(self, inner: Formatter):
        self.inner = inner

    def __call__(self, x, pos=None):
        return comma(self.inner(x, pos))

    def format_ticks(self, values):
        return [comma(label) for label in self.inner.format_ticks(values)]

    def set_locs(self, locs):
        self.inner.set_locs(locs)

    def get_offset(self):
        return comma(self.inner.get_offset())


def decimal_comma(fig: Figure) -> None:
    """Every number of fig with a decimal comma: texts, tables and tick labels (also 3D)."""
    for ax in fig.axes:
        for axis in (getattr(ax, name, None) for name in ("xaxis", "yaxis", "zaxis")):
            if axis is None:
                continue
            formatter = axis.get_major_formatter()
            if not isinstance(formatter, _CommaFormatter):
                axis.set_major_formatter(_CommaFormatter(formatter))
    texts = [t for t in fig.findobj(Text) if isinstance(t, Text)]
    texts += [cell.get_text() for ax in fig.axes for table in ax.tables
              for cell in table.get_celld().values()]  # fmt: skip
    for text in texts:
        text.set_text(comma(text.get_text()))


def save_figure(fig: Figure, notebook: str, name: str, out_dir: Path = FIGURES_DIR) -> Path:
    """Write fig as out_dir/notebook/name.pdf (vector) and .png (DPI); returns the folder.

    Numbers get a decimal comma first (decimal_comma), also in the figure shown in the
    notebook. The files are local (reports/figures is not in git); the notebook keeps its own
    low resolution copy of the figure.
    """
    decimal_comma(fig)
    folder = out_dir / notebook
    folder.mkdir(parents=True, exist_ok=True)
    fig.savefig(folder / f"{name}.pdf", bbox_inches="tight")
    fig.savefig(folder / f"{name}.png", bbox_inches="tight", dpi=DPI)
    return folder
