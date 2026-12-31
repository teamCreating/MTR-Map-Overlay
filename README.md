<div align="center">
  <img src="src/main/resources/pack.png" alt="MTR Map Overlay logo" width="128" height="128">

  <h1>MTR Map Overlay</h1>

  <p>Render Minecraft Transit Railway routes, physical tracks, live trains, vector station landmarks, and arrival boards directly on your fullscreen map.</p>

  <p>
    <a href="README.md">English</a> &ensp;
    <a href="README.zh-CN.md">简体中文</a> &ensp;
    <a href="https://mtrmapoverlay.benli06.site/en/">Website &amp; Docs</a> &ensp;
    <a href="https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.7.0">v1.7.0 Latest Release</a> &ensp;
    <a href="https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/snapshot">Snapshots</a>
  </p>

  <p>
    <a href="https://modrinth.com/project/ZU7SzyH7"><img src="docs/assets/badges/modrinth-cozy.svg" alt="Available on Modrinth" height="56"></a>
    <a href="https://www.curseforge.com/minecraft/mc-mods/mtr-map-overlay"><img src="docs/assets/badges/curseforge-cozy.svg" alt="Available on CurseForge" height="56"></a>
  </p>

  <img src="docs/assets/screenshots/hero.webp" alt="MTR Map Overlay v1.7.0 on Xaero's World Map" width="960">
</div>

