"""Compare la documentation au code, et vérifie les liens, les ancres et les images.

    python3 docs/tools/check.py

Affiche chaque problème et sort en erreur s'il y en a.
"""
import re
import sys
from urllib.parse import unquote

from components import all_images
from theme import ASSETS, JAVA, MINECRAFT, ROOT, VERSION

DOCS = ROOT / "docs"
READMES = [ROOT / "README.md", ROOT / "README.fr.md"]
CHANGELOG = ROOT / "CHANGELOG.md"
PAGES = [*READMES, CHANGELOG, ROOT / "SECURITY.md", *sorted(DOCS.glob("*.md"))]
RESOURCES = ROOT / "src/main/resources"
COMMANDS = ROOT / "src/main/java/fr/drvm/cityalive/command"

problems = []


def without_code(text):
    return re.sub(r"```.*?```", "", text, flags=re.S)


def anchors(page):
    """Ancres que GitHub donne aux titres d'une page."""
    titles = re.findall(r"^#+ (.+)$", without_code(page.read_text("utf-8")), re.M)
    return {re.sub(r"[^\w\- ]", "", title.strip().lower()).replace(" ", "-") for title in titles}


def check_links():
    used = set()
    for page in PAGES:
        text = without_code(page.read_text("utf-8"))
        for link in re.findall(r"\]\(([^)\s]+)\)", text) + re.findall(r'(?:href|src)="([^"]+)"', text):
            if re.match(r"https?:", link):
                continue
            path, _, anchor = unquote(link).partition("#")
            target = (page.parent / path).resolve() if path else page
            if not target.exists():
                problems.append(f"{page.name} : lien mort {link}")
            elif anchor and anchor not in anchors(target):
                problems.append(f"{page.name} : ancre absente {link}")
            used.add(target)
        for image in re.findall(r"<img [^>]*>", text):
            if "alt=" not in image:
                problems.append(f"{page.name} : image sans texte de remplacement {image}")
    for image in ASSETS.rglob("*.*"):
        if image not in used:
            problems.append(f"image inutilisée : {image.relative_to(ASSETS)}")


def check_images():
    for name, content in all_images():
        path = ASSETS / name
        if not path.exists() or path.read_text("utf-8") != content:
            problems.append(f"image à régénérer avec build.py : {name}")


def check_translation():
    """Les deux README ont les mêmes sections, les mêmes liens, les mêmes images et les mêmes commandes."""
    outlines = []
    for page in READMES:
        text = page.read_text("utf-8").replace("docs/assets/en/", "docs/assets/")
        links = set(re.findall(r"\]\(([^)#\s][^)\s]*)\)", text) + re.findall(r'(?:href|src)="([^"#][^"]*)"', text))
        outlines.append({
            "titres": re.findall(r"^(#+) ", without_code(text), re.M),
            "liens": links - {readme.name for readme in READMES},
            "commandes": set(re.findall(r"`(/[a-z]+(?: [a-z]+)?)", text)),
            "options": set(re.findall(r"`([a-z-]+(?:\.[a-z-]+)*)`", text)),
        })
    for what, english in outlines[0].items():
        french = outlines[1][what]
        if english != french:
            detail = sorted(english ^ french) if isinstance(english, set) else f"{len(english)} et {len(french)}"
            problems.append(f"README : {what} différents entre l'anglais et le français, {detail}")


def option_paths(config):
    """Chemins des options de config.yml (« rumors.sources.shops.enabled »), sans dépendre d'une bibliothèque YAML."""
    found, parents = set(), []
    for line in config.splitlines():
        match = re.match(r"( *)([a-z-]+):(.*)", line)
        if not match:
            continue
        depth = len(match[1]) // 2
        parents[depth:] = [match[2]]
        if match[3].strip():
            found.add(".".join(parents))
    return found


def compare(what, expected, documented):
    for name in sorted(expected - documented):
        problems.append(f"{what} non documentée : {name}")
    for name in sorted(documented - expected):
        problems.append(f"{what} documentée mais absente du code : {name}")


def documented_options():
    """Options de options.md : une ligne « enabled » sous le titre « rumors.sources.shops » donne le chemin entier."""
    found, section = set(), ""
    for line in (DOCS / "options.md").read_text("utf-8").splitlines():
        if title := re.match(r"##+ (?:`([a-z.-]+)`)?", line):
            section = title[1] or ""
        elif row := re.match(r"\| `([a-z.-]+)` \|", line):
            found.add(f"{section}.{row[1]}")
        elif not section:
            found.update(re.findall(r"^`([a-z-]+)`", line))
    return found


def check_source():
    compare("option", option_paths((RESOURCES / "config.yml").read_text("utf-8")), documented_options())

    manifest = (RESOURCES / "plugin.yml").read_text("utf-8")
    usage = (DOCS / "commandes.md").read_text("utf-8")
    compare("permission", set(re.findall(r"^  (cityalive\.[a-z.*-]+):", manifest, re.M)),
            set(re.findall(r"^\| `(cityalive\.[a-z.*-]+)`", usage, re.M)))

    code = "\n".join(path.read_text("utf-8") for path in COMMANDS.glob("*.java"))
    literals = set(re.findall(r'literal\("([a-z]+)"\)', code))
    everything = "\n".join(page.read_text("utf-8") for page in PAGES)
    for command in re.findall(r"`/(?:city|cityalive|rumor)((?: [a-z]+)*)", everything):
        words = command.split()
        # « /city npc create » : le premier mot est un groupe, le second se vérifie aussi.
        for word in words[:2 if words[:1] and words[0] in ("npc", "path", "place", "zone") else 1]:
            if word not in literals:
                problems.append(f"commande citée mais absente du code : {command.strip()}")

    for readme in READMES:
        text = readme.read_text("utf-8")
        for label in (f"Version {VERSION}", f"Minecraft {MINECRAFT}", f"Java {JAVA}"):
            if f'alt="{label}' not in text:
                problems.append(f"{readme.name} : badge à corriger, attendu {label}")
    if f"\n## {VERSION} (" not in CHANGELOG.read_text("utf-8"):
        problems.append(f"CHANGELOG.md : pas de notes pour la version {VERSION}")
    for jar in re.findall(r"CityAlive-([\d.]+)\.jar", everything):
        if jar != VERSION:
            problems.append(f"version du fichier .jar incorrecte : {jar}")


check_links()
check_images()
check_translation()
check_source()
print("\n".join(problems) or f"{len(PAGES)} pages vérifiées, aucun problème.")
sys.exit(bool(problems))
