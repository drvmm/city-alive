"""Briques communes à tous les SVG : texte vectorisé, titres cubiques, blocs isométriques, lumières."""
import json
import random
import re
from collections import Counter
from pathlib import Path
from xml.sax.saxutils import escape

from theme import BORDER, CARD, MIST, NIGHT, SNOW, SURFACE

GLYPHS = json.loads(Path(__file__).with_name("glyphs.json").read_text("utf-8"))

# Lettres des grands titres : tracés sur une grille de 4 x 6, épaissis par le trait. (largeur, tracé)
BLOCKS = {
    "A": (4, "M0 6V1L1 0H3L4 1V6M0 3.8H4"), "B": (4, "M0 0H3L3.8 .8V2.2L3 3H0M3 3L4 4V5L3 6H0V0"),
    "C": (4, "M4 1L3 0H1L0 1V5L1 6H3L4 5"), "D": (4, "M0 0H3L4 1V5L3 6H0Z"), "E": (3.7, "M3.7 0H0V6H3.7M0 3H3"),
    "É": (3.7, "M3.7 0H0V6H3.7M0 3H3M1.4 -1.5L2.5 -2.3"), "F": (3.7, "M3.7 0H0V6M0 3H3"),
    "G": (4, "M4 1L3 0H1L0 1V5L1 6H3L4 5V3.2H2.3"), "H": (4, "M0 0V6M4 0V6M0 3H4"), "I": (0, "M0 0V6"),
    "J": (4, "M4 0V5L3 6H1L0 5"), "K": (4, "M0 0V6M4 0L1 3L4 6M0 3H1"), "L": (3.7, "M0 0V6H3.7"),
    "M": (5, "M0 6V0L2.5 2.8L5 0V6"), "N": (4, "M0 6V0L4 6V0"), "O": (4, "M1 0H3L4 1V5L3 6H1L0 5V1Z"),
    "P": (4, "M0 6V0H3L4 1V2.8L3 3.8H0"), "Q": (4, "M1 0H3L4 1V5L3 6H1L0 5V1ZM2.5 4.3L4.4 6.4"),
    "R": (4, "M0 6V0H3L4 1V2.6L3 3.6H0M2 3.6L4 5.3V6"), "S": (4, "M4 1L3 0H1L0 1V2L1 3H3L4 4V5L3 6H1L0 5"),
    "T": (4, "M0 0H4M2 0V6"), "U": (4, "M0 0V5L1 6H3L4 5V0"), "V": (4, "M0 0V3.5L2 6L4 3.5V0"),
    "W": (5, "M0 0V6L2.5 3.2L5 6V0"), "X": (4, "M0 0L4 6M4 0L0 6"), "Y": (4, "M0 0V1.5L2 3.5L4 1.5V0M2 3.5V6"),
    "Z": (4, "M0 0H4L0 6H4"), " ": (1.6, ""),
}
STROKE, GAP = 1.24, .85


def number(value):
    return f"{value:.1f}".rstrip("0").rstrip(".")


def measure(content, size, style):
    return sum(GLYPHS[style][character][0] for character in content) * size / 1000


def text(x, y, content, size, fill=SNOW, style="body", anchor="start", fit=None, spacing=0):
    """Texte converti en tracés : même rendu partout. fit réduit la taille pour ne jamais dépasser cette largeur.
    spacing écarte (ou resserre) les lettres d'un texte aligné à gauche, en pixels."""
    if fit and measure(content, size, style) > fit:
        size *= fit / measure(content, size, style)
    x -= {"start": 0, "middle": .5, "end": 1}[anchor] * measure(content, size, style)
    scale, position, parts = size / 1000, 0, []
    for character in content:
        width, path = GLYPHS[style][character]
        if path:
            parts.append(f'<path transform="translate({position})" d="{path}"/>')
        position += width + round(spacing / scale)
    return f'<g transform="translate({number(x)} {number(y)}) scale({scale:.5f})" fill="{fill}">{"".join(parts)}</g>'


def paragraph(x, y, content, size, width, fill=MIST, style="body", leading=1.42, anchor="start"):
    lines, line = [], ""
    for word in content.split():
        if line and measure(f"{line} {word}", size, style) > width:
            lines.append(line)
            line = word
        else:
            line = f"{line} {word}".strip()
    return "".join(text(x, y + i * size * leading, value, size, fill, style, anchor)
                   for i, value in enumerate([*lines, line]))


def block_width(content, unit):
    return (sum(BLOCKS[c][0] + GAP + STROKE for c in content) - GAP) * unit


