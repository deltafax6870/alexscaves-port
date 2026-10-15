# Alex's Caves — NeoForge 1.21.1 port

Unofficial 1.21.1 compatibility work based on [AlexModGuy/AlexsCaves](https://github.com/AlexModGuy/AlexsCaves), branch `1.21.1`.
Original creators: Alexthe668, Noonyeyz, and the upstream contributors. See [LICENSE.md](LICENSE.md).

Only Minecraft 1.21.1 is in scope. A later Minecraft version will be a separate user-requested phase.
The supplied Forge 1.20.1 jar was decompiled locally for comparison; development uses upstream source.

## Build

Requires Java 21 and the matching NeoForge Citadel library.
The upstream Alex's Caves build assumed a sibling Citadel jar with a fixed local path.
This repository accepts `-PcitadelJar=<path-to-jar>` and declares Citadel as required in its mod metadata.

The dependency reference is [AlexModGuy/Citadel](https://github.com/AlexModGuy/Citadel), branch `1.21`, revision `badebf6505f56650fd770887329d82b1a88f3f79`.
Build that revision and copy `citadel-1.21.1-2.7.1.jar` into `.local/dependencies/`, or supply its path explicitly:

```sh
bash gradlew build -PcitadelJar=<path-to-citadel-jar>
```

The default input is `.local/dependencies/citadel-1.21.1-2.7.1.jar`.
Citadel stays a separate dependency; it is not bundled into the port jar.
Validation: the upstream Citadel dependency and this mod both build successfully for NeoForge 1.21.1. The port artifact is `alexscaves-2.0.2-port-1.21.1.jar`. A successful build alone does not verify biomes, mobs, rendering, network packets, saved worlds, or mixin behavior.

Original jars, decompilation, reference checkouts, credentials, build outputs, and logs are excluded from Git.
