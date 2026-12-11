from matplotlib.figure import Figure
from PIL import Image

from puzzle_vision.plots import DPI, comma, decimal_comma, save_figure


def test_save_figure_writes_pdf_and_sharp_png(tmp_path):
    fig = Figure(figsize=(2, 1))  # no pyplot: no display backend
    fig.add_subplot().plot([0, 1], [0, 1])
    folder = save_figure(fig, "3.1", "line", tmp_path)

    assert folder == tmp_path / "3.1"
    assert (folder / "line.pdf").read_bytes().startswith(b"%PDF")
    with Image.open(folder / "line.png") as png:
        assert png.width >= 2 * DPI * 0.8  # bbox "tight" may trim the margins


def test_comma_only_between_digits():
    assert comma("waga 0.2, próg 99.9 (kostka 37.)") == "waga 0,2, próg 99,9 (kostka 37.)"
    assert comma("-0.5 / 1.25") == "-0,5 / 1,25"


def test_comma_keeps_method_codes():
    assert comma("D1.2 + D2.2: 0.85, H1.3") == "D1.2 + D2.2: 0,85, H1.3"


def test_decimal_comma_in_texts_and_ticks():
    fig = Figure(figsize=(3, 2))
    ax = fig.add_subplot()
    ax.plot([0, 1], [0.8, 1.0])
    ax.set_xticks([0, 1], ["0.01", "brak"])
    ax.set_title("dokładność 0.981")
    ax.text(0.5, 0.9, "98.4")
    decimal_comma(fig)
    fig.canvas.draw()

    assert ax.get_title() == "dokładność 0,981"
    assert [t.get_text() for t in ax.get_xticklabels()] == ["0,01", "brak"]
    assert all("." not in t.get_text() for t in ax.get_yticklabels())
    assert any("," in t.get_text() for t in ax.get_yticklabels())
    assert ax.texts[0].get_text() == "98,4"


def test_decimal_comma_on_3d_axes():
    fig = Figure()
    ax = fig.add_subplot(projection="3d")
    ax.plot([0, 0.5], [0, 0.5], [0, 0.5])
    decimal_comma(fig)
    fig.canvas.draw()

    labels = [t.get_text() for t in ax.zaxis.get_ticklabels()]  # type: ignore[attr-defined]
    assert any("," in label for label in labels) and all("." not in label for label in labels)


def test_decimal_comma_in_tables():
    fig = Figure()
    table = fig.add_subplot().table(cellText=[["0.981", "41/48"]], colLabels=["B", "kostki"])
    decimal_comma(fig)

    assert table[1, 0].get_text().get_text() == "0,981"
    assert table[1, 1].get_text().get_text() == "41/48"
