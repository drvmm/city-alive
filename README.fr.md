<p align="center">
  <img src="docs/assets/banner.svg" width="100%" alt="City Alive. Des passants qui se promènent dans ta cité et colportent ses rumeurs.">
</p>

<p align="center">
  <img src="docs/assets/badges/version.svg" height="30" alt="Version 1.1.0">
  <img src="docs/assets/badges/minecraft.svg" height="30" alt="Minecraft 26.3">
  <img src="docs/assets/badges/paper.svg" height="30" alt="Serveur Paper">
  <img src="docs/assets/badges/java.svg" height="30" alt="Java 25 ou plus">
  <img src="docs/assets/badges/dependances.svg" height="30" alt="Aucune dépendance">
  <a href="LICENSE"><img src="docs/assets/badges/license.svg" height="30" alt="Licence GPL-3.0"></a>
</p>

<p align="center"><a href="README.md">English</a> · <b>Français</b></p>

<p align="center">
  <a href="docs/installation.md"><img src="docs/assets/navigation/installation.svg" width="132" alt="Installation"></a>
  <a href="docs/passants.md"><img src="docs/assets/navigation/passants.svg" width="132" alt="Passants"></a>
  <a href="docs/rumeurs.md"><img src="docs/assets/navigation/rumeurs.svg" width="132" alt="Rumeurs"></a>
  <a href="docs/commandes.md"><img src="docs/assets/navigation/commandes.svg" width="132" alt="Commandes"></a>
  <a href="docs/options.md"><img src="docs/assets/navigation/options.svg" width="132" alt="Options"></a>
  <a href="docs/questions.md"><img src="docs/assets/navigation/questions.svg" width="132" alt="Questions"></a>
</p>

**Ta cité a des murs, des étals et des statues. Il lui manque des gens.**

Des passants suivent tes rues, s'arrêtent, se croisent. L'un d'eux t'interpelle : « Psst… tu connais la nouvelle ? » Un clic droit, et il te parle du navire aux voiles noires, ou du forgeron qui vient de baisser ses prix.

<p align="center">
  <a href="docs/assets/video/city-alive.mp4"><img src="docs/assets/video/city-alive.webp" width="100%" alt="Vidéo en jeu : des passants se promènent sur une agora grecque, et l'un d'eux raconte une rumeur dans une bulle"></a>
  <br><a href="docs/assets/video/city-alive.mp4">Voir la vidéo en entier</a>
</p>

## Ce que tu peux faire

<p align="center">
  <a href="docs/passants.md#tracer-les-rues"><img src="docs/assets/features/passants.svg" width="405" alt="Des passants : ils suivent les rues que tu as tracées, s'arrêtent, se croisent et bavardent"></a>
  <a href="docs/rumeurs.md"><img src="docs/assets/features/rumeurs.svg" width="405" alt="Des rumeurs : une bulle intrigue le joueur, un clic droit donne la suite"></a>
  <a href="docs/passants.md#personne-ne-les-voit-apparaître"><img src="docs/assets/features/apparition.svg" width="405" alt="Jamais sous tes yeux : ils arrivent par une ruelle, hors de vue de tous les joueurs"></a>
  <a href="docs/rumeurs.md#doù-elles-viennent"><img src="docs/assets/features/boutiques.svg" width="405" alt="Tes boutiques : nouvel étal, rupture, prix en baisse, la ville en parle toute seule"></a>
  <a href="docs/rumeurs.md#valider-avant-de-publier"><img src="docs/assets/features/validation.svg" width="405" alt="Ton accord : accepte, corrige ou refuse chaque rumeur"></a>
  <a href="docs/performances.md"><img src="docs/assets/features/legerete.svg" width="405" alt="Presque gratuit : aucune entité sur le serveur"></a>
</p>

<p align="center"><img src="docs/assets/divider.svg" width="100%" alt=""></p>

## En jeu

<table>
  <tr>
    <td width="50%"><img src="docs/assets/screenshots/bulle.jpg" alt="Un passant interpelle un joueur dans une bulle"><br><b>Il t'interpelle.</b> Une bulle s'ouvre à côté de lui quand tu passes.</td>
    <td width="50%"><img src="docs/assets/screenshots/rumeur.jpg" alt="Le même passant raconte la rumeur en entier"><br><b>Clic droit.</b> Il raconte tout, sans jamais dire d'où il le tient.</td>
  </tr>
  <tr>
    <td><img src="docs/assets/screenshots/discussion.jpg" alt="Deux passants arrêtés face à face discutent d'une rumeur"><br><b>Entre eux.</b> Deux passants se croisent et bavardent. Tends l'oreille.</td>
    <td><img src="docs/assets/screenshots/armor-plus.jpg" alt="Un passant commente la tenue Armor+ d'un joueur"><br><b>Avec <a href="https://github.com/drvmm/armor-plus">Armor+</a>.</b> Ils remarquent ta tenue.</td>
  </tr>
  <tr>
    <td><img src="docs/assets/screenshots/chemins.jpg" alt="Le réseau des rues affiché au sol avec des particules"><br><b>Les rues.</b> Marche, et le chemin s'enregistre. Les carrefours se font tout seuls.</td>
    <td><img src="docs/assets/screenshots/validation.jpg" alt="Fenêtre de validation d'une rumeur proposée par un joueur"><br><b>La validation.</b> Accepte, corrige, ou refuse avec une raison.</td>
  </tr>
