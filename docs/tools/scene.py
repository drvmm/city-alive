"""L'agora de la bannière : un temple, un étal, des oliviers et des passants, dont un qui raconte une rumeur."""
from svg import box, measure, number, text
from theme import GOLD, INK, MARBLE

GRASS = ("#8DBB62", "#8A6A48", "#6E5238")
GRASS_ALT = ("#84B25A", "#8A6A48", "#6E5238")
PAVING = ("#EADBB8", "#BFA77A", "#9C8660")
PAVING_ALT = ("#DFCEA8", "#BFA77A", "#9C8660")
STONE = ("#FBF5E6", "#D9CDB4", "#B9AB8F")
SHADE = ("#CFC2A6", "#8D8069", "#6F6552")
TILES = ("#E07F4F", "#B95E36", "#944826")
LOG = ("#A67C4B", "#6E4C2B", "#553A20")
LEAVES = ("#8FAE62", "#66854A", "#4E6B3A")
SKIN = ("#4A2E1C", "#D09A74", "#AE7A56")
GREY_HAIR = ("#D8D3C8", "#D09A74", "#AE7A56")
CLOTH = (("#5CC8F2", "#2F86B5", "#236A92"), ("#FFF6EE", "#D9CEC4", "#BDB2A8"))
ROBES = {
    "white": ("#FFFFFF", "#E6E1D6", "#C6BFB0"), "blue": ("#6FB7E8", "#3F83B8", "#30678F"),
    "red": ("#E2705A", "#B24A38", "#8D3829"), "ochre": ("#EDBE5C", "#C08F30", "#997023"),
    "green": ("#9CC472", "#6C9447", "#547536"), "player": ("#5A3820", "#2FA8A0", "#23807A"),
}

SIZE = 9
STREETS = {(x, 5) for x in range(SIZE)} | {(5, y) for y in range(SIZE)} | {(x, y) for x in (4, 5, 6) for y in (4, 5, 6)}


