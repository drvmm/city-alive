# Commandes et permissions

`/city` est le raccourci de `/cityalive`.

## La ville

| Commande | Effet |
|---|---|
| `/city help` | Les commandes que tu peux utiliser, expliquées dans le chat. `/city help npc` détaille celles des passants, de même pour `path`, `zone`, `place` et `rumor`. |
| `/city stats` | Passants actifs, temps pris par tick, plugins reliés. |
| `/city reload` | Relit la configuration, les textes, les passants et les zones. |
| `/city path record` · `stop` · `undo` · `remove` · `weight <1-10>` · `show` | [Tracer les rues](passants.md#tracer-les-rues) |
| `/city npc create <nom>` · `populate <nombre>` · `remove <id>` · `list` | [Peupler la ville](passants.md#peupler-la-ville) |
| `/city npc skin <id> <skin>` | [Changer un skin](passants.md#leur-donner-un-skin) |
| `/city npc here <id>` · `walk <id>` · `home <id> <lieu>` · `schedule <id> <heure> <lieu>` | [Poste, maison et horaires](passants.md#un-poste-une-maison-des-horaires) |
| `/city place add <nom>` · `remove <nom>` · `list` | Les lieux des horaires |
| `/city zone add <nom> <x z> <x z>` · `height <nom> <bas> <haut>` · `remove <nom>` · `list` | [Limiter la ville](passants.md#limiter-la-ville-à-une-zone) |

`path`, `npc here` et `place add` se servent de ta position : ils ne marchent pas depuis la console.

## Pour chaque joueur

| Commande | Effet |
|---|---|
| `/rp` | [Affiche ou masque les passants](passants.md#qui-les-voit), pour soi. |

## Les rumeurs

| Commande | Effet |
|---|---|
| `/rumor` | Ouvre la fenêtre pour proposer une rumeur, si les joueurs y ont droit. |
| `/rumor propose <texte>` | La même chose, avec le texte déjà écrit. |
| `/rumor add <texte>` | Lance une rumeur au nom de l'équipe. |
| `/rumor list` · `/rumor remove <id>` | Liste les rumeurs, en retire une. |
| `/rumor review` | Ouvre les rumeurs en attente. |
| `/rumor approve <id>` · `/rumor reject <id> <raison>` | Répond sans ouvrir de fenêtre. |

## Permissions

| Permission | Donne le droit de | Au départ |
|---|---|---|
| `cityalive.admin` | Gérer la ville avec `/city` | Opérateurs |
| `cityalive.npcs` | Voir les passants. Sans elle, il n'y en a aucun autour du joueur | Tout le monde |
| `cityalive.rp` | Les afficher ou les masquer pour soi avec `/rp` | Tout le monde |
| `cityalive.rumor.create` | Proposer une rumeur, si la source `players` est active | Tout le monde |
| `cityalive.rumor.staff` | `/rumor add`, `list` et `remove` | Opérateurs |
| `cityalive.rumor.bypass` | Lancer ses rumeurs sans validation | Personne |
| `cityalive.rumor.see-author` | Voir d'où vient une rumeur et qui l'a lancée | Opérateurs |
| `cityalive.rumor.approve.shops` | Valider les rumeurs des boutiques | Opérateurs |
| `cityalive.rumor.approve.staff` | Valider celles de l'équipe | Opérateurs |
| `cityalive.rumor.approve.players` | Valider celles des joueurs | Opérateurs |
| `cityalive.rumor.approve.*` | Valider toutes les rumeurs | Personne |

[Retour au README](../README.fr.md) · [Les passants](passants.md) · [Les rumeurs](rumeurs.md) · [Options](options.md)
