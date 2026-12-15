# Black Hole Mod — Minecraft 1.21.11

A client-side Fabric prototype that draws a 3D black-hole structure in world space.

## Current prototype
- Press **G** to spawn the visual about 9 blocks in front of you.
- Press **G** again to remove it.
- A spherical event-horizon wire mesh.
- Multiple concentric disk rings at different heights, with animated rotation.
- A simple photon-ring approximation and sparse orbiting dust sparks.
- The visual is world-space geometry, so you can walk around it and see it from different angles.

## Important limitations
This is a first rendering prototype, not a physically accurate black-hole simulation.
- The disk is currently line geometry, not a volumetric plasma simulation.
- The photon ring is an approximation.
- There is no gravitational lensing of the Minecraft scene yet. That requires a separate framebuffer/post-processing pass and careful compatibility work with the active renderer.
- The visual is client-side and is not synchronised to other players.
- It has not been compiled or tested in-game in this environment. Treat it as source to build and debug, not as a guaranteed ready-to-drop JAR.

## Build
1. Install Java 21.
2. Open this folder in IntelliJ IDEA or run `gradle build` from a terminal with Gradle installed.
3. The built JAR should appear in `build/libs/`.
4. Put the JAR in your Fabric 1.21.11 `mods` folder with Fabric API installed.

## Versions
- Minecraft 1.21.11
- Fabric API 0.141.1+1.21.11
- Fabric Loader 0.18.4
- Java 21
- Official Mojang mappings (the recommended mapping path for 1.21.11)

## Notes
This project uses Fabric's 1.21.11 world-render event API. Renderer replacements or mods that substantially alter the world render pipeline may affect compatibility.


## SpaceEngine-inspired shader prototype (not yet wired into Minecraft)
The archive also contains:
- `assets/blackhole/shaders/core/blackhole.vsh`
- `assets/blackhole/shaders/core/blackhole.fsh`

The fragment shader sketches a ray-marched black-hole appearance with:
- curved ray directions as an approximate gravitational-lensing effect,
- a dark event-horizon silhouette,
- a narrow photon-region glow,
- a temperature-based disk colour gradient,
- multi-scale procedural turbulence and clumpy filaments,
- approximate relativistic Doppler brightening on the approaching side.

**Important:** these GLSL files are a rendering prototype only. They are not currently registered or invoked by the Java mod, and they do not yet sample/distort the Minecraft scene behind the black hole. The current in-world Java renderer remains the simple geometry prototype. A proper next integration step is a custom render pipeline that supplies camera uniforms and composites the shader with the world framebuffer. The lensing math here is deliberately an approximation, not a full general-relativity geodesic solver.


## One-click Windows build
1. Extract the entire ZIP to a normal folder (not inside the ZIP).
2. Double-click `BUILD-MOD.bat`.
3. The script downloads Java 21 and Gradle 8.14.3 if needed, then runs the Gradle build.
4. If successful, it creates `BlackHoleMod.jar` in the project folder and offers to copy it to `.minecraft/mods`.

If the build fails, send `ERRORS_ONLY.txt` (and, if needed, `BUILD_LOG.txt`). The script automates the build and reports errors; it does not guarantee the source compiles.


## Build configuration update
The one-click script now uses Gradle 9.2.1 and the `net.fabricmc.fabric-loom-remap` 1.14.10 plugin ID/version, which is the current Loom plugin ID for obfuscated Minecraft versions including 1.21.11. If it still fails, send the complete `BUILD_LOG.txt`; the short error excerpt alone does not show whether a repository/network issue remains.


## Build script update (v2)
This version installs Gradle 9.2.1 into its own `tools/gradle-9.2.1` folder, so it cannot accidentally reuse the older Gradle 8.14.3 cached by the first script. It also runs with `--refresh-dependencies --stacktrace --info` and captures more useful resolution details in `BUILD_LOG.txt`.

## SpaceEngine-style settings update (0.2.0-dev)

Press **H** in-game to open the settings screen. Press **G** to create/remove the current local prototype black hole.

The settings screen currently includes presets (Schwarzschild, Kerr, Supermassive, Stellar-mass, Custom), spin, event-horizon scale, disk radii/thickness/brightness, turbulence, lens-strength, Doppler-beaming, photon-ring intensity, exposure, rotation speed, and a quality selector. Settings are stored in `config/blackhole-client.properties`. The **Show locally** switch only changes rendering on that client.

### Important implementation status

This update adds the settings UI and persistent client preferences, and connects the basic geometric renderer to the event-horizon scale, disk geometry/brightness, photon-ring visibility, and rotation speed controls. It does **not** yet implement a SpaceEngine-equivalent renderer. The existing world renderer is still line-based geometry; the lensing, Doppler, turbulence, exposure, and quality values are currently configuration controls reserved for the shader renderer and do not yet produce their full intended visual effects.

The GLSL file remains a prototype and is not wired into Minecraft's framebuffer/post-processing pipeline. There is no server-authoritative black-hole entity/network sync yet. Consequently, pressing G currently creates a local-only prototype and other players will not receive it. A future multiplayer implementation needs server-side creation/state packets plus a separate client-local visibility preference; local hiding must never delete or despawn the server object.

This source has not been compiled or tested in-game in this environment. Treat it as a development update, not a verified release.


## 0.2.1 startup compatibility fix

- Moved config-path resolution out of static class initialization. The previous build called `Minecraft.getInstance()` while the settings class was loading, which can happen before the client singleton is ready and can crash startup. The config now uses Fabric Loader's config directory.
- Added guards for missing world-render matrices/consumers and ensured the pose stack is popped even if rendering throws.
- Rendering still uses Minecraft's standard `VertexConsumer` and built-in line render type; it does not make direct OpenGL or Vulkan calls. This is the correct shared rendering path for Sodium and Polydium's Vulkan backend.

This source change has not been compiled or tested in-game in this environment.


## 0.2.2 entrypoint fix and renderer compatibility

- Made `BlackHoleClient`'s no-argument constructor public. Fabric's default client entrypoint adapter instantiates this class reflectively; a private constructor causes the exact `IllegalAccessException` seen in the startup crash report.
- Kept rendering on Fabric/Minecraft's `WorldRenderContext`, `VertexConsumer`, and built-in render-type path. There are no direct OpenGL or Vulkan calls, so the same source/JAR is intended to run on the standard Sodium renderer and on a compatible Vulkan backend such as Polydium.
- The GLSL prototype files are not currently used by the Java renderer.

This source update has not been compiled or runtime-tested here. Test first with Sodium only, then with Polydium enabled alongside Sodium.
