# Research: How Litematica draws schematic ghosts

Background for the Builder villager's planned-building ghost, which should look like a Litematica schematic placement. Litematica is maruohon's client-side schematic mod for Fabric. Gathered November 2026 from the source on GitHub: mainly the `pre-rewrite/fabric/1.21.1-masa` branch of `maruohon/litematica` (the newest modern-version branch in maruohon's repo), its `en_us.json` config tooltips, and malilib for colour parsing. Defaults were compared with the `26.3` branch of `sakura-ryoko/litematica`, the fork that now ships the modern builds. The Modrinth page was also checked. Colours are written as malilib writes them, `#AARRGGBB`: alpha first ([Color4f.fromColor][color4f]). Anything marked *Unverified* couldn't be confirmed from these sources.

## 1. The ghost blocks themselves

- **Opaque by default, not translucent.** `renderBlocksAsTranslucent` defaults to **false** ([Configs.java L186][cfg-vis]). With it off, each schematic block is drawn in its normal render layer (solid, cutout or translucent), so it looks just like a real block ([ChunkRendererSchematicVbo L460-461][chunk-blocks]). The tooltip: "If enabled, then the schematics are rendered using translucent 'ghost blocks'" ([en_us.json L298][lang]).
- **Ghost alpha 0.5 when translucent is on.** `ghostBlockAlpha` defaults to **0.5** (range 0 to 1) ([Configs.java L181][cfg-vis]). The tooltip says it only applies once `renderBlocksAsTranslucent` is on ([en_us.json L293][lang]). With translucency on, every block goes into the translucent layer ([ChunkRendererSchematicVbo L461][chunk-blocks]), and the layer is drawn with the shader colour set to `(1, 1, 1, alpha)`. That is a flat alpha multiply, with no tint ([WorldRendererSchematic L466-471, L514-516][wrs-blocks]). `renderTranslucentBlockInnerSides` defaults to false, so faces between two ghost blocks are hidden ([Configs.java L193][cfg-vis], [en_us.json L305][lang]).
- **There's a hotkey to switch modes.** `toggleTranslucentRendering` exists but has no default key ([Hotkeys.java L76][hotkeys]).
- **Ghosts only appear where the world has air.** A schematic block is drawn only where the client world has air at that spot ([ChunkRendererSchematicVbo L432][chunk-blocks]). `renderCollidingSchematicBlocks` (default false) can also draw it over a wrong block ([Configs.java L187][cfg-vis]). Once the right block is placed, the ghost disappears.
- Same defaults in the maintained fork: `ghostBlockAlpha` 0.5 and `renderBlocksAsTranslucent` false ([sakura-ryoko Configs.java][cfg-fork]).

## 2. The block overlay: missing, wrong and extra

Each block of the placement gets an overlay type by comparing the schematic block with the world block ([ChunkRendererSchematicVbo L734-768][chunk-type]):

| Type | When | Default colour | Fill alpha | RGB |
| --- | --- | --- | ---: | --- |
| Missing | schematic has a block, world has air | `#2C33B3E6` | 0x2C, about 17% | `#33B3E6` sky blue |
| Extra | schematic has air, world has a block | `#4CFF4CE6` | 0x4C, about 30% | `#FF4CE6` magenta-pink |
| Wrong block | different block | `#4CFF3333` | about 30% | `#FF3333` red |
| Wrong state | same block, different state | `#4CFF9010` | about 30% | `#FF9010` orange |
| Correct | identical state | no overlay (`NONE`) | n/a | n/a |

Colours from [Configs.java L317-320][cfg-col]. The maintained fork has the same four colours ([sakura-ryoko Configs.java][cfg-fork]). When overlays overlap, the higher priority wins: wrong block, then wrong state, then extra, then missing ([OverlayType.java][overlaytype]). The fork adds a fifth type, "different block", `#30F8D650` (yellow), for a block from the same tag group with a matching state. It is controlled by a separate option ([sakura-ryoko Configs.java][cfg-fork]). *Unverified:* whether that type is on by default.

- **Both filled sides and outlines, on by default.** `schematicOverlayEnableSides` is **true** and `schematicOverlayEnableOutlines` is **true** ([Configs.java L194, L196][cfg-vis]). The sides are translucent quads in the colour above. The outline uses the same RGB but **forces alpha to 1.0**, so the edges are solid lines ([ChunkRendererSchematicVbo L577][chunk-overlay]).
- **Shape.** The sides are a full cube by default (`schematicOverlayModelSides` false). For *missing* blocks, the outline follows the block model's edges (`schematicOverlayModelOutline` true), so a missing stair gets a stair-shaped outline ([Configs.java L197-198][cfg-vis], [ChunkRendererSchematicVbo L528-628][chunk-overlay]). `overlayReducedInnerSides` (default false) can merge the faces and edges between neighbouring blocks of the same type ([Configs.java L183][cfg-vis]).
- **Line width 1.0 normally, 3.0 when drawn through walls** (`schematicOverlayOutlineWidth` and `schematicOverlayOutlineWidthThrough`) ([Configs.java L199-200][cfg-vis], [LitematicaRenderer L227-235][lr-overlay]).
- **Draw details.** Overlays are drawn after the blocks with culling off, blending on, and a polygon offset of (-0.4, -0.8), which pulls the overlay slightly toward the camera so it doesn't flicker against block faces ([LitematicaRenderer L221-245][lr-overlay]). Outlines are drawn first, then the quads ([WorldRendererSchematic L540-543][wrs-overlay]).
- **What a half-built build looks like:** the unbuilt part shows normal-looking blocks with a faint sky-blue film and solid sky-blue edges. Placed correct blocks look plain. Mistakes glow red or orange, and blocks that are in the way glow pink.

## 3. Placement boxes

- **Each placement gets its own colour.** New placements cycle through a 20-colour "Kelly" palette of high-contrast colours. The first is `#FFB300` vivid yellow, then `#803E75` purple, `#FF6800` orange, `#A6BDD7` light blue, `#C10020` red, and so on ([OverlayRenderer L61-82][or-kelly], [SchematicPlacement L1037-1040][sp-color]). The colour is drawn at alpha 1.0 ([SchematicPlacement L270-273][sp-color]).
- **Sub-region boxes:** a 1 px outline in the placement colour, with the corner blocks outlined. The selected placement's selected box is cyan, `#16FFFF` ([OverlayRenderer L94, L187-190, L262-290][or-boxes]).
- **Enclosing box:** `renderPlacementEnclosingBox` defaults to **true**. It is a 1 px outline in the placement colour around all sub-regions ([Configs.java L191][cfg-vis], [OverlayRenderer L198-204][or-boxes]). *Unverified:* the exact rule in `shouldRenderEnclosingBox()`, probably "more than one sub-region".
- **Origin:** the origin block gets a **2 px** outline in the placement colour, or `#00FFFF` cyan when selected ([OverlayRenderer L95, L135, L195-196][or-boxes]).
- **Box sides are off by default.** `renderPlacementBoxSides` and `renderPlacementEnclosingBoxSides` are both false. When turned on, the sides use the box colour at `placementBoxSideAlpha` **0.2** ([Configs.java L184, L190, L192][cfg-vis], [OverlayRenderer L206-210, L278-290][or-boxes]).
- The boxes use the depth test, so walls hide them. They don't write depth ([OverlayRenderer L139-142][or-boxes]).
- Area selections (the tool for saving a schematic) use different colours: red corner 1, blue corner 2, and X/Y/Z edges in red, green and blue. Their sides are on by default, `#30FFFFFF` ([OverlayRenderer L87-93][or-colors], [Configs.java L185, L311][cfg-col]).

## 4. Other distinctive touches

- **Overlay through walls is off by default** (`schematicOverlayRenderThroughBlocks` false). Holding **Right Ctrl** (`renderOverlayThroughBlocks`) turns off the depth test for the overlay and thickens the lines to 3 px. The tooltip says it is "probably only useful once you are finished building" ([Configs.java L201][cfg-vis], [Hotkeys.java L41][hotkeys], [WorldRendererSchematic L576-581][wrs-overlay], [en_us.json L313][lang]).
- **Layer modes:** All (default), Single layer, Layer range, All below, All above, so you can show one Y slice at a time. Hotkeys are Page Up and Page Down, and M+Page Up or Page Down cycles the mode ([malilib LayerMode.java][layermode], [Hotkeys.java L18-21][hotkeys]). `layerModeFollowsPlayer` (default false) makes the layer follow the player ([Configs.java L71][cfg-gen]).
- **Schematic Verifier highlights** are separate from the live overlay. You select errors in a GUI, and they are drawn **through walls**, with 2 px lines (6 px for the one you're looking at) and sides at `verifierErrorHilightAlpha` **0.2** ([OverlayRenderer L367-372, L427, L448][or-verifier], [Configs.java L272][cfg-col]). They use different, more saturated colours: missing `#00FFFF`, extra `#FF00CF`, wrong block `#FF0000`, wrong state `#FFAF00`, correct `#11FF11` ([SchematicVerifier L1022-1029][verifier]). This is the only place a "correct" colour exists.
- **Shaders:** the Modrinth page warns that the rendering doesn't work properly with shaders (even Iris) in 1.21.3+ ([Modrinth][modrinth]).
- The Modrinth gallery has captions, not descriptions, for example "Schematic Verifier Highlights" ([Modrinth][modrinth]). *Unverified:* the look was not checked against screenshots, only against code.

## What this suggests for the Builder ghost

Litematica's "ghost" is really two layers. The first is the block itself, opaque by default or at 0.5 alpha in translucent mode. The second is a thin sky-blue `#33B3E6` film at about 17% alpha on every unbuilt block, with solid 1 px sky-blue edges, plus a 1 px coloured box around the whole build. Placed blocks lose both layers. The closest match to what players picture from Litematica is translucent blocks at 0.5 alpha (*Unverified:* how many players turn translucency on), the blue film and edges, and a yellow `#FFB300` enclosing box.

## Sources

- maruohon/litematica, `pre-rewrite/fabric/1.21.1-masa`: [Configs.java][cfg-vis], [Hotkeys.java][hotkeys], [ChunkRendererSchematicVbo.java][chunk-blocks], [WorldRendererSchematic.java][wrs-blocks], [LitematicaRenderer.java][lr-overlay], [OverlayRenderer.java][or-boxes], [OverlayType.java][overlaytype], [SchematicPlacement.java][sp-color], [SchematicVerifier.java][verifier], [en_us.json][lang]
- maruohon/malilib: [Color4f.java][color4f], [LayerMode.java][layermode]
- sakura-ryoko/litematica, `26.3`: [Configs.java][cfg-fork]
- Modrinth: [Litematica][modrinth]

[cfg-gen]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/config/Configs.java#L71
[cfg-vis]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/config/Configs.java#L172-L206
[cfg-col]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/config/Configs.java#L309-L320
[cfg-fork]: https://github.com/sakura-ryoko/litematica/blob/26.3/src/main/java/fi/dy/masa/litematica/config/Configs.java
[hotkeys]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/config/Hotkeys.java#L18-L77
[chunk-blocks]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/schematic/ChunkRendererSchematicVbo.java#L416-L496
[chunk-overlay]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/schematic/ChunkRendererSchematicVbo.java#L498-L647
[chunk-type]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/schematic/ChunkRendererSchematicVbo.java#L734-L805
[wrs-blocks]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/schematic/WorldRendererSchematic.java#L408-L520
[wrs-overlay]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/schematic/WorldRendererSchematic.java#L540-L585
[lr-overlay]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/LitematicaRenderer.java#L221-L247
[or-kelly]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/OverlayRenderer.java#L61-L83
[or-colors]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/OverlayRenderer.java#L87-L96
[or-boxes]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/OverlayRenderer.java#L127-L330
[or-verifier]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/OverlayRenderer.java#L367-L470
[overlaytype]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/util/OverlayType.java
[sp-color]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/schematic/placement/SchematicPlacement.java#L1037-L1045
[verifier]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/schematic/verifier/SchematicVerifier.java#L1022-L1029
[lang]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/resources/assets/litematica/lang/en_us.json
[color4f]: https://github.com/maruohon/malilib/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/malilib/util/Color4f.java#L55-L66
[layermode]: https://github.com/maruohon/malilib/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/malilib/util/LayerMode.java
[modrinth]: https://modrinth.com/mod/litematica