def blocks(x, y, content, height, fill, depth=0, shade="#0F6B3C"):
    """Grand titre aux lettres cubiques, dont y est le haut. depth ajoute une épaisseur, comme un bloc éclairé."""
    unit, position, path = height / (6 + STROKE), 0, []
    for character in content:
        width, shape = BLOCKS[character]
        if shape:
            path.append(f'<path transform="translate({position:g})" d="{shape}"/>')
        position = round(position + width + GAP + STROKE, 3)
    group = "".join(path)

    def layer(dy, color):
        return (f'<g transform="translate({number(x + unit * STROKE / 2)} {number(y + unit * STROKE / 2 + dy)}) '
                f'scale({unit:.3f})" fill="none" stroke="{color}" stroke-width="{STROKE}" stroke-linecap="square" '
                f'stroke-linejoin="miter" stroke-miterlimit="1.5">{group}</g>')
    return "".join(layer(step, shade) for step in range(depth, 0, -max(2, depth // 4) or -1)) + layer(0, fill)


def box(x, y, width, height, radius=16, fill=CARD, stroke=BORDER, line=2, **attributes):
    extra = "".join(f' {key.replace("_", "-")}="{value}"' for key, value in attributes.items())
    return (f'<rect x="{number(x)}" y="{number(y)}" width="{number(width)}" height="{number(height)}" rx="{radius}" '
            f'fill="{fill}" stroke="{stroke}" stroke-width="{line}"{extra}/>')


def glow(name, color, opacity=.5):
    return (f'<radialGradient id="{name}"><stop stop-color="{color}" stop-opacity="{opacity}"/>'
            f'<stop offset=".55" stop-color="{color}" stop-opacity="{opacity * .28:.3f}"/>'
            f'<stop offset="1" stop-color="{color}" stop-opacity="0"/></radialGradient>')


def light(name, x, y, rx, ry):
    return f'<ellipse cx="{number(x)}" cy="{number(y)}" rx="{number(rx)}" ry="{number(ry)}" fill="url(#{name})"/>'


def pill(x, y, content, size, color=SNOW, fill=SURFACE, stroke=BORDER, fit=None):
    """Commande dans son cadre ; renvoie aussi la largeur occupée."""
    if fit and measure(content, size, "mono") + size * 1.4 > fit:
        size *= fit / (measure(content, size, "mono") + size * 1.4)
    width = measure(content, size, "mono") + size * 1.4
    return (box(x, y, width, size * 1.95, 10, fill, stroke)
            + text(x + size * .7, y + size * 1.32, content, size, color, "mono"), width)


def particles(seed, count, area, colors, sizes=(4, 6, 8), moving=.4, clear=None):
    """Petits cubes dispersés, toujours au même endroit pour une même graine. clear : zone à laisser vide."""
    source, x, y, width, height = random.Random(seed), *area
    parts, placed = [], 0
    while placed < count:
        size = source.choice(sizes)
        px, py = x + source.random() * width, y + source.random() * height
        if clear and clear[0] < px < clear[0] + clear[2] and clear[1] < py < clear[1] + clear[3]:
            continue
        placed += 1
        css = f' class="f{source.randint(1, 3)}"' if source.random() < moving else ""
        parts.append(f'<rect{css} x="{px:.0f}" y="{py:.0f}" width="{size}" height="{size}" '
                     f'fill="{source.choice(colors)}" opacity="{source.uniform(.25, .85):.2f}"/>')
    return "".join(parts)


def cube(x, y, size, top, left, right, css=""):
    """Bloc isométrique dont x, y est le sommet arrière."""
    w, h = size * .866, size * .5
    return (f'<g transform="translate({number(x)} {number(y)})"{css}>'
            f'<path fill="{top}" d="M0 0L{number(w)} {number(h)}L0 {number(size)}L{number(-w)} {number(h)}z"/>'
            f'<path fill="{left}" d="M{number(-w)} {number(h)}L0 {number(size)}V{number(size * 2)}L{number(-w)} {number(size + h)}z"/>'
            f'<path fill="{right}" d="M{number(w)} {number(h)}L0 {number(size)}V{number(size * 2)}L{number(w)} {number(size + h)}z"/></g>')


STYLE = ("<style>@keyframes a{to{transform:translateY(-14px)}}@keyframes b{to{transform:translate(9px,-9px)}}"
         "@keyframes c{50%{opacity:.25}}@keyframes w{to{transform:translate(var(--x),var(--y))}}"
         ".w{animation:w 10s ease-in-out infinite alternate}.f1{animation:a 7s ease-in-out infinite alternate}"
         ".f2{animation:b 9s ease-in-out infinite alternate}.f3{animation:c 8s ease-in-out infinite}"
         "@media(prefers-reduced-motion:reduce){*{animation:none!important}}</style>")


def share_paths(body):
    """Stocke une seule fois les tracés de lettres répétés dans un même SVG."""
    pattern = re.compile(r'<path transform="translate\(([-.0-9]+)\)" d="([^"]+)"/>')
    counts = Counter(match[2] for match in pattern.finditer(body))
    ids = {path: f"letter{i}" for i, (path, count) in enumerate(counts.items()) if count > 1 and len(path) > 40}
    defs = "".join(f'<path id="{key}" d="{path}"/>' for path, key in ids.items())

    def reuse(match):
        if match[2] in ids:
            return f'<use href="#{ids[match[2]]}" x="{match[1]}"/>'
        return match[0]

    return pattern.sub(reuse, body), defs


def document(width, height, title, body, defs="", radius=None):
    """SVG autonome. radius arrondit et borde le fond ; sans lui le fond reste transparent."""
    if radius is not None:
        defs += f'<clipPath id="frame"><rect width="{width}" height="{height}" rx="{radius}"/></clipPath>'
        body = (f'<g clip-path="url(#frame)"><rect width="{width}" height="{height}" fill="{NIGHT}"/>{body}</g>'
                f'<rect x="1" y="1" width="{width - 2}" height="{height - 2}" rx="{radius - 1}" fill="none" '
                f'stroke="{BORDER}" stroke-width="2"/>')
    body, letters = share_paths(body)
    defs += letters
    style = STYLE if re.search('class="[fw]', body) else ""
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" '
            f'viewBox="0 0 {width} {height}" role="img"><title>{escape(title)}</title>'
            f'{style}{f"<defs>{defs}</defs>" if defs else ""}{body}</svg>\n')
