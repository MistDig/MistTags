# MistTags 2.5.1 Beta

MistTags is a lightweight prefix/suffix plugin for staff-controlled temporary and permanent tags.

Documentation: https://mistdig.github.io/MistTags/

## Builds

| JAR | Server platform |
| --- | --- |
| `MistTags-2.5.1-beta-standard.jar` | Bukkit, Spigot, Paper, and Purpur |
| `MistTags-2.5.1-beta-folia.jar` | Folia |

Install one JAR. Both target Java 17 bytecode and Bukkit API 1.19. Use the Java runtime required by your server. The Folia edition uses entity and global-region schedulers and delegates nametags and the tab list to a compatible TAB or PlaceholderAPI integration. Standalone chat formatting remains available. Dialogs require a server exposing Paper's Dialog API. The inventory UI is the fallback for preset selection.

Build the standard edition with `mvn clean package`. Build the Folia edition with `mvn -Pfolia clean package`. The Folia build goes to `target/folia`.

The linked GitHub repository's latest source tag is 2.4.3-beta. Source for the 2.5.0-beta presets, dialogs, and animations in this build was recovered from the published Modrinth binary. Keep your original 2.5.0 source history if you have it.

## Features

- Temporary and permanent prefixes/suffixes
- Permanent presets via `/mt createtag` and permission-based selection through `/tags`
- Per-LuckPerms-group default prefixes/suffixes (`groups.yml`), rendered by MistTags itself so animated group tags work everywhere -- chat included, not just TAB/nametags
- `/mt addprefix`, `/mt addsuffix`, `/mt removeprefix`, `/mt removesuffix`
- `/mt list`, `/mt check`, `/mt stats`, `/mt preview`, `/mt reload`
- Staff manage menu with delete, edit-command, and time-left buttons
- Animated tags from `animations.yml`
- TAB/LPC/LuckPerms-safe display behavior
- PlaceholderAPI expansion with GUI-friendly placeholders
- Editable messages in `msg.yml`
- SQLite storage by default, with optional MySQL/MariaDB storage
- Paper 1.21.7+/26.x Dialog UI for `/mt check` management
- Editable command aliases through `commands.yml`
- Any Unicode emoji/symbol in tags, if the client/server/display plugin can render it

## Display Modes

- `auto`: uses TAB directly when available or hands off to a configured placeholder integration. Without a detected integration, MistTags uses standalone display.
- `tab`: pushes tags into TAB. Normal TAB/LuckPerms prefixes stay until a player has an active MistTags tag; then MistTags wins for that player.
- `standalone`: MistTags formats chat/nametags/tablist itself.
- `placeholder-only`: MistTags only exposes PlaceholderAPI values for another plugin to render.

Smart placeholders

- `%misttags_display_prefix%`: MistTags prefix if active, otherwise LuckPerms prefix. Adds one trailing display space when not empty.
- `%misttags_display_suffix%`: MistTags suffix if active, otherwise LuckPerms suffix. Adds one leading display space when not empty.

## Notes

Config changes to other plugins require `integrations.auto-configure: true`. Set it to `false` on existing installations to disable automatic edits. Previously written placeholders can still be configured manually.

MySQL/MariaDB storage works across servers with field-specific writes. Each server keeps a local tag cache, so changes from another server become visible when that cache is loaded again. Concurrent writes to the same player field resolve in database commit order. Upgrade every instance sharing the database together. Older builds can replace the full table on save. For emojis, configure your database and tables for `utf8mb4`.

For Modrinth, upload the jar as beta until tested on the exact versions/loaders you select.