**MTR Map Overlay** brings your [Minecraft Transit Railway (MTR)](https://github.com/Minecraft-Transit-Railway/Minecraft-Transit-Railway) network into **Xaero's World Map**, **JourneyMap**, and—on Minecraft **1.20.1 / 1.21.1**—optional [**Ember’s Atlas**](https://modrinth.com/mod/embers-atlas) and [**Antique Atlas 4**](https://modrinth.com/mod/antique-atlas-4), plus [**Surveyor**](https://modrinth.com/mod/surveyor) station pins. It reads MTR data directly without relying on MTR Surveyor, drawing physical tracks, color-coded transit lines, world-scaled real-time trains, crisp vector landmarks, and interactive station departure boards.

**Supported versions (`v1.7.0`):** Minecraft **1.20.1 / 1.20.4** (Forge & Fabric) and **1.21.1 / 1.21.4** (NeoForge & Fabric) — 8 JARs total.

## Core Features

| Map Mod | Supported Overlay Features |
| :--- | :--- |
| **Xaero's World Map** | Physical rails, route ribbons, world-scaled live trains, vector station/platform/depot icons, host-safe `Routes` / `Tracks` / `MTR ▾` controls, shared layers popover, and pinned station cards with live PIDS arrivals. |
| **JourneyMap** | Fullscreen rails, shared-route bands, world-scaled live trains, vector landmarks, and station boards. Includes native `TRACKS`, `ROUTES`, and `LAYERS` toolbar toggles (supports JourneyMap 5 & 6). |
| **Ember’s Atlas** *(1.20.1 / 1.21.1)* | Fullscreen MTR tracks, parallel route ribbons, world-scaled live trains, vector landmarks, live station boards, and shared `Routes` / `Tracks` / `MTR ▾` controls with layers popover. |
| **Antique Atlas 4** *(1.20.1 / 1.21.1)* | Manuscript visual style with inked rails, track-phased hatching/ties (hidden at overview zoom), stamped station marks, woodcut carriages, folded paper tooltips, parchment station arrival ledger, and a left-side red railway bookmark to control layers. |
| **Surveyor** *(1.20.1 / 1.21.1)* | Shares station landmarks (station pins only, e.g. hovering a station pin in Hoofprint shows its name) with Surveyor frontends while preserving existing station providers (such as `mtrsurveyor:train_station/`). |

- **Optional Atlas & Surveyor Support (MC 1.20.1 / 1.21.1):** In **Antique Atlas 4**, open the red railway bookmark in the left column to manage layers; hover a station to read its note, then click it and choose **Expand** for parchment arrival boards. **Ember’s Atlas** uses the shared `MTR ▾` menu. On Forge or NeoForge, **Surveyor** and **Antique Atlas 4** require **Sinytra Connector** and **Forgified Fabric API** (NeoForge `21.1.262+` on 1.21.1). Assign distinct keybinds if multiple maps share `M`. See [Antique Atlas captures](docs/validation/antique-atlas.md) and [Atlas/Surveyor test matrix](docs/validation/atlas-surveyor.md).
  > *AI-assistance disclosure:* The Atlas compatibility code, Surveyor station bridge, and their tests were generated with AI assistance (Codex). This independent integration is maintained by MTR Map Overlay; please report compatibility issues to MTR Map Overlay.

- **Unified HUD & Shared Layers Popover:** On Xaero's World Map, localized `Routes`, `Tracks`, and `MTR ▾` controls sit cleanly clear of HowToGo's `Map display` and Create toggles (`top_right` by default, or `left` via the popover or `/mtrmap config hudDock`). JourneyMap adds a native `LAYERS` toolbar button. Both share a floating popover for all 8 layer switches, PIDS theme selection, and HUD dock placement with immediate persistence.
- **Redesigned Vector Landmarks & Zoom Scaling:** Crisp procedural vector geometry renders station roundels, multi-color interchange rings (up to 4 distinct routes; hollow gray rings for empty stations), route-colored chamfered platform stop badges (upgrading to compact numbered/labeled pill badges at close zoom `>=1.50x`), and amber depot diamonds. Overlapping platform markers tuck cleanly beneath parent stations until zoom separates them, never cluttering Xaero waypoints, compasses, or minimaps.
- **Readable Interchanges & Line Styles:** Multiple routes sharing a single track sit side-by-side in parallel color bands instead of overlapping. Light rail renders at 70% width, while high-speed lines feature alternating route-color and white blocks with a continuous border.
- **World-Scaled Whole-Network Live Trains:** When installed on both client and server, the map streams real-time train positions across the entire dimension (~4 Hz) and keeps full multi-car consists aligned along track headings at every zoom level. Hovering over a train displays its vehicle model, route, destination, and consist length; a dark bottom-left status pill (`MTR  All trains: N`) offers a three-line diagnostic tooltip.
- **Interactive Station PIDS Boards:** Click any station or platform to pin its info card, then click **Expand** to view live upcoming departures by destination, line, and platform with colored route swatches, normalized `||`/`|` names, adaptive columns, `Terminating`/`Scheduled` labels, static terminus fallback, `…` truncation, and a compact 3px scrollbar. Switch between **British** (black/amber) and **European** (airport-style) themes in the layers popover or via `/mtrmap config pidsStyle british|european`.
- **Client-Only Fallback:** Works on MTR servers without Overlay using nearby data sent by MTR. Installing the mod on the server unlocks full-dimension snapshots, global live trains, and live station arrivals.

## Screenshots

<table>
  <tr>
    <td width="50%"><img src="docs/assets/screenshots/overview.webp" alt="City-scale network overview with 91 live trains" /><br /><sub><b>City-scale overview</b> — full network and 91 live trains across the dimension</sub></td>
    <td width="50%"><img src="docs/assets/screenshots/routes-and-tracks.webp" alt="Physical rails and parallel route ribbons" /><br /><sub><b>Rails &amp; shared corridors</b> — parallel route bands, high-speed dashed lines, and multi-car consists</sub></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/assets/screenshots/pids-british.webp" alt="Pinned station card with British PIDS" /><br /><sub><b>British PIDS theme</b> — classic black/amber departure board with colored route swatches</sub></td>
    <td width="50%"><img src="docs/assets/screenshots/pids-european.webp" alt="Pinned station card with European PIDS" /><br /><sub><b>European PIDS theme</b> — airport-style board with adaptive columns and status labels</sub></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/assets/screenshots/layers-menu-topright.webp" alt="Unified MTR layers popover" /><br /><sub><b>Unified layers popover</b> — 8 layer toggles, PIDS style, and top-right / left HUD dock</sub></td>
    <td width="50%"><img src="docs/assets/screenshots/platform-details.webp" alt="Close-up numbered platform pills and route card" /><br /><sub><b>Vector platform pills</b> — close-zoom numbered badges and pinned platform arrivals</sub></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/assets/screenshots/antique-atlas-board.webp" alt="Antique Atlas 4 parchment arrival ledger and woodcut train" /><br /><sub><b>Antique Atlas 4 arrival ledger</b> — inked rails, woodcut carriages, and parchment PIDS board</sub></td>
    <td width="50%"><img src="docs/assets/screenshots/antique-atlas-layers.webp" alt="Antique Atlas 4 left red railway bookmark and layer menu" /><br /><sub><b>Antique Atlas 4 layers</b> — red railway bookmark in the left column controlling overlay layers</sub></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/assets/screenshots/embers-atlas-board.webp" alt="Ember’s Atlas fullscreen overlay and station board" /><br /><sub><b>Ember’s Atlas</b> — fullscreen overlay with shared MTR controls and live station arrivals</sub></td>
    <td width="50%"><img src="docs/assets/screenshots/surveyor-hoofprint.webp" alt="Surveyor station pin hover in Hoofprint" /><br /><sub><b>Surveyor station pins</b> — hover a station pin in Hoofprint to view its name</sub></td>
  </tr>
</table>

## What's new in v1.7.0

- **Ember’s Atlas (#34)** — full MTR overlay, moving trains, station boards, and shared `Routes` / `Tracks` / `MTR ▾` controls on Minecraft `1.20.1` and `1.21.1`.
- **Antique Atlas 4** — manuscript skin featuring inked rails with track-phased hatching, stamped station marks, woodcut carriages, folded paper tooltips, parchment station arrival ledger, and a left red railway bookmark on `1.20.1` and `1.21.1`.
- **Surveyor (#35)** — publishes station landmarks (station pins only) to Surveyor frontends such as Hoofprint while preserving existing station providers.
- **Xaero & JourneyMap** — keep their existing controls, styles, and all `v1.6.1` features across all 8 JARs (`1.20.1`, `1.20.4`, `1.21.1`, `1.21.4`).

[Read the full v1.7.0 release notes →](docs/releases/v1.7.0.md) &ensp; [Antique Atlas screenshots](docs/validation/antique-atlas.md) &ensp; [Atlas & Surveyor validation](docs/validation/atlas-surveyor.md)

## Built-in navigation on 1.21.1 and 1.21.4

This branch adds navigation to the NeoForge and Fabric builds. For testing, use an artifact from the pull request. Published 1.7.0 binaries predate this integration. Remove the separate `mtrnav` JAR before launching. Keep `mtrnav-client.properties`, `mtrnav.properties`, the personal and world walking libraries and [offline terrain](docs/navigation-terrain.md) in place.

Press **N**, use `/mtrmap navigation` or `/mtrnav`, or open navigation from the map layers menu. The last supported map you used takes priority. Without a supported map, the planner uses Nav’s existing terrain view. Choose stations on the map or search by name. Select a journey for a preview, open its timeline and start guidance. Drag the title bar to move the panel, even when collapsed. Switching tabs keeps it in place until you close it. Collapse the panel with **−** to see more of the map. Close the map to follow the HUD.

The five tabs cover routes, departures, the active journey, walking links and HUD settings. Set a departure alert 1–60 minutes ahead (default 9). An uncertain train identity or stale data pauses alerts. Server installation enables shared walking proposals and operator review. Personal links require consent before server queries can use them. Without the matching server component, available MTR client data supports local queries and manual guidance.

Third-party planners can register alongside the built-in provider. See the [public API guide](docs/api/overlay-api-v1.md). The UI follows Minecraft’s language settings.

## Requirements & Installation

| Minecraft | Loader | Java | MTR Version | Supported map mods |
| :--- | :--- | :--- | :--- | :--- |
| **1.21.4** | NeoForge 21.4.x / Fabric (+ Fabric API) | 21 | `4.1.0-beta.2` | Xaero's World Map / JourneyMap `6.0.0-beta.47+` |
| **1.21.1** | NeoForge 21.1.x / Fabric (+ Fabric API) | 21 | `4.1.0-beta.2` | Xaero's World Map `1.45.0+` / JourneyMap `6.0.8+` / Ember’s Atlas / Antique Atlas 4 |
| **1.20.1** | Forge 47.x / Fabric (+ Fabric API) | 17+ | `>=4.0.5, <4.1` | Xaero's World Map `1.45.0+` / JourneyMap `6.0.6+` / Ember’s Atlas / Antique Atlas 4 |
| **1.20.4** | Forge 49.x / Fabric (+ Fabric API) | 17+ | `>=4.0.5, <4.1` | Xaero's World Map `1.45.0+` / JourneyMap `5.10.0` |

*Notes: Xaero's Minimap is not required; if present, it is only used to clean up legacy `[MTR]` waypoints from older releases. On Forge/NeoForge, **Surveyor** and **Antique Atlas 4** require **Sinytra Connector** and **Forgified Fabric API** (NeoForge `21.1.262+` on `1.21.1`). Assign distinct keys if multiple maps bind `M`.*

1. Download the JAR matching your exact Minecraft version and mod loader from [Releases v1.7.0](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.7.0) and drop it into your client's `mods` folder.
2. Install the matching **MTR** build. A supported map is optional for built-in navigation on 1.21.x. Fabric users must also install **Fabric API**.
3. *(Optional, Recommended)* Install the matching **MTR Map Overlay** JAR on the server to enable full-dimension route snapshots, whole-map live trains, and live station boards. *(Note: Both sides use the `mtrmap` mod ID; remove any legacy `mtrsurveyor` JARs before upgrading.)*
4. Open your fullscreen map. Use `Routes`, `Tracks`, and `MTR ▾` (Xaero or Ember’s Atlas), the left rail bookmark (Antique Atlas 4), `TRACKS` / `ROUTES` / `LAYERS` (JourneyMap), or client commands to customize layers.

## Commands & Configuration

All `/mtrmap` commands register on the **client** and work on any server:

| Command | Description |
| :--- | :--- |
| `/mtrmap syncRoutes` | Request a full-dimension network snapshot from the server. |
| `/mtrmap syncLandmarks` | Refresh JourneyMap landmark overlays. |
| `/mtrmap testMarker` | Place a diagnostic marker at your current position in JourneyMap. |
| `/mtrmap mode station\|platform\|both` | Set landmark display mode when running in client-only fallback mode. |
| `/mtrmap config enabled <true\|false>` | Master toggle for the entire map overlay. |
| `/mtrmap config routeLines <true\|false>` | Show or hide colored route ribbons. |
| `/mtrmap config trackLines <true\|false>` | Show or hide physical rail tracks. |
| `/mtrmap config trainCars <true\|false>` | Show or hide live trains (default: `true`). |
| `/mtrmap config showStations <true\|false>` | Show or hide station icons. |
| `/mtrmap config showPlatforms <true\|false>` | Show or hide platform icons. |
| `/mtrmap config showDepots <true\|false>` | Show or hide depot icons (default: `false`). |
| `/mtrmap config pidsStyle [british\|european]` | Switch or query the station departure board theme (default: `british`). |
| `/mtrmap config hudDock [top_right\|left]` | Switch or query the Xaero controls dock position (default: `top_right`). |

**Configuration Files:**
- **NeoForge / Forge:** Stored in `config/mtrmap.toml` (automatically migrates settings from legacy `mtrsurveyor.toml` on first launch). General toggles (`enabled`, `routeLinesEnabled`, `trackLinesEnabled`, `trainCarsEnabled`, `pidsStyle`, `hudDock`, `networkSync.*`) sit under `[general]`, while `showStationLandmarks`, `showPlatformLandmarks`, `showDepotLandmarks`, `showEmptyStation`, and `showHiddenRoute` sit under `[visibility]`.
- **Fabric:** Stored in `config/mtrmap.properties`.
- Key sync settings include `networkSync.enabled` (default `true`) and `networkSync.refreshIntervalSeconds` (default `300`).

## Technical Notes & Validation

- **Rendering & Caching:** Both map integrations render fixed 2D layers from bottom to top: physical rail backing → colored routes → world-scaled live train cars → vector landmarks → pinned panels and single-winner tooltips. Static rail/route geometry is cached separately from dynamic train poses with viewport prefetching (see [planar cache validation](docs/validation/planar-cache.md)).
- **Network Protocol:** Full-map train sync uses compact 24-byte per-car coordinate frames relative to a shared train origin, avoiding repeated string metadata (see [global train validation](docs/validation/global-trains.md)). In singleplayer, Xaero keeps the integrated server unpaused while the live train layer is active so train movement continues updating.
- **Compatibility & Validation:** Includes the Forge 1.20.4 singleplayer loading fix and Forge 1.20.1 connections to servers without Overlay. If Forge 1.20.1 launcher quick-play times out, join through the normal multiplayer server list. See the [v1.6.1 release notes](docs/releases/v1.6.1.md) and [1.6.0 runtime record](docs/validation/release-1.6.0.md).

## Building from Source

Requires a **Java 21** toolchain. The `main` branch targets **Minecraft 1.21.1** and **1.21.4**; for `1.20.1` and `1.20.4` builds, switch to the [`compat/mtr-4.0-mc-1.20`](https://github.com/teamCreating/MTR-Map-Overlay/tree/compat/mtr-4.0-mc-1.20) branch.

| Target | Windows | macOS / Linux | Output Artifact |
| :--- | :--- | :--- | :--- |
| **NeoForge 1.21.1** | `.\gradlew.bat build` | `./gradlew build` | `build/libs/CRTools-MTR-Map-Overlay-1.7.0.jar` |
| **Fabric 1.21.1** | `.\fabric\gradlew.bat -p fabric build` | `./fabric/gradlew -p fabric build` | `fabric/build/libs/CRTools-MTR-Map-Overlay-fabric-1.7.0.jar` |
| **NeoForge 1.21.4** | `.\gradlew.bat build -Pminecraft_version=1.21.4` | `./gradlew build -Pminecraft_version=1.21.4` | `build/mc1.21.4/libs/CRTools-MTR-Map-Overlay-mc1.21.4-1.7.0.jar` |
| **Fabric 1.21.4** | `.\fabric\gradlew.bat -p fabric build -Pminecraft_version=1.21.4` | `./fabric/gradlew -p fabric build -Pminecraft_version=1.21.4` | `fabric/build/mc1.21.4/libs/CRTools-MTR-Map-Overlay-fabric-mc1.21.4-1.7.0.jar` |

### Architecture Overview

Shared and NeoForge sources live under [`src/main/java/io/github/teamcreating/mtrmap`](src/main/java/io/github/teamcreating/mtrmap), while [`fabric/`](fabric) provides Fabric-specific entry points and hooks that compile against the shared codebase.

| Package / Directory | Responsibility |
| :--- | :--- |
| [`mapdata/`](src/main/java/io/github/teamcreating/mtrmap/mapdata) | `MapDataCache` manages server snapshots and nearby client fallback data. `TrackSampler` samples rail geometry, `TrackRoutePalette` assigns non-overlapping color bands, and `MapTrack` handles viewport culling bounds. |
| [`network/`](src/main/java/io/github/teamcreating/mtrmap/network) | Handles chunked snapshot transfer (`NetworkSnapshotCodec`, `NetworkChunkAssembler`), background simulator polling (`ServerNetworkCollector`), live train frames, and station PIDS subscriptions. |
| [`extension/`](src/main/java/io/github/teamcreating/mtrmap/extension) | `OverlayUi`, `OverlayHostLayout`, `LandmarkStyle`, `LandmarkRenderer`, `PidsBoardModel`, and `MtrNameFormat` power the shared layers popover, vector landmarks, PIDS boards, and public navigation API. |
| [`integration/xaero/`](src/main/java/io/github/teamcreating/mtrmap/integration/xaero) | `XaeroRouteRenderer` draws tracks, route ribbons, trains, and interactive station cards in Xaero world-map coordinates. |
| [`integration/journeymap/`](src/main/java/io/github/teamcreating/mtrmap/integration/journeymap) | JourneyMap v2 plugin (`JourneyMapToolbar`, `JourneyMapScreenProjection`, `JourneyMapPathManager`, `JourneyMapForegroundRenderer`). |
| [`mixin/`](src/main/java/io/github/teamcreating/mtrmap/mixin) | Accessors for MTR internal data and Xaero world-map render hooks. |
| [`config/`](src/main/java/io/github/teamcreating/mtrmap/config) | Loader-specific config serialization, client command registration, and networking bootstrap. |

## Troubleshooting

- **Only nearby stations or tracks appear:** Hover the dark bottom-left status pill to inspect the diagnostic tooltip (distinguishing full sync, disabled `networkSync.enabled`, and servers without Overlay).
- **Lines do not appear on Xaero's World Map:** Verify Xaero's **World Map** (not just Minimap) is installed, check that `Enable overlay`, `Routes`, and `Tracks` are enabled in the `MTR ▾` popover, and check `latest.log` for `Path layer render hook into Xaero's World Map is active`.
- **No waypoints on the minimap:** By design. All icons are rendered exclusively on the fullscreen map to prevent HUD clutter.
- **Upgrading from `mtrsurveyor`:** Delete the old `mtrsurveyor` JAR from `mods/`. The mod ID and command prefix are now `mtrmap` and `/mtrmap`.
- **Atlas / Surveyor on Forge or NeoForge:** Install **Sinytra Connector** and **Forgified Fabric API** (NeoForge `21.1.262+` on MC `1.21.1`). If multiple map mods share the `M` keybind, assign separate keys in Minecraft Controls.

## Support Development

If MTR Map Overlay makes managing your transit network easier, consider supporting development on Ko-fi or Afdian:

[![ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/Z8C424REOO)
<a href="https://afdian.com/a/benli06"><img src="docs/assets/badges/afdian.svg" alt="Support me on Afdian &ensp; 爱发电" height="30"></a>

## License & Attribution

Licensed under the [MIT License](LICENSE). Original copyright and attribution for AmberFrost's contributions are preserved in `LICENSE` and the Git commit history; subsequent development is maintained by BenLi06.
