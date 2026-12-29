"""Dessine les skins d'exemple de `examples/skins` : dix habitants d'une cité grecque.

Usage : python3 docs/tools/skins.py          (demande Pillow)

Chaque skin suit le modèle « classique » de Minecraft (64 × 64, bras de 4 pixels). Un corps est une suite de
boîtes : on peint chaque face avec son relief, puis les plis du tissu, puis la seconde couche (couronne, voile,
manteau).
"""

import random
from pathlib import Path

from PIL import Image

SORTIE = Path(__file__).resolve().parents[2] / "examples" / "skins"

# Origine de chaque boîte dans l'image, puis largeur, hauteur et profondeur.
BOITES = {
    "tete": ((0, 0), 8, 8, 8), "coiffe": ((32, 0), 8, 8, 8),
    "corps": ((16, 16), 8, 12, 4), "manteau": ((16, 32), 8, 12, 4),
    "bras_d": ((40, 16), 4, 12, 4), "bras_g": ((32, 48), 4, 12, 4),
    "manche_d": ((40, 32), 4, 12, 4), "manche_g": ((48, 48), 4, 12, 4),
    "jambe_d": ((0, 16), 4, 12, 4), "jambe_g": ((16, 48), 4, 12, 4),
    "jupe_d": ((0, 32), 4, 12, 4), "jupe_g": ((0, 48), 4, 12, 4),
}
COTES = ("droite", "avant", "gauche", "arriere")
OMBRE = {"droite": -10, "avant": 0, "gauche": -10, "arriere": -6, "dessus": 6, "dessous": -26}


def teinte(couleur, ecart):
    return tuple(max(0, min(255, c + ecart)) for c in couleur) + (255,)


