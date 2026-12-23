# Research: How Litematica draws schematic ghosts

**Status:** built, see [Season 1 Villages](../season-1/villages/README.md) for the Builder's ghost. The mod's ghost code points here for the look it copies. Checked November 2026 against the source of `maruohon/litematica` (branch `pre-rewrite/fabric/1.21.1-masa`) and, for defaults, the `26.3` branch of the maintained fork, [sakura-ryoko/litematica][cfg-fork].

Colours are `#AARRGGBB`, alpha first ([malilib][color4f]). *Unverified:* the look was checked against code only, not screenshots.

## The two layers of a ghost

**The block.**

- Litematica draws it opaque by default (`renderBlocksAsTranslucent` is false). With translucency on, `ghostBlockAlpha` is **0.5**, a flat alpha multiply with no tint ([Configs.java][cfg-vis], [WorldRendererSchematic][wrs-blocks]).
- Faces between two ghost blocks are hidden (`renderTranslucentBlockInnerSides` is false).
- A ghost block is drawn only where the client's world has air. It disappears once the right block is placed ([ChunkRendererSchematicVbo][chunk-blocks]).
- *Unverified:* how many players turn translucency on.

**The overlay.** Each block of the schematic is compared with the world block at the same spot ([ChunkRendererSchematicVbo][chunk-type]). The colours are in [Configs.java][cfg-col], and the fork uses the same four.

| Type | When | Fill colour | Fill alpha |
| --- | --- | --- | --- |
| Missing | the world has air | `#2C33B3E6` sky blue | about 17% |
| Wrong block | a different block | `#4CFF3333` red | about 30% |
| Wrong state | same block, different state | `#4CFF9010` orange | about 30% |
| Extra | the schematic has air, the world has a block | `#4CFF4CE6` magenta-pink | about 30% |
| Correct | identical state | none | n/a |

- **Edges** use the same RGB with alpha forced to 1.0, so they are solid lines ([ChunkRendererSchematicVbo][chunk-overlay]). Lines are 1.0 wide, or 3.0 when drawn through walls.
- **Shape:** the fill is a full cube. For missing blocks the edges follow the block's model, so a missing stair gets a stair-shaped outline.
- **No flicker:** overlays are drawn after the blocks with a polygon offset of (-0.4, -0.8), which pulls them slightly toward the camera ([LitematicaRenderer][lr-overlay]). Outlines are drawn first, then the fills.
- **Overlaps:** the priority is wrong block, wrong state, extra, missing ([OverlayType.java][overlaytype]).
- **Through walls:** off by default. Holding Right Ctrl turns it on.

The result on a half-built build: unbuilt parts have a faint sky-blue film with solid blue edges, correct blocks look plain, and mistakes are red or orange.

## Placement boxes

- The first placement's colour is `#FFB300`, vivid yellow. Later ones cycle through a 20-colour palette ([OverlayRenderer][or-kelly]).
- A box encloses the whole placement by default, as a 1 px outline in that colour with no filled sides ([OverlayRenderer][or-boxes]). *Unverified:* the exact rule for showing it, probably more than one sub-region.
- The boxes use the depth test, so walls hide them.

## Features not copied

- Layer modes show one Y slice at a time, or everything above or below it ([LayerMode.java][layermode]).
- The Schematic Verifier draws selected errors through walls in more saturated colours ([SchematicVerifier][verifier]).
- The [Modrinth page][modrinth] warns that its rendering breaks with shaders in 1.21.3+.

[cfg-vis]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/config/Configs.java#L172-L206
[cfg-col]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/config/Configs.java#L309-L320
[cfg-fork]: https://github.com/sakura-ryoko/litematica/blob/26.3/src/main/java/fi/dy/masa/litematica/config/Configs.java
[chunk-blocks]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/schematic/ChunkRendererSchematicVbo.java#L416-L496
[chunk-overlay]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/schematic/ChunkRendererSchematicVbo.java#L498-L647
[chunk-type]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/schematic/ChunkRendererSchematicVbo.java#L734-L805
[wrs-blocks]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/schematic/WorldRendererSchematic.java#L408-L520
[lr-overlay]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/LitematicaRenderer.java#L221-L247
[or-kelly]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/OverlayRenderer.java#L61-L83
[or-boxes]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/render/OverlayRenderer.java#L127-L330
[overlaytype]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/util/OverlayType.java
[verifier]: https://github.com/maruohon/litematica/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/litematica/schematic/verifier/SchematicVerifier.java#L1022-L1029
[color4f]: https://github.com/maruohon/malilib/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/malilib/util/Color4f.java#L55-L66
[layermode]: https://github.com/maruohon/malilib/blob/pre-rewrite/fabric/1.21.1-masa/src/main/java/fi/dy/masa/malilib/util/LayerMode.java
[modrinth]: https://modrinth.com/mod/litematica
