"""Les images du README : bannière, badges, boutons, cartes, séparateurs et pied de page."""
import scene
from icons import icon
from language import english, t
from svg import (block_width, blocks, box, cube, document, glow, light, measure, paragraph, particles, pill, text)
from theme import AEGEAN, BORDER, GOLD, JAVA, MARBLE, MINECRAFT, MIST, NIGHT, OLIVE, SNOW, SURFACE, TERRACOTTA, VERSION, WIDE

NAME = "City Alive"
TAGLINE = "Des passants qui se promènent dans ta cité et colportent ses rumeurs."
RUMOR = ("On raconte qu'un navire", "aux voiles noires approche…")
AMBIENT = (GOLD, TERRACOTTA, AEGEAN)


def banner():
    height = 470
    agora = scene.Scene(880, 152, 31)
    body = (light("sun", 880, 250, 520, 330) + light("left", 120, 60, 420, 260)
            + particles(7, 34, (30, 24, 1140, 420), AMBIENT, clear=(40, 90, 1110, 340))
            + agora.draw([t(line) for line in RUMOR])
            + text(62, 108, t("PLUGIN PAPER POUR SERVEUR RP"), 21, AEGEAN, "mono")
            + blocks(62, 140, "CITY", 84, SNOW, 9, "#4A5F8C")
            + blocks(62, 246, "ALIVE", 84, GOLD, 9, "#96602A")
            + paragraph(62, 382, t(TAGLINE), 27, 550, SNOW, "medium", 1.3))
    defs = glow("sun", "#3E7FC4", .46) + glow("left", "#C4683A", .2)
    return document(WIDE, height, f"{NAME}. {t(TAGLINE)}", body, defs, radius=24)


def footer():
    unit = 34 / 7.24
    width = block_width("CITY ALIVE", unit)
    ground = "".join(cube(12 + i * 42, 128 + (i * 7 % 3) * 5, 24, *(scene.PAVING if i % 2 else scene.PAVING_ALT)) for i in range(29))
    body = (light("tint", 600, 40, 520, 150) + particles(21, 26, (40, 14, 1120, 100), AMBIENT, clear=(200, 0, 800, 125))
            + ground + blocks(600 - width / 2, 30, "CITY ALIVE", 34, SNOW, 4, "#4A5F8C")
            + text(600, 104, t(TAGLINE), 22, MIST, "medium", "middle"))
    return document(WIDE, 160, f"{NAME}. {t(TAGLINE)}", body, glow("tint", "#3E7FC4", .34), radius=24)


def badge(name, label, value):
    label, value = t(label), t(value)
    size, x = 13, 30
    middle = x + measure(f"{label} ", size, "body")
    width = round(middle + measure(value, size, "bold") + 11)
    return document(width, 30, f"{label} {value}",
                    box(.5, .5, width - 1, 29, 7, SURFACE, BORDER, 1) + icon(name, 8, 7, 16)
                    + text(x, 19.5, label, size, MIST) + text(middle, 19.5, value, size, SNOW, "bold"))


def button(name, label, color):
    width, height, label = 132, 72, t(label)
    body = (box(.5, .5, width - 1, height - 1, 11, SURFACE, BORDER, 1) + light("tint", 66, 6, 72, 47)
            + icon(name, 52, 9, 28) + text(66, 57, label, 13.5, SNOW, "bold", "middle", fit=120))
    return document(width, height, label, body, glow("tint", color, .26))


def feature(name, title, description, setting, color):
    title, description, setting = t(title), t(description), t(setting)
    body = (f'<rect width="600" height="238" fill="{SURFACE}"/>'
            + light("tint", 48, 36, 217, 153) + icon(name, 28, 25, 54)
            + text(101, 65, title, 35, SNOW, "title", fit=470)
            + paragraph(32, 113, description, 26, 539, MIST, leading=1.3)
            + pill(29, 171, setting, 21, color, NIGHT, BORDER, fit=540)[0])
    return document(600, 238, f"{title}. {description}", body, glow("tint", color, .2), radius=20)


