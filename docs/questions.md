# Questions fréquentes

## Aucun passant n'apparaît

Tape `/city stats` : la commande dit combien sont inscrits et actifs. Il leur faut une rue tracée près de toi ([tracer les rues](passants.md#tracer-les-rues)), dans la zone si tu en as créé une, et un serveur au-dessus de `npcs.min-tps`. Ils arrivent toujours hors de ta vue : sur une grande place vide, laisse-leur le temps de sortir d'une ruelle.

## Je n'entends pas de rumeur

Une rumeur attend entre 5 et 30 minutes avant de circuler, et un passant ne t'aborde qu'une fois toutes les trois minutes. `/rumor list` montre celles qui courent déjà. Pour essayer tout de suite, mets `rumors.delay-minutes` à `0-0` et baisse `rumors.cooldown`.

## Mes boutiques ne font pas de rumeur

Au premier démarrage, le plugin apprend les boutiques sans rien annoncer. Il parle ensuite de ce qui change : une ouverture, une rupture, un prix qui baisse d'au moins 10 %.

## Ils ont tous le même visage

Sans SkinsRestorer, ils portent les skins de base du jeu. Avec, liste des noms dans `skins.pool` ou choisis-les un par un. [Leur donner un skin](passants.md#leur-donner-un-skin)

## Peut-on les pousser, les tuer ou les voler ?

Les bousculer, un peu : ils s'écartent, puis reprennent leur place. [Leur passer devant](passants.md#leur-passer-devant)

Les tuer ou les voler, non. Ce ne sont pas des créatures du serveur : ils n'ont ni vie, ni inventaire, et les monstres les ignorent. Les protections de zone n'ont rien à autoriser.

## On passe au travers des passants

Vérifie `npcs.collision` dans `config.yml`. Si l'option est active, un autre plugin désactive sans doute les collisions des joueurs, comme TAB avec ses équipes : le jeu ne te repousse alors plus d'un passant. Lui s'écarte quand même.

## Peut-on savoir qui a lancé une rumeur ?

En jeu, non : ni la bulle, ni le moment, ni le passant ne le disent. Seules les personnes avec `cityalive.rumor.see-author` le voient, dans `/rumor list` et `/rumor review`.

## Est-ce lourd pour le serveur ?

Non, et c'est mesuré : [les performances](performances.md). Sur ton serveur, `/city stats` donne le temps pris à chaque tick.

## Que reste-t-il si je retire le plugin ?

Rien dans le monde. Supprime le fichier `.jar` et le dossier `plugins/CityAlive`.

[Retour au README](../README.fr.md)
