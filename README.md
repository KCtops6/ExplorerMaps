# ExplorerMaps

**ExplorerMaps** is a lightweight, command-driven Minecraft Forge mod for **1.20.1** that gives server admins, mapmakers, and modpack developers full control over custom explorer maps and loot chest map generation—without needing to manually write or reload JSON datapacks.

Create explorer maps pointing to exact coordinates or the nearest vanilla/modded structure, edit or remove markers on existing maps, tag maps with custom loot tables, and dynamically inject structure-locating explorer maps directly into any chest loot table at runtime.

---

### ✨ Key Features
* **Structure Explorer Maps:** Locate the nearest vanilla or modded structure and generate a ready-to-use explorer map pointing right to it.
* **Custom Coordinate Maps:** Create explorer maps centered on any `(x, z)` coordinate with customizable zoom scale (`0–4`), icon decoration, and display name.
* **Live Map Editing:** Add, update, or remove individual target markers (or clear all markers) on the map currently held in your main hand.
* **Dynamic Chest Loot Injection:** Register persistent rules that inject **structure-locating explorer maps** into any chest loot table (`minecraft:chests/...` or modded chests) with configurable drop chances. Rules are saved to world data and apply immediately—no `/reload` required!
* **Loot Table Tagging:** Attach loot table metadata (`ExplorerMapLootTable` NBT) directly to held or newly created maps.
* **Smart Tab-Completion:** Automatically suggests all registered structures, loot tables, `MapDecoration.Type` icons, and existing marker IDs on your held map.
* **Smoother Player Tracking:** Automatically pushes player position updates every 4 ticks (5x/sec) while holding a filled map for noticeably more responsive marker tracking.

---

### 📋 Commands Overview
*(Requires operator permission level 2)*

| Command | Description |
| :--- | :--- |
| `/explorermap help` | Displays the in-game command reference. |
| `/explorermap add <x> <z> [scale] [decoration] [name]` | Creates an explorer map centered at `(x, z)` with a custom marker. |
| `/explorermap structure <structure> [decoration] [name]` | Finds the nearest structure and creates an explorer map pointing to it. |
| `/explorermap loot <loot_table> [x] [z] [decoration] [name]` | Tags your held map with a loot table, or creates a new tagged map. |
| `/explorermap chestloot add <id> <loot_table> <structure> [chance] [decoration] [name]` | Adds a persistent rule to spawn a structure explorer map inside newly generated chests using that loot table. |
| `/explorermap chestloot list` | Lists all active chest loot map rules. |
| `/explorermap chestloot remove <id>` | Removes a chest loot map rule by ID. |
| `/explorermap modify <id> <x> <z> [decoration] [name]` | Adds or updates a marker on the map held in your main hand. |
| `/explorermap remove <id\|all>` | Removes a specific marker or clears all markers from the held map. |

---

### 💡 Example Usage
**Give yourself a map to the nearest Woodland Mansion:**
`/explorermap structure minecraft:mansion mansion Woodland Mansion Map`

**Add a 50% chance for Shipwreck Treasure chests to contain an Ocean Monument map:**
`/explorermap chestloot add ship_to_monument minecraft:chests/shipwreck_treasure minecraft:monument 0.5 monument Ocean Monument Map`

*(Note: Chest loot rules apply to newly generated chests or newly placed chests with a `LootTable` tag; already-opened chests are not retroactively modified.)*

---

### ⚙️ Configuration
Generated at `config/explorermaps-common.toml`:
* `defaultScale` *(0–4, default: `2`)* — Default zoom level for new explorer maps.
* `defaultDecoration` *(default: `"RED_X"`)* — Default `MapDecoration.Type` icon for new markers.
* `structureSearchRadius` *(1–500, default: `100`)* — Maximum search radius in chunks when locating structures.

---

### 📦 Requirements
* **Minecraft:** `1.20.1`
* **Forge:** `47.x` (built against `47.4.32`)
* **Java:** `17`