def cost():
    """Un tick de 50 ms dessiné à l'échelle : la part du serveur, puis celle du plugin. Relevés : docs/performances.md"""
    left, width, top = 62, 1076, 258
    tick, server, plugin = 50, 9, .034
    scale = width / tick
    used = left + server * scale
    facts = (("20 TPS", "le maximum, avec ou sans le plugin", OLIVE), (t("0,03 ms"), "par tick pour les passants", GOLD),
             ("0", "entité ajoutée sur le serveur", AEGEAN))
    body = light("cost", 240, 60, 620, 240) + text(left, 58, t("MESURÉ AVEC 20 JOUEURS ET 20 PASSANTS"), 19, AEGEAN, "mono")
    for i, (value, label, color) in enumerate(facts):
        x = left + i * 376
        body += box(x, 92, 5, 82, 2, color, "none", 0) + text(x + 24, 136, value, 50, SNOW, "title")
        body += text(x + 24, 170, t(label), 20, MIST, "medium", fit=330)
    body += (text(left, 240, t("Un tick du serveur dure 50 ms"), 20, SNOW, "medium")
             + box(left, top, width, 44, 8, SURFACE, BORDER, 2)
             + box(left, top, server * scale, 44, 8, "#5B74A6", "none", 0)
             + box(used - plugin * scale, top - 8, plugin * scale, 78, 0, GOLD, "none", 0)
             + text(left + 18, top + 29, t("serveur : 9 ms"), 19, SNOW, "medium", fit=server * scale - 30)
             + text(used + 24, top + 29, t("libre"), 19, MIST, "medium")
             + text(used + 12, top + 74, t("City Alive : ce trait doré, à l'échelle"), 20, SNOW, "medium"))
    return document(WIDE, 366, t("Avec 20 joueurs et 20 passants : 20 TPS, 0,03 ms par tick pour les passants, aucune entité sur le serveur."),
                    body, glow("cost", "#3E7FC4", .3), radius=24)


def divider():
    """Un rameau d'olivier entre deux filets ; fond transparent et teintes moyennes, lisibles sur thème clair comme sombre."""
    line = "".join(f'<linearGradient id="{key}"><stop stop-color="#7D8CA8" stop-opacity="{a}"/>'
                   f'<stop offset="1" stop-color="#7D8CA8" stop-opacity="{b}"/></linearGradient>'
                   for key, a, b in (("l", 0, .8), ("r", .8, 0)))
    rules = ('<rect x="120" y="27" width="430" height="2" fill="url(#l)"/>'
             '<rect x="650" y="27" width="430" height="2" fill="url(#r)"/>')
    return document(WIDE, 56, "Rameau d'olivier", rules + icon("olive", 578, 6, 44), line)


BADGES = {
    "version": ("olive", "Version", VERSION),
    "minecraft": ("cube", "Minecraft", MINECRAFT),
    "paper": ("server", "Serveur", "Paper"),
    "java": ("command", "Java", f"{JAVA}+"),
    "dependances": ("seal", "Dépendances", "aucune"),
    "license": ("book", "Licence", "GPL-3.0"),
}

BUTTONS = {
    "installation": ("server", "Installation", OLIVE),
    "passants": ("citizen", "Passants", GOLD),
    "rumeurs": ("rumor", "Rumeurs", TERRACOTTA),
    "commandes": ("command", "Commandes", AEGEAN),
    "options": ("wrench", "Options", MIST),
    "questions": ("book", "Questions", GOLD),
}

FEATURES = {
    "passants": ("citizen", "Des passants", "Ils suivent les rues que tu as tracées, s'arrêtent, se croisent et bavardent.",
                 "/city path record", GOLD),
    "rumeurs": ("rumor", "Des rumeurs", "Une bulle intrigue le joueur. Un clic droit, et le passant raconte la suite.",
                "/rumor add <texte>", TERRACOTTA),
    "apparition": ("unseen", "Jamais sous tes yeux", "Ils arrivent par une ruelle, hors de vue de tous les joueurs.",
                   "npcs.discreet: true", AEGEAN),
    "boutiques": ("merchant", "Tes boutiques", "Nouvel étal, rupture, prix en baisse : la ville en parle toute seule.",
                  "rumors.sources.shops", GOLD),
    "validation": ("seal", "Ton accord", "Accepte, corrige ou refuse chaque rumeur, avec un droit par source.",
                   "/rumor review", OLIVE),
    "legerete": ("feather", "Presque gratuit", "Aucune entité sur le serveur : les passants n'existent que chez les joueurs.",
                 "/city stats", AEGEAN),
}


def readme_images():
    """Les images qui portent du texte, dans la langue en cours."""
    yield "banner.svg", banner()
    yield "cost.svg", cost()
    yield "footer.svg", footer()
    yield from ((f"badges/{key}.svg", badge(*value)) for key, value in BADGES.items())
    yield from ((f"navigation/{key}.svg", button(*value)) for key, value in BUTTONS.items())
    yield from ((f"features/{key}.svg", feature(*value)) for key, value in FEATURES.items())


def all_images():
    """Chemin de chaque image, sous docs/assets, et son contenu. Celles du README anglais sont dans en/."""
    images = {"divider.svg": divider(), **dict(readme_images())}
    with english():
        images |= {f"en/{name}": content for name, content in readme_images()}
    return images.items()
