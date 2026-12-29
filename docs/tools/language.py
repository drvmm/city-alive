"""Textes anglais des images du README.

Les images sont écrites en français. Le README anglais utilise les mêmes, traduites par la table ENGLISH :

    with english():
        badge(...)     # chaque texte passe par t()

Un texte absent de la table arrête la génération, pour ne jamais publier une image à moitié traduite.
"""
from contextlib import contextmanager

SAME = {"Version", "Minecraft", "Java", "Paper", "GPL-3.0", "Installation", "Options", "Questions",
        "/city path record", "npcs.discreet: true", "rumors.sources.shops", "/rumor review", "/city stats"}

ENGLISH = {
    # Bannière et pied de page
    "PLUGIN PAPER POUR SERVEUR RP": "PAPER PLUGIN FOR RP SERVERS",
    "Des passants qui se promènent dans ta cité et colportent ses rumeurs.":
        "Townsfolk who stroll through your city and spread its rumors.",
    "On raconte qu'un navire": "They say a ship with",
    "aux voiles noires approche…": "black sails is coming…",

    # Badges
    "Serveur": "Server",
    "Dépendances": "Dependencies",
    "aucune": "none",
    "Licence": "License",

    # Performances
    "MESURÉ AVEC 20 JOUEURS ET 20 PASSANTS": "MEASURED WITH 20 PLAYERS AND 20 TOWNSFOLK",
    "le maximum, avec ou sans le plugin": "the maximum, plugin on or off",
    "0,03 ms": "0.03 ms",
    "par tick pour les passants": "per tick for the townsfolk",
    "entité ajoutée sur le serveur": "entities added on the server",
    "Un tick du serveur dure 50 ms": "One server tick lasts 50 ms",
    "serveur : 9 ms": "server: 9 ms",
    "libre": "free",
    "City Alive : ce trait doré, à l'échelle": "City Alive: this golden line, to scale",
    "Avec 20 joueurs et 20 passants : 20 TPS, 0,03 ms par tick pour les passants, aucune entité sur le serveur.":
        "With 20 players and 20 townsfolk: 20 TPS, 0.03 ms per tick for the townsfolk, no entity on the server.",

    # Boutons
    "Passants": "Townsfolk",
    "Rumeurs": "Rumors",
    "Commandes": "Commands",

    # Cartes
    "Des passants": "Townsfolk",
    "Ils suivent les rues que tu as tracées, s'arrêtent, se croisent et bavardent.":
        "They follow the streets you draw, stop, meet and have a chat.",
    "Des rumeurs": "Rumors",
    "Une bulle intrigue le joueur. Un clic droit, et le passant raconte la suite.":
        "A bubble catches the player's eye. Right-click to hear the rest.",
    "/rumor add <texte>": "/rumor add <text>",
    "Jamais sous tes yeux": "Never before your eyes",
    "Ils arrivent par une ruelle, hors de vue de tous les joueurs.":
        "They walk in from an alley, out of sight of every player.",
    "Tes boutiques": "Your shops",
    "Nouvel étal, rupture, prix en baisse : la ville en parle toute seule.":
        "New stall, sold out, price drop: the city talks about it by itself.",
    "Ton accord": "Your approval",
    "Accepte, corrige ou refuse chaque rumeur, avec un droit par source.":
        "Accept, edit or reject each rumor, with one permission per source.",
    "Presque gratuit": "Almost free",
    "Aucune entité sur le serveur : les passants n'existent que chez les joueurs.":
        "No entity on the server: the townsfolk only exist on the players' screens.",
}

_translating = False


@contextmanager
def english():
    global _translating
    _translating = True
    try:
        yield
    finally:
        _translating = False


def t(content):
    """Le texte dans la langue en cours. Les numéros de version restent tels quels."""
    if not _translating or content in SAME or not any(map(str.isalpha, content)):
        return content
    if content in ENGLISH:
        return ENGLISH[content]
    raise KeyError(f"Traduction anglaise absente de language.py : {content}")
