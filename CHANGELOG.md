## [1.1.5] — PrimeAPI NavigationService integration

### Changed
- PrimeX now consumes the shared PrimeAPI NavigationService for home and warp operations when a provider is registered.
- Navigation destinations and operations are requested through the shared service contract instead of direct command dispatch.
- PrimeAPI is resolved at runtime through reflection; it is no longer a Maven compile-time dependency or bundled into the PrimeX JAR.
- Legacy P-NAVIGATION command dispatch and PrimeX local navigation managers remain as compatibility fallbacks.
- Added API-backed tab completion for homes and warps.

### Compatibility
- PrimeAPI and P-NAVIGATION remain optional.
- Java 21, Paper API 1.20.6 baseline; Folia behavior requires live testing.

## [1.1.4] — Built-in warps module

### Added
- Added public server warps: `/setwarp`, `/warp`, `/warps`, and `/delwarp`.
- Added collision-safe aliases `/psetwarp`, `/pwarp`, `/pwarps`, and `/pdelwarp`.
- Added persistent global warp storage in `plugins/PrimeX/warps.yml`.
- Added safe-destination validation, warp permissions, and tab completion.
- PrimeX delegates home and warp commands to PNAV (P-NAVIGATION) when that provider is installed; its own implementation remains the standalone fallback.

### Improved
- Added warp commands to the PrimeX help output and documented the new module.

### Compatibility
- PrimeAPI and PNAV remain optional.
- Java 21, Paper API 1.20.6 baseline; Folia behavior requires live testing.

## [1.1.3] — Plugin metadata hotfix

### Fixed
- Fixed invalid YAML indentation in `plugin.yml` that prevented Paper from loading PrimeX.
- Removed an orphaned permission description; home permissions continue to be registered dynamically to avoid conflicts with P-NAVIGATION.
- Synchronized the plugin and Maven artifact versions to 1.1.3.

## [1.1.2] — Built-in homes module

### Added
- Added built-in personal homes: `/sethome`, `/home`, `/delhome`, and `/homes`.
- Added UUID-based persistent home storage, configurable home limits, and a bypass permission.
- Added safe-destination validation before home teleportation.
- PrimeX routes home commands to P-NAVIGATION when that specialist plugin is installed, avoiding a competing home store.

### Compatibility
- PrimeAPI remains optional.
- PrimeX retains its built-in homes implementation when P-NAVIGATION is absent.
- Java 21, Paper API 1.20.6 baseline; Folia behavior requires live testing.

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

## [1.1.0] — Time, uptime, Vanish and configuration

### Added
- `/time` displays the current player session duration.
- `/uptime` displays server JVM uptime; `/uptime more` shows server, Minecraft, online, worlds, Java and memory information.
- Added `/vanish` and alias `/v`, with `primex.vanish.see` visibility permission.
- Added independent Vanish settings for item pickup, mob targeting, chat, join/quit messages and optional integrations.
- Added EssentialsX, DiscordSRV, dynmap and squaremap synchronization toggles.

### Improved
- Added an independent `see-permission` setting for Vanish visibility.
- All additional Vanish features and integrations have independent `config.yml` toggles.
- External statuses are reset correctly when an integration is disabled or a player exits Vanish.

### Compatibility
- Java 21, Minecraft 1.20.6+, Paper and Folia (Folia compatibility must be verified on a live server).
- EssentialsX, DiscordSRV, dynmap and squaremap remain optional; Vault is not used.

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
