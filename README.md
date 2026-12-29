<p align="center">
  <img src="docs/assets/en/banner.svg" width="100%" alt="City Alive. Townsfolk who stroll through your city and spread its rumors.">
</p>

<p align="center">
  <img src="docs/assets/en/badges/version.svg" height="30" alt="Version 1.1.0">
  <img src="docs/assets/en/badges/minecraft.svg" height="30" alt="Minecraft 26.3">
  <img src="docs/assets/en/badges/paper.svg" height="30" alt="Paper server">
  <img src="docs/assets/en/badges/java.svg" height="30" alt="Java 25 or later">
  <img src="docs/assets/en/badges/dependances.svg" height="30" alt="No dependencies">
  <a href="LICENSE"><img src="docs/assets/en/badges/license.svg" height="30" alt="GPL-3.0 license"></a>
</p>

<p align="center"><b>English</b> · <a href="README.fr.md">Français</a></p>

<p align="center">
  <a href="docs/installation.md"><img src="docs/assets/en/navigation/installation.svg" width="132" alt="Installation"></a>
  <a href="docs/passants.md"><img src="docs/assets/en/navigation/passants.svg" width="132" alt="Townsfolk"></a>
  <a href="docs/rumeurs.md"><img src="docs/assets/en/navigation/rumeurs.svg" width="132" alt="Rumors"></a>
  <a href="docs/commandes.md"><img src="docs/assets/en/navigation/commandes.svg" width="132" alt="Commands"></a>
  <a href="docs/options.md"><img src="docs/assets/en/navigation/options.svg" width="132" alt="Options"></a>
  <a href="docs/questions.md"><img src="docs/assets/en/navigation/questions.svg" width="132" alt="Questions"></a>
</p>

**Your city has walls, stalls and statues. What it lacks is people.**

Townsfolk follow your streets, stop, and cross paths. One of them calls out: "Psst… have you heard the news?" Right-click, and you hear about the ship with black sails, or the blacksmith who just lowered the prices.

> [!NOTE]
> This page is in English, but the detailed guides in `docs/` are in French for now. The texts in game are French by default, as in the video and the screenshots: set `language: en` for the English ones, or write your own.

<p align="center">
  <a href="docs/assets/en/video/city-alive.mp4"><img src="docs/assets/en/video/city-alive.webp" width="100%" alt="In-game video: townsfolk stroll across a Greek agora, and one of them tells a rumor in a speech bubble"></a>
  <br><a href="docs/assets/en/video/city-alive.mp4">Watch the full video</a>
</p>

## What you can do

<p align="center">
  <a href="docs/passants.md#tracer-les-rues"><img src="docs/assets/en/features/passants.svg" width="405" alt="Townsfolk: they follow the streets you draw, stop, meet and have a chat"></a>
  <a href="docs/rumeurs.md"><img src="docs/assets/en/features/rumeurs.svg" width="405" alt="Rumors: a bubble catches the player's eye, a right-click gives the rest"></a>
  <a href="docs/passants.md#personne-ne-les-voit-apparaître"><img src="docs/assets/en/features/apparition.svg" width="405" alt="Never before your eyes: they walk in from an alley, out of sight of every player"></a>
  <a href="docs/rumeurs.md#doù-elles-viennent"><img src="docs/assets/en/features/boutiques.svg" width="405" alt="Your shops: new stall, sold out, price drop, the city talks about it by itself"></a>
  <a href="docs/rumeurs.md#valider-avant-de-publier"><img src="docs/assets/en/features/validation.svg" width="405" alt="Your approval: accept, edit or reject each rumor"></a>
  <a href="docs/performances.md"><img src="docs/assets/en/features/legerete.svg" width="405" alt="Almost free: no entity on the server"></a>
</p>

<p align="center"><img src="docs/assets/divider.svg" width="100%" alt=""></p>

## In game

<table>
  <tr>
    <td width="50%"><img src="docs/assets/screenshots/bulle.jpg" alt="A townsperson calls out to a player in a speech bubble"><br><b>They call out to you.</b> A bubble opens beside them as you walk by.</td>
    <td width="50%"><img src="docs/assets/screenshots/rumeur.jpg" alt="The same townsperson tells the whole rumor"><br><b>Right-click.</b> You hear all of it, but never where it comes from.</td>
  </tr>
  <tr>
    <td><img src="docs/assets/screenshots/discussion.jpg" alt="Two townsfolk stand face to face and discuss a rumor"><br><b>Among themselves.</b> Two of them meet and gossip. Listen in.</td>
    <td><img src="docs/assets/screenshots/armor-plus.jpg" alt="A townsperson comments on a player's Armor+ outfit"><br><b>With <a href="https://github.com/drvmm/armor-plus">Armor+</a>.</b> They notice what you wear.</td>
  </tr>
  <tr>
    <td><img src="docs/assets/screenshots/chemins.jpg" alt="The street network shown on the ground with particles"><br><b>The streets.</b> Walk, and the path is recorded. Crossroads join by themselves.</td>
    <td><img src="docs/assets/screenshots/validation.jpg" alt="Approval window for a rumor suggested by a player"><br><b>Approval.</b> Accept, edit, or reject with a reason.</td>
  </tr>
