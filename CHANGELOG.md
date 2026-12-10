# Changelog

## [1.1.1] — PrimeAPI AFK integration

### Added
- PrimeX now checks the shared PrimeAPI `AfkService` contract before legacy AFK integrations.
- PrimeAPI remains optional; PrimeX can still run without PrimeAPI.
- Legacy P-AFK service, PrimeChat AFK manager and local PrimeX fallback remain available.
- `/px version` now displays PrimeDev VK, Telegram and Discord contacts.

### Improved
- AFK bridge failures now include the concrete exception in the console.
- Updated README with current commands, integration priority and build artifact name.

### Compatibility
- Java 21, Paper API 1.20.6.
- PrimeAPI is a provided optional dependency resolved through JitPack.

## [1.1.0] — Vanish configuration and tab completion

### Improved
- Added an independent `see-permission` setting for Vanish visibility.
- All additional Vanish features and integrations have independent `config.yml` toggles.
- External statuses are reset correctly when an integration is disabled or a player exits Vanish.

## [1.1.0] — Time, uptime and Vanish

### Added
- `/time` displays the current player session duration.
- `/uptime` displays server JVM uptime; `/uptime more` shows server, Minecraft, online, worlds, Java and memory information.
- Added `/vanish` and alias `/v`, with `primex.vanish.see` visibility permission.
- Added independent Vanish settings for item pickup, mob targeting, chat, join/quit messages and optional integrations.
- Added EssentialsX, DiscordSRV, dynmap and squaremap synchronization toggles.

### Compatibility
- Java 21, Minecraft 1.20.6+, Paper and Folia (Folia compatibility must be verified on a live server).
- EssentialsX, DiscordSRV, dynmap and squaremap remain optional; Vault is not used.

---

All notable PrimeX changes are documented here. Versioning follows Semantic Versioning.

## [1.0.2] — Centralized AFK system

### Changed
- Added integration with the central AFK provider P-AFK.
- When P-AFK is installed, PrimeX disables its own AFK listeners and delegates to the provider.
- When only PrimeChat is installed, PrimeX uses its AFK manager.
- Local PrimeX AFK remains the fallback when no external provider is available.
- Provider loading order is expressed through soft dependencies.

## [1.0.1] — AFK and combat protection

### Added
- Added `/afk`, automatic AFK exit on movement or chat, optional AFK god mode and configurable PvP combat tag.
- Added AFK settings, permissions and messages.

## [1.0.0] — First public release

### Added
- `/px help` and `/px version`.
- Game mode commands `/gm`, `/gms`, `/gmc`, `/gma`, `/gmsp`.
- `/fly`, `/godmode`, `/heal`, `/kill`, `/revive`, `/die`, `/maim`, `/jesus`.
- Permissions, tab completion, configurable messages and settings.
- MiniMessage-based PrimeX visual style.
