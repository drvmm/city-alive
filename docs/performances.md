# Les performances

City Alive est fait pour se faire oublier : animer 20 passants prend moins de **0,1 ms par tick**, sur les 50 ms dont dispose le serveur.

<img src="assets/cost.svg" width="100%" alt="Avec 20 joueurs et 20 passants : 20 TPS, 0,08 ms par tick pour les passants, aucune entité sur le serveur">

## Les mesures

| Joueurs | Passants | Temps des passants par tick | Au plus haut | Tick du serveur sans le plugin | Avec le plugin | TPS sans | TPS avec |
|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|
| 0 | 0 | **0,005 ms** | 0,006 ms | 0,9 ms | 1,1 ms | 20,0 | 20,0 |
| 1 | 20 | **0,090 ms** | 0,172 ms | 2,3 ms | 2,4 ms | 20,0 | 20,0 |
| 5 | 20 | **0,056 ms** | 0,066 ms | 3,7 ms | 4,2 ms | 20,0 | 20,0 |
| 20 | 20 | **0,081 ms** | 0,101 ms | 8,2 ms | 8,3 ms | 20,0 | 20,0 |

*Temps des passants* est la moyenne sur une minute. *Au plus haut* est la pire moyenne sur 10 secondes de cette même minute.

D'un relevé à l'autre, le tick du serveur seul varie de quelques dixièmes de milliseconde. Les écarts sans et avec le plugin (de −0,4 à +0,3 ms) sont du même ordre et vont dans les deux sens : cette mesure est trop grossière pour isoler le plugin. Le temps des passants, lui, est chronométré directement.

<details>
<summary>Processeur et réseau</summary>

| Joueurs | Processeur par tick, sans | Avec | Débit reçu par joueur, sans | Avec |
|:---:|:---:|:---:|:---:|:---:|
| 0 | 3,7 ms | 3,6 ms | – | – |
| 1 | 6,3 ms | 6,7 ms | 0,9 Kio/s | 2,0 Kio/s |
| 5 | 8,7 ms | 10,4 ms | 3,8 Kio/s | 5,8 Kio/s |
| 20 | 20,2 ms | 19,6 ms | 15,0 Kio/s | 16,1 Kio/s |

Le processeur compte tous les cœurs et tout le serveur, réseau compris. Le débit est tout ce que reçoit un joueur, déplacements des autres joueurs compris : les passants y ajoutent 1 à 2 Kio par seconde.

</details>

## Pourquoi c'est si léger

- **Aucune entité sur le serveur.** Les passants n'existent que sur l'écran des joueurs. Pas d'intelligence artificielle, rien à sauvegarder, rien à nettoyer après un plantage.
- **Rien à faire, rien de fait.** Une fois par seconde, le plugin regarde qui est près des rues. Personne ? Il s'arrête là.
- **Aucun chunk chargé.** Il ne lit que ce qui est déjà en mémoire.
- **Des chemins déjà tracés.** Un passant suit tes rues, il ne calcule jamais d'itinéraire à travers les blocs.
- **Un seul envoi groupé** par joueur tous les deux ticks. Le jeu lisse le mouvement entre les deux : plus souvent ne se verrait pas, moins souvent donnerait une marche saccadée.
- **Des collisions sans moteur physique.** Un passant ne regarde que ceux qui sont à moins de 3 blocs de lui, et ne lit le sol que lorsqu'il s'écarte de sa route.
- **Un frein automatique.** Sous 18 TPS, les passants se figent jusqu'à ce que le serveur respire. [`npcs.min-tps`](options.md#npcs--combien-et-où)

## Mesurer sur ton serveur

`/city stats` affiche les passants actifs et le temps qu'ils prennent par tick, en moyenne sur les 10 dernières secondes. Juste après un démarrage, ce temps est plus élevé pendant quelques minutes : c'est normal pour tout plugin Java.

Pour alléger encore :

| Besoin | Option |
|---|---|
| Moins de passants en tout | `npcs.max-active` |
| Moins de passants par joueur | `npcs.max-per-player` |
| Seulement dans la ville | [une zone](passants.md#limiter-la-ville-à-une-zone) |
| Seulement pour ceux qui le veulent | [`npcs.shown-by-default: false`](passants.md#qui-les-voit) |

Un passant quitté par un joueur reste jusqu'à `despawn-distance`. Un seul joueur qui traverse la ville peut donc en voir plus que `max-per-player`, mais jamais plus de `max-active` en tout.

## La méthode

Relevés du 29 décembre 2026, version 1.1.0, Paper 26.3 et Java 25.

- **La machine** : un VPS partagé avec d'autres services. Le serveur de test y a une priorité basse, 2 processeurs et 1,1 Go de mémoire. Un serveur dédié fera sans doute mieux.
- **Les joueurs** : des joueurs factices, connectés depuis la même machine, qui marchent dans la ville sans s'arrêter. Vue à 6 chunks, simulation à 4.
- **Les passants** : `max-per-player: 20`, au lieu de 8, pour toujours atteindre les 20.
- **Le déroulé** : un serveur fraîchement démarré, 2 minutes d'échauffement avec 20 joueurs, puis 45 secondes de mise en place et 1 minute de mesure par ligne. Une première série sans le plugin, une seconde avec, dans les mêmes conditions.
- **Les outils** : `/city stats` pour les passants, `/mspt` et `/tps` de Paper pour le serveur.
- **Ce que compte `/city stats`** : tout ce qui anime les passants, c'est-à-dire leur choix, leurs pas, leurs discussions et les envois aux joueurs. Il ne compte pas la lecture des boutiques, faite au plus toutes les 5 secondes et seulement si l'une d'elles a changé, ni le rangement des rumeurs, une fois par minute.

D'une série à l'autre, le résultat bouge un peu. La version 1.0.0 demandait 0,03 ms par tick avec 20 passants : la marche fluide et les collisions de la 1.1.0 ont ce prix.

Ces chiffres viennent d'une seule machine et de joueurs factices. Ils donnent un ordre de grandeur, pas une promesse : le chiffre qui compte est celui de `/city stats` chez toi.

[Retour au README](../README.fr.md) · [Les passants](passants.md) · [Options](options.md) · [Guide de développement](development.md)
