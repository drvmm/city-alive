# Changelog

The release workflow publishes the section of a version as its release notes.

## 1.0.0 (2026-12-29)

First release, for Paper 26.3 and Java 25.

- **Townsfolk who walk the city.** Record your streets by walking them; crossroads join by themselves. They stroll at random, pause, look around, stop for each other, and can have a post, a home or a schedule.
- **Nobody sees them appear.** They enter out of sight of every player, third-person cameras included, then walk out of a side street.
- **Everyone chooses.** `/rp` shows or hides them for yourself, and the `cityalive.npcs` permission can keep them for a roleplay group.
- **Rumors in speech bubbles.** One of them calls out to a player; a right-click gives the rest. Sometimes two of them gossip with each other.
- **Three sources.** Shopkeepers shops (opening, out of stock, price drop), the staff, and, if you turn it on, players for a few emeralds. Nothing in game tells where a rumor comes from.
- **Optional approval** per source, with its own permissions: accept, edit, or refuse with a reason. Refused players get their emeralds back.
- **Works with** SkinsRestorer skins, [Armor+](https://github.com/drvmm/armor-plus) outfits and the [Shopkeeper Unifier](https://github.com/drvmm/shopkeeper-unifier) catalog. None of them is required.
- **Light.** No server entities, no loaded chunks, nothing to clean up after a crash. `/city stats` shows the time spent per tick.
- French and English texts, all editable in `messages.yml`.
