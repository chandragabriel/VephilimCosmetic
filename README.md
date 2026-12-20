> RC11: [Panduan instalasi dan pengujian](docs/RC11.md).

# VephilimCosmetic

Native cosmetic engine for Paper 1.21.11 / Java 21. Release candidate 1.0.0-RC11; runtime qualification pending.

## Features
- Inventory wardrobe, ownership, previews and five presets.
- Item Display attachments, animated rigs, offline Blockbench converter.
- Aura, trail, balloon, cosmetic pet, particle emote and owner-only spray.
- Admin inventory, online player management, model importer, transform editor.
- JSON player storage and optional integrations: ItemsAdder, PlaceholderAPI, LuckPerms permissions, Vault, WorldGuard, Floodgate/Geyser detection.
- No SQL or mandatory premium plugin. Custom visuals require matching resource assets.

## Installation
Build with Java 21 and Gradle 8.14.3: `gradle clean build`. Copy the JAR from build/libs to a test Paper server plugins folder and restart. Use /cosmeticadmin to grant demo cosmetics and /cosmetic to equip. Back up plugin data before upgrades.

## Commands
- /cosmetic — wardrobe
- /cosmetic equip <id> — equip owned cosmetic
- /cosmetic clear — unequip
- /cosmeticadmin — admin inventory
- /cosmeticadmin grant <id> — grant to self
- /cosmeticadmin reloadmessages — reload messages only

## Documentation
See [admin GUI](docs/ADMIN-GUI.md), [import](docs/IMPORT.md), [localization](docs/LOCALIZATION.md), [permissions](docs/PERMISSIONS.md), [purchase recovery](docs/PURCHASE-RECOVERY.md), [runtime qualification](docs/RUNTIME-QUALIFICATION.md).

Purchases disabled by default. Bedrock custom visuals, actual rig rendering, runtime integration and performance are not qualified. Do not treat CI success as production approval.