</table>

<p align="center"><img src="docs/assets/divider.svg" width="100%" alt=""></p>

## Les performances

<a href="docs/performances.md"><img src="docs/assets/cost.svg" width="100%" alt="Avec 20 joueurs et 20 passants : 20 TPS, 0,08 ms par tick pour les passants, aucune entité sur le serveur"></a>

| Joueurs | Passants | Temps des passants par tick | Tick du serveur sans le plugin | Avec le plugin | TPS avec le plugin |
|:---:|:---:|:---:|:---:|:---:|:---:|
| 0 | 0 | **0,005 ms** | 0,9 ms | 1,1 ms | 20,0 |
| 1 | 20 | **0,090 ms** | 2,3 ms | 2,4 ms | 20,0 |
| 5 | 20 | **0,056 ms** | 3,7 ms | 4,2 ms | 20,0 |
| 20 | 20 | **0,081 ms** | 8,2 ms | 8,3 ms | 20,0 |

Le serveur a 50 ms pour chaque tick, et 20 TPS est le maximum. Mesuré sur un petit VPS partagé, avec des joueurs factices qui marchent en ville : [la méthode et tous les relevés](docs/performances.md).

Chez toi, `/city stats` affiche le temps que prennent les passants à chaque tick.

<p align="center"><img src="docs/assets/divider.svg" width="100%" alt=""></p>

## Installer sur ton serveur

1. Prends un serveur **Paper 26.3** avec **Java 25**.
2. Télécharge [`CityAlive.jar`](https://github.com/drvmm/city-alive/releases/latest/download/CityAlive.jar) (version stable) ou [la dernière version de `main`](https://github.com/drvmm/city-alive/releases/download/dev/CityAlive.jar), dépose-le dans `plugins/`, puis redémarre.
3. Tape `/city path record`, fais le tour de tes rues à pied, puis `/city path stop`. Ajoute des habitants avec `/city npc populate 20`.

C'est tout : éloigne-toi un peu, ils arrivent. [Guide complet](docs/installation.md)

Tous les textes, phrases des passants comprises, se changent ou se traduisent dans `messages.yml`. [Changer les textes](docs/options.md#changer-les-textes)

## Chaque fonction a son interrupteur

| Fonction | Option | Au départ |
|---|---|:---:|
| Arrivée hors de vue des joueurs | `npcs.discreet` | oui |
| Visibles de tous au départ, et `/rp` pour changer | `npcs.shown-by-default` | oui |
| On les bouscule au lieu de les traverser | `npcs.collision` | oui |
| Promenade au hasard, ou passants immobiles | `movement.mode` | `random` |
| Rentrer à la maison la nuit | `movement.night` | non |
| Rumeurs des boutiques Shopkeepers | `rumors.sources.shops.enabled` | oui |
| Rumeurs de l'équipe | `rumors.sources.staff.enabled` | oui |
| Rumeurs des joueurs, contre des émeraudes | `rumors.sources.players.enabled` | non |
| Valider les rumeurs des joueurs | `approval.players` | oui |
| Remarques sur les tenues Armor+ | `integrations.armor-plus` | oui |
| Catalogue de Shopkeeper Unifier | `integrations.shopkeeper-unifier` | oui |

Après une modification : `/city reload`.

> [!NOTE]
> **Aucun autre plugin n'est obligatoire.** Shopkeepers, [Shopkeeper Unifier](https://github.com/drvmm/shopkeeper-unifier), Armor+ et SkinsRestorer sont reconnus s'ils sont là, et ignorés sinon. `/city stats` montre ce qui est relié.

## Commandes principales

| Besoin | Commande |
|---|---|
| Tracer une rue | `/city path record` |
| Ajouter des habitants | `/city npc populate 20` |
| Donner un skin | `/city npc skin <id> <skin>` |
| Lancer une rumeur | `/rumor add <texte>` |
| Valider les rumeurs | `/rumor review` |
| Voir le temps pris | `/city stats` |
| Afficher ou masquer les passants pour soi | `/rp` |

`/city` s'écrit aussi `/cityalive` et est réservée aux opérateurs. [Toutes les commandes](docs/commandes.md)

## Aide et contribution

- Un bug ou une idée : [ouvre une issue](https://github.com/drvmm/city-alive/issues/new/choose).
- Une faille de sécurité : suis [SECURITY.md](SECURITY.md) (en anglais), sans ouvrir d'issue publique.
- Les nouveautés de chaque version : [CHANGELOG.md](CHANGELOG.md) (en anglais).
- La compilation et l'architecture : [guide de développement](docs/development.md).

## Licence

Copyright 2026 drvm. City Alive est distribué sous [licence GNU GPL v3.0](LICENSE). Les polices des images sont sous [licence OFL](docs/tools/licences). Les captures montrent des textures de Minecraft, qui appartiennent à Mojang. City Alive n'est ni un produit officiel Minecraft, ni approuvé par Mojang ou Microsoft, ni associé à eux. C'est un projet indépendant de Shopkeepers et de SkinsRestorer.

<p align="center">
  <a href="#ce-que-tu-peux-faire"><img src="docs/assets/footer.svg" width="100%" alt="City Alive. Revenir aux fonctionnalités."></a>
</p>
