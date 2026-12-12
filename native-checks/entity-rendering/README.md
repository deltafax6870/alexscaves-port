# Native entity rendering checks

This optional client fixture compiles the production render-state bridge against native Minecraft 26.1.2 and NeoForge 26.1.2.122. It loads the real Citadel dependency; use a Citadel build containing `PartRenderCapture`.

Run with Java 25:

```sh
./gradlew -PportEntityProbe :entityProbe:runClient
```

On a locked or headless desktop:

```sh
xvfb-run -a -s '-screen 0 1280x720x24 -nolisten tcp' ./gradlew -PportEntityProbe :entityProbe:runClient
```

The fixture creates its own disposable flat singleplayer world. Two native mobs use the production bridge to extract different posed Citadel parts, colors, and held-item states. A native vanilla cow is submitted as a carried mob through each captured state. Assertions check independent model data after shared-model mutation, held-item extraction, nested entity states, and dispatcher registration. A captured framebuffer and completion marker are written in `.local/entity-probe-client`.

The fixture cannot produce a production JAR. Normal root compilation continues to include the complete mod source tree. Passing this focused check does not establish that Alex’s Caves as a whole compiles or is ready for gameplay. Software OpenGL validates rendering behavior here; it does not measure hardware gaming performance.

The quad checks compare the production deferred path with native baked-quad emission, including colors, light, overlays, UVs, normals, outline color, caller mutation, and six uniform/non-uniform parent/local scale combinations. After equivalence passes, paired warmed samples measure both extraction and extraction plus actual native vertex-buffer emission. Raw samples are saved as `native-quad-capture-benchmark.json` in the fixture game directory. These measurements are allocation per operation and CPU time, not retained game heap or FPS.

For numerical checks and the benchmark without generating the disposable world, add `-PportQuadBenchmarkOnly`.

Projected-item validation loads the actual dagger and peppermint models/textures from production resources. Real vanilla stacks select those models through the native item-model component, so the check needs no replacement game classes or full-mod registry stubs. It checks the baked particle materials, both native atlas bindings, projected geometry and a separate nonliving item submission in the rendered scene. Test stacks are initialized only after world registry components are bound.

The block-entity scene registers the production bridge for real native signs in the disposable world. Two independent Citadel poses/colors, native block props and special-model shields are extracted through the real dispatcher. A native client destruction-animation update exercises the additional decal pass without destroying a block. Assertions check frozen geometry, position metadata, attached props and destruction submissions; the captured frame shows the crack overlay.

Special-model projection registers the production render pipelines and applies the Tesla material to a real native shield. The fixture supplies only the narrow read-only sampler access configuration used in production. Surface nodes are projected through their actual texture bindings; an item renderer with an opaque text-effect node is retained as a complete native item draw instead of losing the effect. Assertions check the captured fallback and actual special-model texture binding.

Level-effect checks use the real level extraction/custom submission events. A frame-owned native block marker is captured during extraction and appears in the scene. Two corrosion requests for one actual stone block coalesce to one maximum-progress native block-destruction record each frame; the scene verifies its crack material without destroying the block.

Static preview checks resolve actual adult/baby cow renderer states through native submission, assert distinct selected meshes, and draw their frozen geometry. The preview helper renders model-only poses without retaining a living entity in the deferred commands.

The regular-asset check loads all production model/texture files and generated regular item definitions. It resolves four actual dinosaur nugget variants through the native numeric property codec, checks uranium/Altar models do not fall back, and verifies both spawn-egg color components reach native tint arrays. The preserved authored model selectors also pass independent boundary/seeded comparisons. Custom builtin/entity models remain for their dedicated native renderer path; no flat placeholder is generated for them.

The complete regular asset bake has no missing-parent, missing-texture or failed-bake warnings after model corrections. Wrapped UVs are normalized without changing the exterior shape; the Altar top is split at its UV wrap seam. Internal `#missing` faces are omitted only where another cuboid completely covers the face. The native data-defined spawn egg preserves separate base/spot tint channels and consumes the authored colors from custom-model data.

Tint checks resolve the authored Tablet/Jelly Bean models through native ItemTintSource codecs and assert exact layer-color arrays. Fluid checks register actual native test fluid types with the production materials and inspect the baked model set: fully opaque Acid textures select the opaque layer, Soda remains translucent, and both original sprite pairs resolve.
