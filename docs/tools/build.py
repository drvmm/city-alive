"""Dessine toutes les images de docs/assets, sauf les captures d'écran.

    python3 docs/tools/build.py          écrit les images
    python3 docs/tools/build.py --check  vérifie seulement qu'elles sont à jour
"""
import sys

from components import all_images
from theme import ASSETS

outdated = []
for name, content in all_images():
    path = ASSETS / name
    if path.exists() and path.read_text("utf-8") == content:
        continue
    outdated.append(name)
    if "--check" not in sys.argv:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, "utf-8")

print("\n".join(outdated) or "Images à jour.")
sys.exit(bool(outdated) and "--check" in sys.argv)
