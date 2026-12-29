# Les passants

## Tracer les rues

Les passants marchent sur des chemins que tu traces une fois pour toutes, en marchant.

1. `/city path record`, puis marche au milieu des rues. Des particules montrent le tracé.
2. `/city path stop` pour enregistrer.
3. Recommence dans les autres rues. Passe sur une rue déjà tracée : le carrefour se crée tout seul.

<img src="assets/screenshots/chemins.jpg" width="100%" alt="Les chemins de l'agora affichés en particules, avec leurs carrefours">

| Commande | Effet |
|---|---|
| `/city path show` | Affiche les chemins autour de toi : les rues en bleu, les carrefours en rouge. La même commande les cache. |
| `/city path undo` | Annule la dernière modification. |
| `/city path remove` | Retire la rue où tu te tiens. |
| `/city path weight 5` | Rend la rue où tu te tiens plus fréquentée, de 1 à 10. |

À un carrefour, un passant choisit sa direction au hasard. Il fait rarement demi-tour, s'arrête parfois, regarde autour de lui, et laisse passer les joueurs. Un spectateur, un joueur invisible ou un membre du staff caché passe inaperçu : aucun regard, aucune parole ne trahit sa présence.

> [!NOTE]
> Le chemin s'enregistre à pied. Escaliers et pentes passent sans souci, le vol ne compte pas.

## Leur passer devant

Les passants prennent de la place, comme n'importe qui dans une rue :

- tu ne restes pas dans un passant : le jeu te repousse doucement, comme avec un villageois ;
- si tu cours vers lui, il fait un pas de côté. S'il parle, sa bulle le suit ;
- si tu lui barres la route, il te contourne, ou attend un peu s'il n'a pas la place ;
- entre eux, ils s'évitent, même à un carrefour.

Il s'écarte de moins d'un bloc, jamais dans un mur ni dans le vide, puis reprend sa place. Même dans une ruelle d'un bloc de large, il ne te bloque pas : continue d'avancer, tu passes.

Pour les traverser librement : `npcs.collision: false`.

## Peupler la ville

| Commande | Effet |
|---|---|
| `/city npc populate 20` | Crée vingt passants d'un coup, avec les prénoms de `messages.yml`. |
| `/city npc create Théodore` | Crée un seul passant. |
| `/city npc list` | Liste les habitants et leur identifiant. |
| `/city npc remove theodore` | Fait partir un habitant. |

Tu peux avoir bien plus d'habitants que de passants visibles. `npcs.max-active` et `npcs.max-per-player` fixent combien sortent en même temps, et le plugin fait tourner les autres.

## Leur donner un skin

Avec SkinsRestorer, enregistre tes skins comme d'habitude, puis choisis :

- pour tout le monde : écris leurs noms dans `skins.pool`. Chaque passant en tire un et le garde ;
- pour un seul : `/city npc skin theodore philosophe`.

Dix skins antiques sont fournis dans [`examples/skins`](../examples/skins) : ancienne, berger, citoyenne, ephebe, forgeron, marchand, pecheur, philosophe, potiere et pretresse. Pour en ajouter un à SkinsRestorer, donne-lui l'adresse de l'image :

```
/sr createcustom philosophe https://raw.githubusercontent.com/drvmm/city-alive/main/examples/skins/philosophe.png
```

Sans SkinsRestorer, les passants portent les skins de base de Minecraft.

<img src="assets/screenshots/skins.jpg" width="100%" alt="Les dix skins antiques fournis, côte à côte sur l'agora">

## Un poste, une maison, des horaires

Par défaut, un passant se promène. Tu peux lui donner une vie plus réglée.

| Commande | Effet |
|---|---|
| `/city npc here theodore` | Le poste où tu te tiens, tourné comme toi. Il n'en bouge plus. |
| `/city npc walk theodore` | Il reprend sa promenade. |
| `/city place add forge` | Enregistre un lieu à ta position. |
| `/city npc home theodore forge` | Il habite là. Avec `movement.night: home`, il y rentre la nuit et les rues se vident. |
| `/city npc schedule theodore 8 forge` | Il va à la forge à partir de 8 h, heure du jeu. |
| `/city npc schedule theodore 18:30 fontaine` | Puis à la fontaine à 18 h 30. |

Un passant posté bavarde aussi avec ceux qui passent, et compte lui aussi dans `npcs.max-per-player`.

## Limiter la ville à une zone

Sans zone, les passants sortent partout où il y a des chemins. Avec une zone, le plugin ne regarde même pas les joueurs qui sont ailleurs.

| Commande | Effet |
|---|---|
| `/city zone add agora -46 -34 46 46` | Crée une zone, d'un coin X Z au coin opposé. |
| `/city zone height agora 50 90` | La limite aussi en hauteur. |
| `/city zone list` | Liste les zones. |
| `/city zone remove agora` | Retire la zone. |

## Qui les voit

Chaque joueur affiche ou masque les passants avec `/rp`. Ceux qui jouent leur personnage gardent la ville vivante, les autres ont la paix. Le choix est gardé d'une connexion à l'autre.

| Ce que tu veux | Réglage |
|---|---|
| Tout le monde voit les passants, chacun peut les masquer | Rien à changer |
| Chacun les affiche s'il le souhaite | `npcs.shown-by-default: false` |
| Les réserver à un groupe RP | Retire la permission `cityalive.npcs` au groupe par défaut, puis donne-la au groupe RP |
| Que personne ne puisse changer ce choix | Retire la permission `cityalive.rp` |

Un joueur qui ne les voit pas n'en fait venir aucun, et le plugin ne calcule rien pour lui. S'il les affiche au milieu d'une place, ils arrivent par les rues voisines, comme toujours.

La [zone](#limiter-la-ville-à-une-zone) s'ajoute à ce choix : hors de la ville, personne n'en voit.

> [!NOTE]
> Si un autre plugin a déjà une commande `/rp`, celle-ci reste disponible avec `/cityalive:rp`.

## Personne ne les voit apparaître

Avec `npcs.discreet: true`, un passant n'entre en scène que hors de vue de **tous** les joueurs : derrière un mur, au fond d'une ruelle, ou trop loin pour être dessiné. Ensuite il marche vers les joueurs. Il repart de la même façon.

<img src="assets/screenshots/ruelle.jpg" width="100%" alt="Un passant sort d'une ruelle et rejoint l'agora">

Le serveur ne sait pas si un joueur est en vue F5. Le plugin considère donc que chacun voit de tous les côtés à la fois : se retourner ou changer de vue ne montre jamais une apparition.

Deux conséquences :

- sur une place sans aucun mur, ils viennent de plus loin et mettent plus de temps à arriver ;
- à la connexion ou après une longue téléportation, la ville est déjà peuplée quand le décor s'affiche.

[Retour au README](../README.fr.md) · [Les rumeurs](rumeurs.md) · [Commandes](commandes.md) · [Options](options.md)
