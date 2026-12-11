# Native rendering compatibility checks

This opt-in fixture compiles the actual `ACRenderTypes` and `ACInternalShaders` production sources with the real Minecraft 26.1.2 / NeoForge 26.1.2.122 APIs. It is a focused graphics check. The normal root project continues to compile all production sources; passing this fixture does not establish a complete playable Alex’s Caves port.

The fixture refuses JAR packaging and uses a separate game directory and disposable flat worlds. It does not load the complete Alex’s Caves mod, its world generation, or its gameplay registries. The target Citadel build is supplied in the root project’s ignored `.local/dependencies` directory, or through `-PcitadelJar`.

## Run

Use Java 25, with Java 21 available for the asset tooling:

```sh
./gradlew -PportShaderProbe :renderProbe:compileJava
xvfb-run -a -s '-screen 0 1280x720x24 -nolisten tcp' ./gradlew -PportShaderProbe -PportPostProbe -PportCacheProbe :renderProbe:runClient
```

The driver compiles all 29 production pipelines, draws each into a private framebuffer and reads it back. It requires 28 colored tiles and the intentional depth-only mask, stable setup identities, and no new OpenGL errors. The post-effect check requires three separate effect targets, native framegraph processing, nonzero output colors, and successful compositing for radiation glow, holograms and the witch outline. Framebuffer images and the completion marker stay in the ignored game directory.

The eight authored shader programs use native uniform buffers and the target game’s fog/light includes. The source/link check uses those actual target includes and requires `glslangValidator`:

```sh
python3 native-checks/render-pipelines/tools/check_core_shaders.py
```

## Allocation benchmark

The benchmark compares constructing an equivalent native gel setup on each call with the production cached lookup. Both use the same pipeline, format, output target, outline, crumbling and sorting flags. It records 30 samples of 5,000 lookups after warming both variants, uses the current thread’s allocation counter when available, and verifies eviction of old dynamic texture entries. The cache evicts at 256 texture setups per style and can be cleared at pipeline registration.

For the CPU-only check, no game window is needed:

```sh
./gradlew -PportShaderProbe :renderProbe:benchmarkCache
```

The results describe native setup construction/lookup and allocation churn. They are not an original-version Minecraft FPS comparison or a retained-heap measurement. The uncached baseline reproduces the per-call construction pattern using target APIs; the legacy `RenderStateShard` implementation cannot execute on the target game. Raw samples stay local and are not committed.
