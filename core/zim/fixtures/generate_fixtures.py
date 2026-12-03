"""Writes the ZIM file that the tests of core:zim read.

It uses python-libzim, the official writer of openzim, which is another implementation of the format: if
the reader of the app misunderstands the format, the tests catch it. The content is written for the tests
and released under CC0-1.0, so the file can live in the repository.

Run it from the root of the repository, with python-libzim 4.1.0 installed:

    python3 core/zim/fixtures/generate_fixtures.py

The tests expect exactly this content: change both together.
"""

import struct
import zlib
from pathlib import Path

from libzim.writer import Creator, Hint, Item, StringProvider

OUTPUT = Path(__file__).resolve().parents[1] / "src" / "testFixtures" / "resources" / "prueba.zim"

STYLE = "body { font-family: sans-serif; }"


def page(title: str, body: str) -> str:
    return (
        '<!DOCTYPE html><html lang="es"><head><meta charset="utf-8">'
        f'<link rel="stylesheet" href="estilo.css"><title>{title}</title></head>'
        f"<body><h1>{title}</h1>{body}</body></html>"
    )


# The long article spans several clusters of the small size set below.
LONG_TEXT = "".join(
    f"<p>Paso {number}: mantén la calma, comprueba si respira y llama al 112.</p>" for number in range(1, 121)
)

ARTICLES = [
    ("Portada", "Portada", page("Portada", '<p><a href="Hipotermia">Hipotermia</a></p>')),
    ("Hipotermia", "Hipotermia", page("Hipotermia", "<p>Descenso de la temperatura del cuerpo.</p>")),
    ("Hipo", "Hipo", page("Hipo", "<p>Contracción involuntaria del diafragma.</p>")),
    ("Quemadura", "Quemadura", page("Quemadura", "<p>Lesión de la piel por calor.</p>")),
    ("Agua_potable", "Agua potable", page("Agua potable", "<p>Agua apta para beber.</p>")),
    ("Ácido", "Ácido", page("Ácido", "<p>Sustancia que cede protones.</p>")),
    ("Deshidratación", "Deshidratación", page("Deshidratación", "<p>Falta de agua en el cuerpo.</p>")),
    ("Primeros_auxilios", "Primeros auxilios", page("Primeros auxilios", LONG_TEXT)),
]


def png(width: int, height: int) -> bytes:
    """A plain grey PNG, written by hand so no imaging library is needed."""

    def chunk(kind: bytes, data: bytes) -> bytes:
        body = kind + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body))

    rows = b"".join(b"\x00" + b"\x80" * width for _ in range(height))
    header = struct.pack(">IIBBBBB", width, height, 8, 0, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b"")


class Resource(Item):
    def __init__(self, path: str, title: str, mimetype: str, content: bytes | str, hints: dict):
        super().__init__()
        self.path = path
        self.title = title
        self.mimetype = mimetype
        self.content = content
        self.hints = hints

    def get_path(self) -> str:
        return self.path

    def get_title(self) -> str:
        return self.title

    def get_mimetype(self) -> str:
        return self.mimetype

    def get_contentprovider(self):
        return StringProvider(self.content)

    def get_hints(self) -> dict:
        return self.hints


def main() -> None:
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    creator = Creator(str(OUTPUT)).config_indexing(True, "spa").config_clustersize(2048)
    with creator:
        creator.set_mainpath("Portada")
        creator.add_illustration(png(48, 48), 48)
        for name, value in [
            ("Name", "kitapagon_prueba"),
            ("Title", "Prueba de Kit Apagón"),
            ("Description", "Archivo de prueba del lector de ZIM"),
            ("Language", "spa"),
            ("Creator", "Kit Apagón"),
            ("Publisher", "Kit Apagón"),
            ("Date", "2026-12-02"),
            ("License", "CC0-1.0"),
        ]:
            creator.add_metadata(name, value)
        for path, title, html in ARTICLES:
            creator.add_item(Resource(path, title, "text/html", html, {Hint.FRONT_ARTICLE: True}))
        creator.add_item(Resource("estilo.css", "", "text/css", STYLE, {Hint.FRONT_ARTICLE: False}))
        creator.add_item(
            Resource("icono.png", "", "image/png", png(4, 4), {Hint.FRONT_ARTICLE: False, Hint.COMPRESS: False})
        )
        creator.add_redirection("Hipotérmico", "Hipotérmico", "Hipotermia", {Hint.FRONT_ARTICLE: True})
    print(f"Written {OUTPUT} ({OUTPUT.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
