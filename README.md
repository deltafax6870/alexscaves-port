# Alex's Caves — NeoForge port workspace

[**Optimization report, benchmark data, and plots**](optimization.md) · [Reproduction and contribution guide](CONTRIBUTING.md)

Compatibility work based on [AlexModGuy/AlexsCaves](https://github.com/AlexModGuy/AlexsCaves). Original creators: Alexthe668, Noonyeyz, and upstream contributors. See [LICENSE.md](LICENSE.md) and [licenses](licenses) for attribution.

## Minecraft 26.1.2 status

The custom 26.1.2 branch is incomplete and does not currently produce a working production JAR. The native graphics fixtures exercise selected rendering adapters; passing a fixture does not establish that the complete mod builds or works.

Published community NeoForge 26.1.2 releases are now available. Prefer evaluating these before duplicating the port:

- [Alex's Caves Continued](https://www.curseforge.com/minecraft/mc-mods/alexs-caves-continued/files/9256338), [source](https://github.com/Codx-org/AlexsCavesContinued). Version 1.1.3 requires CodxLib and includes a relocated Citadel subset.
- [Alex's Caves Fabric/NeoForge Port — NeoForge release](https://www.curseforge.com/minecraft/mc-mods/alexs-caves-fabric-neoforge-port/files/8470695), [NeoForge source](https://github.com/Thiov/alexscaves-neoforge). This alternative requires standalone Citadel.

Both alternatives use the `alexscaves` mod ID; install one alternative at a time. Existing source work and measured rendering optimizations remain preserved here. Duplicate porting is deferred while evaluating published compatible releases. No community artifact is represented as a successful build of this repository.

The current build configuration targets Minecraft 26.1.2, NeoForge 26.1.2.122 and Java 25. It requires a matching native Citadel JAR and matching JEI compile dependency. An explicit Citadel dependency may be supplied with `-PcitadelJar=<path-to-jar>`. Complete compilation and production gameplay verification remain outstanding.

## Earlier Minecraft 1.21.1 work

The earlier source rebuild produced `alexscaves-2.0.2-port-1.21.1.jar`. That historical artifact is not a 26.1.2 build. A successful compile alone does not verify biomes, mobs, rendering, network packets, saved worlds or mixins.

Original jars, decompilation, reference checkouts, credentials, build outputs and private test logs are excluded from Git.

## Preserved primitive-club migration work

The legacy source also preserves a partial native migration of primitive-club
combat, repair, and enchantability hooks to the current item/component APIs.
This source work remains unfinished and does not constitute a successful full
production build. The validated community Alex's Caves binary is a separate
artifact; it is not built from this incomplete source tree.