</table>

<p align="center"><img src="docs/assets/divider.svg" width="100%" alt=""></p>

## Performance

<a href="docs/performances.md"><img src="docs/assets/en/cost.svg" width="100%" alt="With 20 players and 20 townsfolk: 20 TPS, 0.08 ms per tick for the townsfolk, no entity on the server"></a>

| Players | Townsfolk | Townsfolk time per tick | Server tick without the plugin | With the plugin | TPS with the plugin |
|:---:|:---:|:---:|:---:|:---:|:---:|
| 0 | 0 | **0.005 ms** | 0.9 ms | 1.1 ms | 20.0 |
| 1 | 20 | **0.090 ms** | 2.3 ms | 2.4 ms | 20.0 |
| 5 | 20 | **0.056 ms** | 3.7 ms | 4.2 ms | 20.0 |
| 20 | 20 | **0.081 ms** | 8.2 ms | 8.3 ms | 20.0 |

The server has 50 ms for each tick, and 20 TPS is the maximum. Measured on a small shared VPS, with fake players walking around the city: [method and full results](docs/performances.md).

On your server, `/city stats` shows the time the townsfolk take per tick.

<p align="center"><img src="docs/assets/divider.svg" width="100%" alt=""></p>

## Install it on your server

1. Get a **Paper 26.3** server with **Java 25**.
2. Download [`CityAlive.jar`](https://github.com/drvmm/city-alive/releases/latest/download/CityAlive.jar) (stable version) or [the latest build of `main`](https://github.com/drvmm/city-alive/releases/download/dev/CityAlive.jar), drop it in `plugins/`, then restart.
3. Type `/city path record`, walk around your streets, then `/city path stop`. Add residents with `/city npc populate 20`.

That is all: walk away a little, and they come. [Full guide](docs/installation.md)

Every text, including what the townsfolk say, can be changed or translated in `messages.yml`. [Change the texts](docs/options.md#changer-les-textes)

## Every feature has its switch

| Feature | Option | Default |
|---|---|:---:|
| Arriving out of the players' sight | `npcs.discreet` | on |
| Shown to everyone at first, and `/rp` to change it | `npcs.shown-by-default` | on |
| Bumping into them instead of walking through | `npcs.collision` | on |
| Strolling at random, or standing still | `movement.mode` | `random` |
| Going home at night | `movement.night` | off |
| Rumors from Shopkeepers shops | `rumors.sources.shops.enabled` | on |
| Rumors from the staff | `rumors.sources.staff.enabled` | on |
| Rumors from players, for a few emeralds | `rumors.sources.players.enabled` | off |
| Approving the players' rumors | `approval.players` | on |
| Remarks on Armor+ outfits | `integrations.armor-plus` | on |
| Shopkeeper Unifier catalog | `integrations.shopkeeper-unifier` | on |

After a change: `/city reload`.

> [!NOTE]
> **No other plugin is required.** Shopkeepers, [Shopkeeper Unifier](https://github.com/drvmm/shopkeeper-unifier), Armor+ and SkinsRestorer are used when they are there, and ignored otherwise. `/city stats` shows what is connected.

## Main commands

| Goal | Command |
|---|---|
| Draw a street | `/city path record` |
| Add residents | `/city npc populate 20` |
| Give a skin | `/city npc skin <id> <skin>` |
| Start a rumor | `/rumor add <text>` |
| Approve rumors | `/rumor review` |
| See the time spent | `/city stats` |
| Show or hide the townsfolk for yourself | `/rp` |

`/city` can also be typed `/cityalive`, and is for operators only. [All commands](docs/commandes.md)

## Help and contributing

- A bug or an idea: [open an issue](https://github.com/drvmm/city-alive/issues/new/choose), in English or French.
- A security flaw: follow [SECURITY.md](SECURITY.md), without opening a public issue.
- What changed in each version: [CHANGELOG.md](CHANGELOG.md).
- Build and architecture: [development guide](docs/development.md) (in French).

## License

Copyright 2026 drvm. City Alive is released under the [GNU GPL v3.0](LICENSE). The fonts used in the images are under the [OFL](docs/tools/licences). The screenshots show Minecraft textures, which belong to Mojang. City Alive is not an official Minecraft product, and is not approved by or associated with Mojang or Microsoft. It is a separate project from Shopkeepers and SkinsRestorer.

<p align="center">
  <a href="#what-you-can-do"><img src="docs/assets/en/footer.svg" width="100%" alt="City Alive. Back to the features."></a>
</p>
