"""Tout ce qui se règle à un seul endroit : couleurs, dimensions, versions et chemins."""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "docs/assets"

NIGHT = "#0A1222"      # fond principal
SURFACE = "#121D33"    # badges et boutons
CARD = "#17253F"       # cartes
BORDER = "#2E4266"
AEGEAN = "#5CC8F2"     # accent principal
TERRACOTTA = "#F0925A" # second accent
GOLD = "#FFD35C"
OLIVE = "#A8D672"
MARBLE = "#F6ECD6"     # fond des bulles en jeu (bubbles.background)
INK = "#3A2A1C"        # texte des bulles en jeu (bubbles.text)
SNOW = "#F7FAFF"       # texte principal
MIST = "#B4C1D8"       # texte secondaire

WIDE = 1200            # largeur des bannières et séparateurs


def _find(pattern, path):
    match = re.search(pattern, (ROOT / path).read_text("utf-8"))
    if not match:
        raise SystemExit(f"{path} : rien ne correspond à {pattern}")
    return match[1]


VERSION = _find(r'(?m)^version\s*=\s*"([^"]+)"', "build.gradle.kts")
JAVA = _find(r"JavaLanguageVersion\.of\((\d+)\)", "build.gradle.kts")
MINECRAFT = _find(r"api-version:\s*'?\"?([\d.]+)", "src/main/resources/plugin.yml")
