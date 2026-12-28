# Stardew Fishing Fabric

Fabric port of Stardew Fishing for Minecraft 1.20.1, 1.21.1, 1.21.11, 26.1.2, 26.2 and 26.3.

## Lure and bobbers

Lure adds two pixels per level to the green fishing bar, up to six pixels at Lure III. Lure I also unlocks a second bobber slot. For example, you can combine Sonar with Cork to see the fish and get a bigger bar.

With inventory equipping enabled, right-click a rod with a bobber to fill the first available slot. If both are full, a single bobber replaces the second one. Right-click with an empty cursor to remove the second bobber first. Both active bobbers use durability. Removing Lure leaves the second bobber on the rod, inactive and removable.

## Compatibility

Install Fabric API on all versions. Minecraft 1.20.1, 26.2 and 26.3 also need Forge Config API Port. The 26.1.2 build bundles it.

- On Minecraft 1.20.1 and 1.21.1, enable third-party minigames in Tide 2.1.1 to use the Stardew minigame with Tide rods. Hybrid Aquatic 1.7.5 contributes its fish and crates to the fishing loot table.
- On Minecraft 26.3, the official Matcha Flavoured 1.12.9 Fabric mod keeps its fish models and rarity lore through the minigame.

### Upstream versions

The Fabric patch number tracks fixes in this port. Each target follows the corresponding [Stardew Fishing](https://github.com/BrownBear85/stardewfishing) branch.

| Minecraft | Fabric release | Upstream baseline |
| --- | --- | --- |
| 1.20.1 | 3.9.2-fabric | [Forge 3.9 · `6b995df`](https://github.com/BrownBear85/stardewfishing/commit/6b995dfbec7fbceb90ef37898026698f10dd7bcb) |
| 1.21.1 | 3.8.2-fabric | [NeoForge 3.8 · `8d642bc`](https://github.com/BrownBear85/stardewfishing/commit/8d642bc5d2b8e202c2338b4a42b1ff66f8b9fa73) |
| 1.21.11 | 3.8.2-fabric | [NeoForge 3.8 · `c2c862b`](https://github.com/BrownBear85/stardewfishing/commit/c2c862bd8dbd947d5946efd006c02db3b6b56073) |
| 26.1.2 | 3.8.2-fabric | [NeoForge 3.8 · `52b466e`](https://github.com/BrownBear85/stardewfishing/commit/52b466e8f498a72424a7ce2cf9741113148c4079) |
| 26.2 | 3.8.2-fabric | [NeoForge 3.8 · `eb3c3eb`](https://github.com/BrownBear85/stardewfishing/commit/eb3c3eb609709829ed76aff4e8a2c8c6d4182a58) |
| 26.3 | 3.8.2-fabric | [NeoForge 3.8 · `5ee9a3b`](https://github.com/BrownBear85/stardewfishing/commit/5ee9a3bb53904f95cb1ca59b6c0fccbc3d284c05) |

## Building

The root Gradle project uses [KltytonTemple](https://github.com/kltyton/KltytonTemple) to select and build independent targets. Install JDK 25 for Gradle and the toolchain required by your target (17 for 1.20.1, 21 for 1.21.1 and 1.21.11, and 25 for 26.x).

- Run `./gradlew listTargets` to see the targets or `./gradlew buildAllTargets` to build all six.
- Run `./gradlew build_fabric_1_21_11` to build one target.
- Run `./gradlew select_fabric_1_21_11` to select the shared sources shown by the IDE.
- Find the JARs under each target's `build/libs` directory.

Shared gameplay, assets and data live in `common/src/main`. Minecraft API and resource format differences live in `common/src/compat/minecraft`. Fabric metadata, access wideners and target tests live under `targets/fabric-*`.

## 许可与署名

原模组作者为 [bonker](https://modrinth.com/user/bonker)。项目按 [MIT License](LICENSE) 发布。
