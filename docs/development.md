# Guide de développement

## Architecture

Un passant n'existe que chez les joueurs proches : le serveur calcule sa position et leur envoie des paquets. Il n'y a aucune entité dans le monde, donc rien à sauvegarder, ni à nettoyer après un arrêt brutal.

```mermaid
flowchart LR
    subgraph ville[La ville]
        PathNetwork --> Crowd
        Census --> Crowd
        Crowd --> District
        District --> Citizen
        District --> Talks
    end
    subgraph rumeurs[Les rumeurs]
        ShopWatcher --> RumorDesk
        RumorCommand --> RumorDesk
        RumorDialogs --> RumorDesk
        RumorDesk --> RumorBook
        RumorBook --> Gossip
    end
    Gossip --> Talks
    District --> Ghosts
    Ghosts --> Joueurs
```

<details>
<summary><b>Rôle de chaque dossier</b></summary>

| Fichiers | Rôle |
|---|---|
| `CityAlive`, `CityListener` | démarre chaque partie, relit les réglages, reçoit les clics |
| `config/` | `config.yml` et `messages.yml` |
| `city/` | zones et lieux |
| `path/` | réseau des rues : enregistrement, simplification, promenade au hasard, trajet vers un lieu |
| `npc/` | la foule : qui est là, où il entre sans être vu, où il va, à qui il parle |
| `bubble/` | taille et forme des bulles, calculées avec les largeurs de la police du jeu |
| `protocol/` | paquets envoyés aux joueurs. **Seul dossier qui touche au code interne de Minecraft** |
| `rumor/` | vie d'une rumeur : proposition, paiement, validation, tirage au sort |
| `shop/` | lecture des boutiques, et ce qui y change |
| `outfit/`, `skin/` | tenues Armor+, skins SkinsRestorer |
| `dialog/`, `command/` | fenêtres et commandes |
| `storage/` | lecture et écriture des fichiers |

</details>

### Ce qui le garde léger

- `Crowd.look` cherche les joueurs une fois par seconde. Sans personne près des rues, rien d'autre ne tourne.
- `Crowd.step` avance les passants tous les deux ticks, la durée sur laquelle le jeu du joueur étale chaque déplacement (`Puppet.GLIDE`). Avec un pas plus long, le passant se figerait entre deux envois.
- `Sidestep` écarte un passant de sa route pour ne toucher personne, et `Gaze` le fait tourner peu à peu. Le joueur, lui, est repoussé par son propre jeu : le serveur ne corrige jamais sa position.
- Chaque joueur reçoit un seul paquet groupé par étape (`Outbox`), écrit hors du thread principal.
- Aucun chunk n'est chargé. La vue est calculée sur les chunks déjà présents, seulement quand un passant entre ou sort.

Avant d'accepter un changement dans `npc/` ou `protocol/`, compare `/city stats` avant et après. [La méthode](performances.md#la-méthode)

### Les textes des joueurs

Une rumeur ou un nom de boutique vient d'un joueur. Insère-le toujours avec `Placeholder.unparsed`, jamais dans la chaîne MiniMessage : ses balises doivent rester du texte.

## Compiler

Il faut Java 25.

```bash
./gradlew build
```

### Passer à une autre version de Minecraft

Change la version du `paperDevBundle` dans `build.gradle.kts` et `api-version` dans `plugin.yml`, puis recompile. Tout ce qui peut casser est dans `protocol/`. Reteste en jeu : apparition, marche, bulles et clic.

### Intégration continue et versions

Le workflow [`build.yml`](../.github/workflows/build.yml) tourne sur les machines de GitHub. Pour chaque PR et chaque push sur `main`, il compile, lance les tests et vérifie la documentation. Un push sur `main` remplace aussi la pré-version `dev`.

Ne rattache pas de machine personnelle au dépôt : comme il est public, une PR externe pourrait y exécuter son code.

Pour publier une version stable :

1. Change `version` dans `build.gradle.kts`, puis relance `python3 docs/tools/build.py` pour les badges.
2. Mets à jour la version dans les `alt` des deux README.
3. Dans [`CHANGELOG.md`](../CHANGELOG.md), écris la section `## X.Y.Z (date)`. Elle devient les notes de la version.
4. Pousse sur `main`, puis pousse le tag `vX.Y.Z`. Le workflow refuse un tag qui ne correspond pas à la version du projet ou qui n'a pas de notes.

## Documentation

Le README existe en [anglais](../README.md) et en [français](../README.fr.md) : modifie toujours les deux. Les autres pages sont en français.

```bash
python3 docs/tools/build.py    # redessine les images de docs/assets/
python3 docs/tools/check.py    # compare la documentation au code, vérifie les liens et les images
```

| Fichier | Rôle |
|---|---|
| `theme.py` | couleurs et dimensions ; les versions sont lues dans le projet |
| `svg.py`, `icons.py` | texte converti en tracés, formes, icônes en pixels |
| `components.py`, `scene.py` | bannière, badges, boutons, cartes, agora et pied de page |
| `language.py` | textes anglais des images, enregistrées dans `assets/en/` |
| `skins.py` | dessine les skins de `examples/skins/` |

Pour changer un texte d'image, modifie `components.py` et sa traduction dans `language.py`, puis relance `build.py`. La génération s'arrête s'il manque une traduction.

Les captures et la vidéo ont été prises en jeu. Les lettres des images viennent de polices sous [licence OFL](tools/licences).

[Retour au README](../README.fr.md)
