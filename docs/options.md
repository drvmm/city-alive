# Options

Tout se règle dans `plugins/CityAlive/config.yml`. Ensuite, `/city reload` applique les changements. Si le fichier contient une erreur, le plugin la signale et garde les réglages d'avant.

`language` choisit la langue de `messages.yml` à sa création et des noms d'objets : `fr` ou `en`.

## `npcs` : combien, et où

| Option | Au départ | Rôle |
|---|---|---|
| `discreet` | `true` | Les passants entrent et sortent hors de vue de tous. `false` : n'importe où à plus de 16 blocs des joueurs. |
| `spawn-distance` | `64` | Distance maximale d'arrivée, en blocs. |
| `despawn-distance` | `80` | Au-delà, le passant s'en va. |
| `walk-distance` | `48` | Au-delà, il reste immobile. |
| `max-active` | `20` | Passants visibles en même temps, en tout. |
| `max-per-player` | `8` | Passants visibles autour d'un même joueur. |
| `collision` | `true` | On ne passe pas au travers des passants. `false` : on les traverse. [En détail](passants.md#leur-passer-devant) |
| `check-interval` | `20` | Ticks entre deux recherches de joueurs proches. |
| `min-tps` | `18` | Sous ce nombre de TPS, les passants se figent. `0` : jamais. |
| `show-names` | `true` | Leur nom au-dessus de la tête. |
| `shown-by-default` | `true` | Affichés tant que le joueur n'a rien choisi avec [`/rp`](passants.md#qui-les-voit). |

## `movement` : leur démarche

| Option | Au départ | Rôle |
|---|---|---|
| `mode` | `random` | `random` : ils se promènent. `static` : ils restent sur place. |
| `speed` | `2.2` | Blocs par seconde. Un joueur marche à 4,3. |
| `speed-variation` | `0.2` | Écart de vitesse d'un passant à l'autre. |
| `lateral-offset` | `0.8` | Écart maximal avec le milieu du chemin, en blocs. |
| `pause-chance` | `0.15` | Chance de faire une pause dans les blocs qui suivent chaque point du chemin. |
| `pause-duration` | `5-20` | Durée d'une pause, en secondes. |
| `u-turn-chance` | `0.05` | Chance de faire demi-tour. |
| `night` | `stay` | `home` : la nuit, les rues se vident et chacun rentre chez soi. |

## `skins` : leurs visages

| Option | Au départ | Rôle |
|---|---|---|
| `pool` | `[]` | Noms des skins de SkinsRestorer à tirer au sort. |

## `bubbles` : les bulles

| Option | Au départ | Rôle |
|---|---|---|
| `position` | `side` | Bulle à côté du passant, ou `above` : au-dessus de sa tête. |
| `distance` | `16` | Jusqu'où on voit les bulles, en blocs. |
| `line-width` | `120` | Largeur d'une ligne, en pixels. Une lettre en fait environ 6. |
| `size` | `0.3` | Taille de la bulle et de son texte, de `0.3` à `3`. |
| `background` | `#F6ECD6` | Couleur de la bulle. |
| `text` | `#3A2A1C` | Couleur du texte. |

## `rumors` : les rumeurs

| Option | Au départ | Rôle |
|---|---|---|
| `teaser-distance` | `6` | Distance à laquelle un passant interpelle un joueur. |
| `teaser-seconds` | `5` | Durée de cette première bulle. |
| `cooldown` | `180` | Secondes avant qu'un même joueur soit de nouveau abordé. |
| `delay-minutes` | `5-30` | Attente au hasard avant qu'une rumeur circule. |
| `lifetime-days` | `3` | Durée de vie d'une rumeur. |
| `chat-chance` | `0.3` | Chance que deux passants qui se croisent bavardent. |
| `max-length` | `160` | Longueur maximale, en caractères. |
| `forbidden-words` | `[]` | Mots refusés dans les rumeurs des joueurs. |

### `rumors.sources` : d'où elles viennent

| Option | Au départ | Rôle |
|---|---|---|
| `shops.enabled` | `true` | Les rumeurs tirées des boutiques. |
| `shops.new-shop` | `true` | Une boutique ouvre. |
| `shops.out-of-stock` | `true` | Un objet est en rupture. |
| `shops.price-drop` | `true` | Un prix baisse. |
| `shops.min-price-drop` | `10` | Baisse minimale pour en parler, en pourcentage. |
| `shops.hours-between` | `24` | Heures entre deux rumeurs de même sorte sur une même boutique. |
| `staff.enabled` | `true` | `/rumor add` |
| `players.enabled` | `false` | `/rumor` pour les joueurs. |
| `players.price` | `5` | Prix d'une rumeur. `0` : gratuit. |
| `players.currency` | `EMERALD` | Objet qui sert à payer. |
| `players.max-per-day` | `1` | Rumeurs par joueur et par jour. |

## `integrations` : les autres plugins drvm

| Option | Au départ | Rôle |
|---|---|---|
| `armor-plus` | `true` | Les passants commentent la tenue Armor+ d'un joueur. |
| `shopkeeper-unifier` | `true` | Les rumeurs suivent le catalogue de Shopkeeper Unifier. |

Un plugin absent est simplement ignoré. `/city stats` montre ce qui est relié.

## `approval` : ton accord

| Option | Au départ | Rôle |
|---|---|---|
| `shops` | `false` | Les rumeurs des boutiques attendent un accord. |
| `staff` | `false` | Celles de l'équipe aussi. |
| `players` | `true` | Celles des joueurs aussi. |
| `notify` | `true` | Prévient les personnes concernées. |
| `expire-days` | `3` | Sans réponse après ce délai, la rumeur est refusée et remboursée. |

## Changer les textes

Tous les textes sont dans `messages.yml`, au format [MiniMessage](https://docs.papermc.io/adventure/minimessage/format). Une ligne supprimée reprend son texte d'origine. Pour repartir des textes anglais, mets `language: en`, supprime `messages.yml` et tape `/city reload`.

[Retour au README](../README.fr.md) · [Les passants](passants.md) · [Les rumeurs](rumeurs.md) · [Commandes](commandes.md)
