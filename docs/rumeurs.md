# Les rumeurs

## Ce que voit un joueur

1. Il passe près d'un passant. Une bulle s'ouvre à côté de lui : « Psst… tu connais la nouvelle ? »
2. Il fait un clic droit. Le passant raconte la rumeur en entier.
3. Parfois, deux passants se croisent, s'arrêtent et en discutent. Il suffit d'écouter.

<img src="assets/screenshots/rumeur.jpg" width="100%" alt="Un passant raconte une rumeur dans une bulle">

Un joueur n'est abordé qu'une fois toutes les trois minutes (`rumors.cooldown`), et n'entend jamais deux fois de suite la même histoire. Une seule bulle est ouverte à la fois autour de lui. Quand il n'y a rien à raconter, un clic droit suffit pour parler de la pluie, de ses sandales ou d'une chèvre perdue.

## D'où elles viennent

| Source | Comment | Au départ |
|---|---|---|
| Les boutiques | Toutes seules : nouvelle boutique, rupture, baisse de prix | Active, avec Shopkeepers |
| L'équipe | `/rumor add <texte>` | Active |
| Les joueurs | `/rumor`, ou un clic droit accroupi sur un passant | Désactivée |

**La source n'est jamais dite.** N'importe quel passant raconte n'importe quelle rumeur, avec la même bulle. Chacune attend entre 5 et 30 minutes avant de circuler (`rumors.delay-minutes`), pour que personne ne fasse le lien avec celui ou celle qui l'a lancée. Seule la permission `cityalive.rumor.see-author` montre l'origine.

Une rumeur s'éteint au bout de trois jours (`rumors.lifetime-days`). Pour l'arrêter plus tôt : `/rumor list`, puis `/rumor remove <id>`.

## Les rumeurs des joueurs

Mets `rumors.sources.players.enabled` à `true`. Un joueur tape alors `/rumor` : une fenêtre lui demande son texte et lui rappelle le prix.

<img src="assets/screenshots/proposer.jpg" width="100%" alt="La fenêtre où un joueur écrit sa rumeur">

- Prix de départ : 5 émeraudes, une rumeur par jour.
- `rumors.forbidden-words` refuse des mots, sans tenir compte des majuscules ni des accents.
- Une rumeur refusée, ou restée trois jours sans réponse, est remboursée.

## Valider avant de publier

La section `approval` dit quelles sources attendent un accord. Au départ, seules celles des joueurs.

<img src="assets/screenshots/validation.jpg" width="100%" alt="La fenêtre de validation : accepter, corriger ou refuser une rumeur">

`/rumor review` ouvre les rumeurs en attente, une par une. Tu peux corriger le texte, l'accepter, ou le refuser avec une raison. Depuis la console : `/rumor approve <id>` et `/rumor reject <id> <raison>`.

Chaque source a sa permission : `cityalive.rumor.approve.shops`, `.staff` et `.players`. Personne ne valide sa propre rumeur, sauf avec `cityalive.rumor.bypass`.

## Avec Armor+ et Shopkeeper Unifier

- **[Armor+](https://github.com/drvmm/armor-plus)** : un passant remarque la tenue d'un joueur et la commente. Une armure cachée ne fait rien dire.
- **[Shopkeeper Unifier](https://github.com/drvmm/shopkeeper-unifier)** : les rumeurs suivent son catalogue. Une boutique qu'il masque n'est jamais citée.

<img src="assets/screenshots/armor-plus.jpg" width="100%" alt="Un passant commente la tenue Armor+ d'un joueur">

Les deux se coupent dans la section `integrations`.

## Changer ce qu'ils disent

Toutes les phrases sont dans `messages.yml`, avec plusieurs variantes tirées au sort. Ajoutes-en autant que tu veux : plus il y en a, plus la ville paraît vivante. Une liste vide (`[]`) les fait taire sur ce sujet.

[Retour au README](../README.fr.md) · [Les passants](passants.md) · [Commandes](commandes.md) · [Options](options.md)