class Scene:
    def __init__(self, x, y, size):
        self.x, self.y, self.size = x, y, size

    def point(self, x, y, z):
        return (self.x + (x - y) * self.size * .866, self.y + (x + y) * self.size * .5 - z * self.size)

    def prism(self, x, y, z, width, depth, height, colors):
        """Pavé dont le coin arrière du dessous est en (x, y, z)."""
        top, left, right = colors

        def face(color, *corners):
            points = " ".join(",".join(map(number, self.point(*corner))) for corner in corners)
            return f'<path fill="{color}" d="M{points}z"/>'
        far, near, high = x + width, y + depth, z + height
        return (face(top, (x, y, high), (far, y, high), (far, near, high), (x, near, high))
                + face(left, (x, near, z), (far, near, z), (far, near, high), (x, near, high))
                + face(right, (far, y, z), (far, near, z), (far, near, high), (far, y, high)))

    def block(self, x, y, z, colors, scale=1.0):
        return self.prism(x, y, z, scale, scale, scale, colors)

    def temple(self, x, y):
        """Trois marches, une salle fermée, des colonnes tout autour et un toit de tuiles, façade vers la droite."""
        width, depth, tall = 3.8, 3.3, 1.75
        parts = [self.prism(x + s * .18, y + s * .18, s * .16, width - s * .36, depth - s * .36, .16, STONE) for s in range(3)]
        x, y, width, depth, z = x + .5, y + .5, width - 1, depth - 1, .48
        columns_x = [x + i * (width - .28) / 4 for i in range(5)]
        columns_y = [y + i * (depth - .28) / 3 for i in range(4)]
        parts += [self.prism(cx, y, z, .28, .28, tall, STONE) for cx in columns_x]
        parts += [self.prism(x, cy, z, .28, .28, tall, STONE) for cy in columns_y[1:]]
        parts.append(self.prism(x + .5, y + .5, z, width - 1.1, depth - 1, tall, SHADE))
        parts += [self.prism(x + width - .28, cy, z, .28, .28, tall, STONE) for cy in columns_y[1:3]]
        parts += [self.prism(cx, y + depth - .28, z, .28, .28, tall, STONE) for cx in columns_x]
        top = z + tall
        parts.append(self.prism(x - .12, y - .12, top, width + .24, depth + .24, .26, STONE))
        steps = 5
        for step in range(steps):
            inset = step * (depth + .4) / 2 / steps
            parts.append(self.prism(x - .2, y - .2 + inset, top + .26 + step * .17, width + .3, depth + .4 - 2 * inset, .17, TILES))
            # Le fronton, en pierre, sous l'avancée du toit.
            if step < steps - 1:
                parts.append(self.prism(x + width + .02, y - .02 + inset, top + .26 + step * .17, .08, depth + .04 - 2 * inset, .13, STONE))
        return "".join(parts)

    def stall(self, x, y):
        """Étal à toile rayée, avec ses pots."""
        parts = [self.prism(x + px, y + py, 0, .16, .16, 1.75, LOG) for px, py in ((0, 0), (0, 1.6), (.95, 0))]
        parts += [self.prism(x + .25, y + .15, 0, .55, 1.45, .62, LOG)]
        parts += [self.prism(x + .4, y + .3 + i * .42, .62, .24, .24, .3, TILES if i % 2 else STONE) for i in range(3)]
        parts += [self.prism(x + .95, y + 1.6, 0, .16, .16, 1.55, LOG)]
        for step in range(7):
            parts.append(self.prism(x - .12, y - .12 + step * .29, 1.72, 1.4, .29, .14, CLOTH[step % 2]))
        return "".join(parts)

    def olive(self, x, y):
        return "".join([self.prism(x + .38, y + .38, 0, .26, .26, .95, LOG), self.prism(x, y, .85, 1, 1, .62, LEAVES),
                        self.prism(x + .2, y + .2, 1.47, .62, .62, .36, LEAVES)])

    def citizen(self, x, y, robe, hair=SKIN, walk=None):
        """Passant en tunique. walk : (blocs en x, blocs en y, secondes) pour qu'il fasse les cent pas."""
        colors = ROBES[robe]
        body = "".join([self.prism(x + .04, y + .04, 0, .3, .3, .16, SKIN), self.prism(x, y, .16, .38, .38, .62, colors),
                        self.prism(x - .01, y - .01, .5, .4, .4, .07, ROBES["ochre" if robe == "white" else "white"]),
                        self.prism(x + .01, y + .01, .78, .36, .36, .36, hair)])
        if not walk:
            return body
        dx, dy = (walk[0] - walk[1]) * self.size * .866, (walk[0] + walk[1]) * self.size * .5
        return f'<g class="w" style="--x:{number(dx)}px;--y:{number(dy)}px;animation-duration:{walk[2]}s">{body}</g>'

    def ground(self):
        parts = []
        for total in range(2 * SIZE - 1):
            for x in range(SIZE):
                y = total - x
                if 0 <= y < SIZE:
                    odd = (x + y) % 2
                    colors = (PAVING if odd else PAVING_ALT) if (x, y) in STREETS else (GRASS if odd else GRASS_ALT)
                    parts.append(self.block(x, y, -1, colors))
        return "".join(parts)

    def balloon(self, x, y, z, lines, size=15):
        """Bulle posée à côté de la tête d'un passant, aux couleurs de celles du jeu."""
        px, py = self.point(x, y, z)
        width = max(measure(line, size, "medium") for line in lines) + 26
        height = len(lines) * size * 1.35 + 17
        left, top = px + 16, py - height * .62
        tail = f'<path fill="{MARBLE}" d="M{number(px + 2)} {number(py + 4)}L{number(left + 2)} {number(py - 8)}V{number(py + 8)}z"/>'
        return (tail + box(left, top, width, height, 7, MARBLE, "#C9B48A", 1.5)
                + "".join(text(left + 13, top + 21 + i * size * 1.35, line, size, INK, "medium") for i, line in enumerate(lines)))

    def draw(self, lines):
        return (self.ground() + self.temple(.35, .5) + self.olive(7.4, .4) + self.stall(6.9, 2.2)
                + self.citizen(6.2, 3.3, "ochre", walk=(0, 1.2, 9))
                + self.olive(.6, 7.3) + self.citizen(1.2, 5.3, "blue", walk=(2.2, 0, 11))
                + self.citizen(4.5, 5.75, "white", GREY_HAIR) + self.citizen(5.45, 6.2, "player")
                + self.olive(2.6, 7) + self.citizen(7.6, 5.3, "red", walk=(-1, 0, 8)) + self.olive(7.5, 7.2)
                + self.balloon(4.7, 5.75, 1.25, lines))


GLOW = ("lamp", GOLD, .4)
