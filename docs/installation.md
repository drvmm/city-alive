# Installation

## Il te faut

- **Paper 26.3** (ou un serveur compatible) et **Java 25**.
- C'est tout. Quatre plugins sont reconnus s'ils sont là, et aucun n'est obligatoire :

| Plugin | Ce qu'il apporte |
|---|---|
| [SkinsRestorer](https://modrinth.com/plugin/skinsrestorer) | Les passants portent les skins que tu y as enregistrés |
| [Shopkeepers](https://www.spigotmc.org/resources/shopkeepers.80756/) | La ville parle des nouvelles boutiques, des ruptures et des baisses de prix |
| [Shopkeeper Unifier](https://github.com/drvmm/shopkeeper-unifier) | Les rumeurs suivent son catalogue : une boutique masquée n'est jamais citée |
| [Armor+](https://github.com/drvmm/armor-plus) | Les passants commentent la tenue que porte un joueur |

Au démarrage, la console dit lesquels sont reliés. En jeu, `/city stats` l'affiche aussi.

## Étapes

1. Arrête le serveur.
2. Télécharge [`CityAlive.jar`](https://github.com/drvmm/city-alive/releases/latest/download/CityAlive.jar) et dépose-le dans `plugins/`.
3. Démarre. Le plugin crée `plugins/CityAlive/` avec `config.yml` (les options) et `messages.yml` (tous les textes).
4. En jeu, tape `/city path record`, marche dans les rues de ta ville, puis `/city path stop`.
5. Tape `/city npc populate 20`. Vingt passants habitent la ville.

Éloigne-toi un peu : ils arrivent au coin des rues, jamais devant toi. La suite est dans [Les passants](passants.md).

## Les fichiers du plugin

| Fichier | Contenu | À modifier à la main ? |
|---|---|---|
| `config.yml` | Les [options](options.md) | Oui, puis `/city reload` |
| `messages.yml` | Tous les textes, dont les phrases des passants | Oui, puis `/city reload` |
| `npcs.yml` | Les habitants : nom, skin, comportement | Oui, puis `/city reload` |
| `zones.yml` | Les zones et les lieux | Oui, puis `/city reload` |
| `data/paths.json` | Les chemins | Seulement serveur arrêté |
| `rumors.json`, `shops.json` | Les rumeurs, et les prix déjà vus | Non |

## Ce que le plugin télécharge

Une seule chose, une seule fois : les noms d'objets en français, depuis les serveurs officiels de Mojang (`lang/`). Avec `language: en`, rien n'est téléchargé.

## Mettre à jour

Les nouveautés sont dans [CHANGELOG.md](../CHANGELOG.md) (en anglais). Deux téléchargements existent :

- version stable : [`CityAlive.jar`](https://github.com/drvmm/city-alive/releases/latest/download/CityAlive.jar) ;
- dernière version de `main`, recompilée à chaque changement et moins éprouvée : [`CityAlive.jar`](https://github.com/drvmm/city-alive/releases/download/dev/CityAlive.jar).

Remplace le fichier `.jar` et redémarre. Tes réglages restent en place, et une option absente de ton `config.yml` prend sa valeur d'origine.

Pour construire le plugin toi-même, suis le [guide de développement](development.md).

[Retour au README](../README.fr.md) · [Les passants](passants.md) · [Options](options.md)