class Skin:
    def __init__(self, nom):
        self.nom, self.image, self.hasard = nom, Image.new("RGBA", (64, 64)), random.Random(nom)

    def face(self, boite, cote):
        (x, y), l, h, p = BOITES[boite]
        return {"dessus": (x + p, y, l, p), "dessous": (x + p + l, y, l, p), "droite": (x, y + p, p, h),
                "avant": (x + p, y + p, l, h), "gauche": (x + p + l, y + p, p, h),
                "arriere": (x + 2 * p + l, y + p, l, h)}[cote]

    def point(self, boite, cote, x, y, couleur, ecart=0):
        fx, fy, l, h = self.face(boite, cote)
        if 0 <= x < l and 0 <= y < h:
            self.image.putpixel((fx + x, fy + y), teinte(couleur, ecart + OMBRE[cote]))

    def bande(self, boite, couleur, debut=0, fin=99, plis=0, grain=4, cotes=COTES):
        """Peint des lignes tout autour d'une boîte. `plis` creuse des colonnes, comme un tissu qui tombe."""
        tour = 0
        for cote in cotes:
            _, _, l, h = self.face(boite, cote)
            for x in range(l):
                creux = (-plis if (tour + x) % 3 == 0 else plis // 3 if (tour + x) % 3 == 1 else 0)
                for y in range(debut, min(fin, h)):
                    self.point(boite, cote, x, y, couleur, creux - (y - debut) + self.hasard.randint(-grain, grain))
            tour += l

    def bout(self, boite, cote, couleur, grain=4):
        _, _, l, h = self.face(boite, cote)
        for x in range(l):
            for y in range(h):
                self.point(boite, cote, x, y, couleur, self.hasard.randint(-grain, grain))

    # --- le corps -----------------------------------------------------------------------------------------------

    def peau(self, couleur):
        for boite in ("tete", "corps", "bras_d", "bras_g", "jambe_d", "jambe_g"):
            self.bande(boite, couleur, grain=3)
            self.bout(boite, "dessus", couleur, 3)
            self.bout(boite, "dessous", couleur, 3)
        self.teint = couleur

    def visage(self, yeux, sourcils, levres=None):
        for x, iris in ((1, False), (2, True), (5, True), (6, False)):
            self.point("tete", "avant", x, 4, yeux if iris else (244, 240, 232))
        for x in (1, 2, 5, 6):
            self.point("tete", "avant", x, 3, sourcils)
        for x in (3, 4):
            self.point("tete", "avant", x, 5, self.teint, -20)
            self.point("tete", "avant", x, 6, levres or self.teint, 0 if levres else -42)

    def cheveux(self, couleur, nuque=6, tempes=4, frange=(2, 1, 1, 2, 1, 1, 1, 2), boite="tete"):
        self.bout(boite, "dessus", couleur, 9)
        self.bande(boite, couleur, 0, nuque, 6, 6, ("arriere",))
        self.bande(boite, couleur, 0, tempes, 5, 6, ("droite", "gauche"))
        for x, h in enumerate(frange):
            for y in range(h):
                self.point(boite, "avant", x, y, couleur, self.hasard.randint(-8, 8))

    def barbe(self, couleur, longueur=0):
        for cote in ("droite", "gauche"):
            for x in range(8):
                proche = x if cote == "droite" else 7 - x
                for y in range(8):
                    if (proche >= 4 and y >= 6) or (proche >= 6 and y >= 3):
                        self.point("tete", cote, x, y, couleur, self.hasard.randint(-8, 8))
        for x in range(8):
            for y in range(5, 8):
                if (y == 5 and x in (0, 7)) or (y == 6 and x not in (3, 4)) or y == 7:
                    self.point("tete", "avant", x, y, couleur, self.hasard.randint(-8, 8))
        for x in (2, 3, 4, 5):
            self.point("tete", "avant", x, 5, couleur, -8) if x in (2, 5) else None
        self.bout("tete", "dessous", couleur, 6)
        for y in range(longueur):
            for x in range(1 + y, 7 - y):
                self.point("manteau", "avant", x, y, couleur, self.hasard.randint(-8, 8))

    # --- les habits ---------------------------------------------------------------------------------------------

    def chiton(self, tissu, lisere, ceinture, bas=7, manches=4, epaule_nue=False):
        self.bout("corps", "dessus", tissu)
        self.bout("corps", "dessous", tissu)
        self.bande("corps", tissu, plis=12)
        self.bande("corps", ceinture, 8, 9, grain=6)
        for x in (3, 4):
            self.point("corps", "avant", x, 0, self.teint)
        for boite in ("bras_d", "bras_g"):
            if epaule_nue and boite == "bras_d":
                continue
            self.bout(boite, "dessus", tissu)
            self.bande(boite, tissu, 0, manches, 9)
            self.bande(boite, lisere, manches - 1, manches)
        for boite in ("jambe_d", "jambe_g"):
            self.bout(boite, "dessus", tissu)
            self.bande(boite, tissu, 0, bas, 12)
            self.bande(boite, lisere, bas - 1, bas)
        if epaule_nue:
            for y in range(6):
                for x in range(4 - y * 2 // 3):
                    self.point("corps", "avant", x, y, self.teint, -4)
                    self.point("corps", "arriere", 7 - x, y, self.teint, -4)
            for y in range(4):
                for x in range(4):
                    self.point("corps", "droite", x, y, self.teint)
            for x in range(4):
                for y in range(4):
                    self.point("corps", "dessus", x, y, self.teint)

    def himation(self, tissu, lisere, bas=6):
        """Le grand manteau : il part de l'épaule gauche, barre la poitrine et couvre une jambe."""
        for y in range(12):
            bord = 7 - y if y < 8 else 0
            for x in range(8):
                if x >= bord:
                    couleur = lisere if x == bord and y < 8 else tissu
                    pli = -13 if (x + y) % 3 == 0 else 4
                    self.point("manteau", "avant", x, y, couleur, pli if couleur is tissu else 0)
                if 7 - x >= bord:
                    couleur = lisere if 7 - x == bord and y < 8 else tissu
                    self.point("manteau", "arriere", x, y, couleur, -13 if (x - y) % 3 == 0 else 4)
        self.bande("manteau", tissu, 0, 12, 12, cotes=("gauche",))
        self.bande("manteau", tissu, 6, 12, 12, cotes=("droite",))
        for x in range(4, 8):
            for y in range(4):
                self.point("manteau", "dessus", x, y, tissu, self.hasard.randint(-4, 4))
        self.bout("manche_g", "dessus", tissu)
        self.bande("manche_g", tissu, 0, 7, 11)
        self.bande("manche_g", lisere, 6, 7)
        for boite, fin in (("jupe_d", bas - 2), ("jupe_g", bas)):
            self.bande(boite, tissu, 0, fin, 12)
            self.bande(boite, lisere, fin - 1, fin)

    def cape(self, tissu, lisere, agrafe):
        """La chlamyde : un manteau court agrafé sur l'épaule droite."""
        self.bande("manteau", tissu, 0, 12, 13, cotes=("arriere",))
        self.bande("manteau", lisere, 11, 12, cotes=("arriere",))
        self.bout("manteau", "dessus", tissu)
        for y in range(5):
            for x in range(8):
                if x + y >= 3 and y <= 1 + x // 2:
                    self.point("manteau", "avant", x, y, tissu, -12 if (x + 2 * y) % 3 == 0 else 3)
        self.bout("manche_g", "dessus", tissu)
        self.bande("manche_g", tissu, 0, 6, 11)
        self.bande("manche_g", lisere, 5, 6)
        self.point("manteau", "avant", 1, 1, agrafe, 20)
        self.point("manteau", "avant", 2, 1, agrafe)

    def tablier(self, cuir):
        for boite, cotes in (("manteau", ("avant",)),):
            self.bande(boite, cuir, 4, 12, 5, 7, cotes)
        for boite in ("jupe_d", "jupe_g"):
            self.bande(boite, cuir, 0, 6, 5, 7, ("avant",))
        for y in range(4):
            self.point("manteau", "avant", 7 - y // 2, y, cuir, -14)

    def sandales(self, cuir, lacets=4):
        for boite in ("jambe_d", "jambe_g"):
            self.bout(boite, "dessous", cuir)
            self.bande(boite, cuir, 11, 12, grain=6)
            for y in range(11 - lacets, 11):
                if y % 2:
                    self.bande(boite, cuir, y, y + 1, grain=6)
                else:
                    self.point(boite, "avant", 1, y, cuir, 6)
                    self.point(boite, "avant", 2, y, cuir, 6)

    def bracelet(self, metal, bras="bras_d", y=9):
        self.bande(bras, metal, y, y + 1, 10, 12)

    # --- la tête ------------------------------------------------------------------------------------------------

    def couronne(self, feuille, y=1):
        for cote in COTES:
            for x in range(8):
                self.point("coiffe", cote, x, y, feuille, 14 if x % 2 else -14)
                if x % 2 == 0:
                    self.point("coiffe", cote, x, y - 1, feuille, 4)

    def bandeau(self, tissu, y=2):
        self.bande("coiffe", tissu, y, y + 1, 6)

    def chignon(self, cheveux, ruban):
        for x in range(2, 6):
            for y in range(1, 6):
                if (x, y) not in ((2, 1), (5, 1), (2, 5), (5, 5)):
                    self.point("coiffe", "arriere", x, y, ruban if y == 3 else cheveux, self.hasard.randint(-8, 14))

    def longs(self, cheveux):
        """Des cheveux qui tombent sur les épaules et dans le dos."""
        self.bande("coiffe", cheveux, 1, 8, 8, 6, ("arriere",))
        for cote in ("droite", "gauche"):
            for x in range(8):
                proche = x if cote == "droite" else 7 - x
                if proche < 6:
                    for y in range(1, 8):
                        self.point("coiffe", cote, x, y, cheveux, self.hasard.randint(-10, 6))
        self.bande("manteau", cheveux, 0, 5, 9, 6, ("arriere",))

    def voile(self, tissu, lisere):
        self.bout("coiffe", "dessus", tissu)
        self.bande("coiffe", tissu, 0, 8, 10, cotes=("arriere", "droite", "gauche"))
        for x in range(8):
            self.point("coiffe", "avant", x, 0, lisere)
        for cote, x in (("droite", 7), ("gauche", 0)):
            for y in range(8):
                self.point("coiffe", cote, x, y, lisere)

    def bonnet(self, feutre):
        """Le pilos, bonnet de feutre des artisans et des marins."""
        self.bout("coiffe", "dessus", feutre, 7)
        self.bande("coiffe", feutre, 0, 3, 5, 6)
        self.bande("coiffe", feutre, 2, 3, 0, 3)
        for cote in COTES:
            for x in range(8):
                self.point("coiffe", cote, x, 2, feutre, -26)

    def enregistrer(self):
        SORTIE.mkdir(parents=True, exist_ok=True)
        self.image.save(SORTIE / f"{self.nom}.png", optimize=True)


CLAIR, MAT, HALE, BRUN = (232, 190, 156), (212, 162, 122), (190, 136, 96), (142, 94, 64)
LIN, IVOIRE, OCRE, TERRE = (236, 228, 208), (246, 242, 230), (214, 158, 62), (178, 84, 54)
EGEE, NUIT, OLIVE, POURPRE = (62, 128, 168), (44, 62, 104), (122, 132, 74), (118, 54, 104)
OR, CUIR, SAUGE, GRIS = (222, 178, 74), (112, 72, 42), (92, 142, 74), (196, 192, 184)
NOIR, CHATAIN, BLOND, ROUX = (40, 32, 30), (92, 60, 38), (204, 160, 88), (150, 74, 38)


def philosophe():
    s = Skin("philosophe")
    s.peau(MAT); s.chiton(LIN, GRIS, CUIR, 9); s.himation(IVOIRE, EGEE, 9)
    s.cheveux(GRIS, 6, 4, (1, 0, 0, 0, 0, 0, 0, 1)); s.visage((84, 104, 120), GRIS); s.barbe(GRIS, 3); s.sandales(CUIR)
    return s


def marchand():
    s = Skin("marchand")
    s.peau(HALE); s.chiton(TERRE, OR, CUIR, 7); s.cheveux(NOIR); s.visage((60, 40, 26), NOIR); s.barbe(NOIR)
    s.bonnet((168, 134, 92)); s.bracelet(OR); s.sandales(CUIR)
    return s


def citoyenne():
    s = Skin("citoyenne")
    s.peau(CLAIR); s.chiton(OCRE, IVOIRE, TERRE, 11, 3); s.cheveux(CHATAIN, 7, 5, (3, 2, 1, 1, 1, 1, 2, 3))
    s.visage((74, 98, 62), CHATAIN, (186, 92, 82)); s.chignon(CHATAIN, IVOIRE); s.bandeau(IVOIRE, 1); s.bracelet(OR); s.sandales(CUIR, 0)
    return s


def pretresse():
    s = Skin("pretresse")
    s.peau(MAT); s.chiton(IVOIRE, OR, OR, 11, 5); s.cheveux(NOIR, 8, 6, (4, 2, 1, 1, 1, 1, 2, 4))
    s.visage((64, 44, 30), NOIR, (170, 78, 74)); s.longs(NOIR); s.couronne(OR); s.bracelet(OR); s.bracelet(OR, "bras_g"); s.sandales(OR, 0)
    return s


def forgeron():
    s = Skin("forgeron")
    s.peau(BRUN); s.chiton((150, 138, 118), (108, 98, 82), CUIR, 6, 3, True); s.tablier((104, 66, 40))
    s.cheveux(NOIR, 5, 3, (1, 1, 0, 0, 0, 0, 1, 1)); s.visage((46, 30, 20), NOIR); s.barbe(NOIR, 1); s.bandeau(TERRE)
    s.bracelet(CUIR); s.bracelet(CUIR, "bras_g"); s.sandales(CUIR)
    return s


def berger():
    s = Skin("berger")
    s.peau(HALE); s.chiton((198, 176, 136), (150, 122, 82), CUIR, 6); s.cape((224, 214, 192), (188, 172, 142), CUIR)
    s.cheveux(ROUX, 6, 5, (3, 2, 2, 1, 2, 1, 2, 3)); s.visage((88, 112, 74), ROUX); s.barbe(ROUX); s.sandales(CUIR, 5)
    return s


def ephebe():
    s = Skin("ephebe")
    s.peau(CLAIR); s.chiton(IVOIRE, EGEE, OR, 6, 3); s.cape(EGEE, OR, OR)
    s.cheveux(BLOND, 6, 4, (3, 2, 2, 1, 1, 2, 2, 3)); s.visage((66, 118, 158), (168, 124, 62)); s.couronne(SAUGE); s.sandales(CUIR, 4)
    return s


def ancienne():
    s = Skin("ancienne")
    s.peau(MAT); s.chiton(LIN, POURPRE, POURPRE, 11, 5); s.himation(POURPRE, OR, 10)
    s.cheveux(GRIS, 7, 5, (2, 1, 1, 1, 1, 1, 1, 2)); s.visage((88, 92, 96), GRIS, (168, 104, 92)); s.voile(POURPRE, OR); s.sandales(CUIR, 0)
    return s


def pecheur():
    s = Skin("pecheur")
    s.peau(HALE); s.chiton((74, 134, 128), IVOIRE, (206, 184, 138), 6, 3, True)
    s.cheveux(CHATAIN, 5, 4, (2, 1, 1, 0, 0, 1, 1, 2)); s.visage((60, 96, 110), CHATAIN); s.barbe(CHATAIN); s.bandeau((186, 60, 48), 1)
    s.sandales(CUIR, 1)
    return s


def potiere():
    s = Skin("potiere")
    s.peau(BRUN); s.chiton(OLIVE, (214, 196, 140), TERRE, 10, 4); s.cheveux(NOIR, 8, 6, (3, 2, 2, 1, 1, 2, 2, 3))
    s.visage((48, 32, 22), NOIR, (150, 74, 64)); s.chignon(NOIR, TERRE); s.bandeau(TERRE, 1); s.bracelet((204, 120, 70)); s.sandales(CUIR, 1)
    return s


TOUS = (philosophe, marchand, citoyenne, pretresse, forgeron, berger, ephebe, ancienne, pecheur, potiere)

if __name__ == "__main__":
    for dessin in TOUS:
        dessin().enregistrer()
    print(f"{len(TOUS)} skins dans {SORTIE}")
