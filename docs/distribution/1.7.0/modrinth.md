# MTR Map Overlay

Your Minecraft Transit Railway network inside **Xaero's World Map**, **JourneyMap**, and—on Minecraft **1.20.1 / 1.21.1**—optional **Ember's Atlas**, **Antique Atlas 4**, and **Surveyor** station pins: physical rails, parallel colored routes, world-scaled live trains, crisp vector landmarks, unified layers controls, and native station arrivals.

Explore the latest stable release [**v1.7.0**](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.7.0) (8 JARs covering Minecraft **1.20.1**, **1.20.4**, **1.21.1**, and **1.21.4**).

![MTR Map Overlay v1.7.0 hero screenshot on Xaero's World Map](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/hero.webp)

## New in v1.7.0: Ember's Atlas, Antique Atlas 4 & Surveyor (MC 1.20.1 / 1.21.1)

- **Ember's Atlas (#34):** Fullscreen MTR tracks, parallel route ribbons, vector landmarks, world-scaled live trains, live station arrival boards, and the shared `Routes` / `Tracks` / `MTR ▾` controls and layers popover.
- **Antique Atlas 4:** Dedicated hand-drawn manuscript skin featuring inked rails with track-phased hatching/ties (hidden at overview zoom), stamped station marks, woodcut carriages, folded paper tooltips, parchment station arrival ledger, and a red railway bookmark in the left column to manage layers. Click a station and choose **Expand** for live arrivals.
- **Surveyor (#35):** Shares station landmarks (**station pins only**, e.g. hovering a station pin in Hoofprint shows its name) with Surveyor-compatible frontends while preserving existing station providers (such as `mtrsurveyor:train_station/`).
- **Forge / NeoForge prerequisite:** Using **Surveyor** and **Antique Atlas 4** on Forge or NeoForge requires **Sinytra Connector** and **Forgified Fabric API** (NeoForge `21.1.262+` on MC `1.21.1`). Assign distinct keybinds if multiple map mods share `M`.

> **AI-assistance disclosure:** The Atlas compatibility code, Surveyor station bridge, and their tests were generated with AI assistance (Codex). This independent integration is maintained by MTR Map Overlay; please report compatibility issues to MTR Map Overlay.

![Antique Atlas 4 parchment arrival ledger and woodcut train](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/antique-atlas-board.webp)

![Antique Atlas 4 left red railway bookmark and layers popover](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/antique-atlas-layers.webp)

![Ember's Atlas fullscreen overlay and station arrival board](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/embers-atlas-board.webp)

![Surveyor station pin hover in Hoofprint](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/surveyor-hoofprint.webp)

## See your railway network

- **Physical rails & shared corridors:** Sampled directly from MTR rail geometry. Multiple routes sharing a track run side-by-side in parallel color bands; light rail renders at 70% width and high-speed rail uses alternating route-color/white blocks with a continuous border.
- **World-scaled live trains:** View moving trains throughout the viewed dimension (~4 Hz) with full multi-car consists aligned along track headings at every zoom level. Hover any train for model, route, destination, and car count; hover the dark bottom-left status pill (`MTR · All trains: N`) for live sync diagnostics.
- **Vector landmarks & zoom scaling:** Procedural vector station roundels, multi-color interchange rings (up to 4 routes; hollow gray rings for empty stations), chamfered platform stop badges (upgrading to compact numbered pill badges at `>=1.50x`), and amber depot diamonds render strictly inside the fullscreen map—never cluttering Xaero waypoints, compasses, or minimaps. Overlapping platform markers tuck beneath parent stations until zoom separates them.

![City-scale network overview showing 91 live trains](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/overview.webp)

![Physical rails, parallel route corridors, and multi-car trains](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/routes-and-tracks.webp)

## Unified HUD, layers popover & station PIDS

- **Host-safe map HUD & floating popover:** Xaero's World Map and Ember's Atlas provide localized `Routes`, `Tracks`, and `MTR ▾` buttons (`top_right` default on Xaero, clear of HowToGo and Create controls, or switchable to `left` via the menu or `/mtrmap config hudDock`). JourneyMap adds a native `LAYERS` toolbar toggle alongside `TRACKS` and `ROUTES`. Antique Atlas 4 puts layer controls on a red railway bookmark in the left column. All share the same 8 layer switches, PIDS theme, and dock placement persistence.
- **Interactive arrival boards:** Click any station or platform to pin its info card, then click **Expand** for live MTR/TSC departures sorted by destination, line, and platform—complete with colored route swatches, normalized `||`/`|` names, adaptive columns, `Terminating`/`Scheduled` status labels, static terminus fallback, `…` truncation, and a compact 3px scrollbar.
- **British & European themes (plus Antique Atlas parchment):** Switch anytime between classic British black/amber and European airport styling right in the layers popover or via `/mtrmap config pidsStyle british|european`.

![Layers popover docked top-right on Xaero's World Map](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/layers-menu-topright.webp)

![Station card with British amber PIDS arrival board](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/pids-british.webp)

![Station card with European airport-style PIDS arrival board](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/pids-european.webp)

![Close-up numbered platform pills and pinned platform arrival card](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/platform-details.webp)

## Navigation API & languages

- **Availability-aware Navigate:** The station card checks which registered third-party navigation providers can handle the selected station and verifies availability again on click. Overlay provides the map visualizer and public API (`OverlayApi`), while third-party navigation mods supply route planning. See the [Developer API guide](https://github.com/teamCreating/MTR-Map-Overlay/blob/main/docs/api/overlay-api-v1.md).
- **Four interface languages:** Map controls, layers popover, PIDS boards, tooltips, and command feedback follow Minecraft's language across English, Simplified Chinese, Traditional Chinese, and Japanese. Player-defined station and route names stay unchanged.

![Hovering a station and high-speed train consist](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/station-hover-hsr.webp)

## Compatibility (v1.7.0 · 8 JARs)

| Minecraft | Loader | Java | MTR | Map versions |
| --- | --- | --- | --- | --- |
| **1.21.4** | NeoForge 21.4.x / Fabric + Fabric API | 21 | `4.1.0-beta.2` | Xaero's World Map / JourneyMap `6.0.0-beta.47+` |
| **1.21.1** | NeoForge 21.1.x (`21.1.262+` for Forgified Fabric API) / Fabric + Fabric API | 21 | `4.1.0-beta.2` | Xaero's World Map `1.45.0+` / JourneyMap `6.0.8+` / **Ember's Atlas** `1.2.1` / **Antique Atlas 4** `3.1.2` + **Surveyor** `1.2.4` |
| **1.20.1** | Forge 47.x / Fabric + Fabric API | 17+ | `>=4.0.5, <4.1` (tested `4.0.5`) | Xaero's World Map `1.45.0+` / JourneyMap `6.0.6+` / **Ember's Atlas** / **Antique Atlas 4** + **Surveyor** |
| **1.20.4** | Forge 49.x / Fabric + Fabric API | 17+ | `>=4.0.5, <4.1` (tested `4.0.5`) | Xaero's World Map `1.45.0+` / JourneyMap `5.10.0` |

Choose the exact JAR matching your Minecraft version and loader (each filename specifies the tested MTR build). Fabric requires the matching Fabric API. Install Xaero's World Map, JourneyMap, Ember's Atlas, Antique Atlas 4, or any combination—on Forge/NeoForge, Surveyor and Antique Atlas 4 require **Sinytra Connector** and **Forgified Fabric API**.

## Client and server setup

- **Client-only:** Install one matching Overlay JAR, MTR, and a supported fullscreen map mod to view nearby MTR data loaded around your player.
- **Client + Server (Recommended):** Install matching Overlay and MTR on the server as well to unlock full-dimension network snapshots, whole-map live trains, and native station arrival boards. Dedicated servers do not need map mods.
- **Commands:** Use `/mtrmap config hudDock top_right|left`, `/mtrmap config pidsStyle british|european`, `/mtrmap config trainCars true|false`, or the in-game `MTR ▾` / `LAYERS` / Antique Atlas bookmark popover.

## Links and support

[Website and documentation](https://mtrmapoverlay.benli06.site/en/) · [Source and issues](https://github.com/teamCreating/MTR-Map-Overlay) · [v1.7.0 Release notes](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.7.0)

Support development on [Ko-fi](https://ko-fi.com/Z8C424REOO) or [Afdian](https://afdian.com/a/benli06).

MIT licensed. Original attribution is retained in the project license. Developed independently for Minecraft Transit Railway.
