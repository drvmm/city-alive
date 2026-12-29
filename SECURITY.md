# Security policy

## Supported versions

Only the [latest stable release](https://github.com/drvmm/city-alive/releases/latest) gets security fixes.

## Report a vulnerability

Please do not open a public issue. Use [**Report a vulnerability**](https://github.com/drvmm/city-alive/security/advisories/new) instead: only the maintainer can read it. You can write in English or French.

Include the City Alive and Paper versions, the steps to reproduce the problem, and what an attacker could do with it.

## Where to look first

- **Who started a rumor**: the author and the source are shown only with `cityalive.rumor.see-author`. No bubble, delay, message or command should let anyone else find out.
- **Player texts**: rumors and shop names are written by players. They must stay plain text in bubbles, in menus and in the console, whatever tags they contain.
- **Payments**: a rumor is paid for exactly once, and refunded exactly once when it is refused or expires.
- **Approval**: with approval turned on, nothing written by a player should be heard before someone else accepts it. Only `cityalive.rumor.bypass` skips that.
- **Clicks on citizens**: they exist only on the players' screens, so the server receives clicks on entities it does not know. A modified client must not gain anything by sending such clicks from far away or in a loop.
