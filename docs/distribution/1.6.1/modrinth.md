# MTR Map Overlay

Your Minecraft Transit Railway network inside **Xaero's World Map** and **JourneyMap**: physical rails, parallel colored routes, world-scaled live trains, crisp vector landmarks, unified layers controls, and native station arrivals.

Explore the latest stable release [**v1.6.1**](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.6.1) (8 JARs covering Minecraft **1.20.1**, **1.20.4**, **1.21.1**, and **1.21.4**).

![MTR Map Overlay v1.6.1 hero screenshot on Xaero's World Map](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/hero.webp)

## See your railway network

- **Physical rails & shared corridors:** Sampled directly from MTR rail geometry. Multiple routes sharing a track run side-by-side in parallel color bands; light rail renders at 70% width and high-speed rail uses alternating route-color/white blocks with a continuous border.
- **World-scaled live trains:** View moving trains throughout the viewed dimension (~4 Hz) with full multi-car consists aligned along track headings at every zoom level. Hover any train for model, route, destination, and car count; hover the dark bottom-left status pill (`MTR · All trains: N`) for live sync diagnostics.
- **Vector landmarks & zoom scaling:** Procedural vector station roundels, multi-color interchange rings (up to 4 routes; hollow gray rings for empty stations), chamfered platform stop badges (upgrading to compact numbered pill badges at `>=1.50x`), and amber depot diamonds render strictly inside the fullscreen map—never cluttering Xaero waypoints, compasses, or minimaps. Overlapping platform markers tuck beneath parent stations until zoom separates them.

![City-scale network overview showing 91 live trains](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/overview.webp)

![Physical rails, parallel route corridors, and multi-car trains](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/routes-and-tracks.webp)

## Unified HUD, layers popover & station PIDS

- **Host-safe map HUD & floating popover:** Xaero's World Map provides localized `Routes`, `Tracks`, and `MTR ▾` buttons (`top_right` default, clear of HowToGo and Create controls, or switchable to `left` via the menu or `/mtrmap config hudDock`). JourneyMap adds a native `LAYERS` toolbar toggle alongside `TRACKS` and `ROUTES`. Both open a shared popover controlling all 8 layer switches, PIDS theme, and dock placement.
- **Interactive arrival boards:** Click any station or platform to pin its info card, then click **Expand** for live MTR/TSC departures sorted by destination, line, and platform—complete with colored route swatches, normalized `||`/`|` names, adaptive columns, `Terminating`/`Scheduled` status labels, static terminus fallback, `…` truncation, and a compact 3px scrollbar.
- **British & European themes:** Switch anytime between classic British black/amber and European airport styling right in the layers popover or via `/mtrmap config pidsStyle british|european`.

![Layers popover docked top-right on Xaero's World Map](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/layers-menu-topright.webp)

![Station card with British amber PIDS arrival board](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/pids-british.webp)

![Station card with European airport-style PIDS arrival board](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/pids-european.webp)

![Close-up numbered platform pills and pinned platform arrival card](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/platform-details.webp)

## Navigation API & languages

- **Availability-aware Navigate:** The station card checks which registered third-party navigation providers can handle the selected station and verifies availability again on click. Overlay provides the map visualizer and public API (`OverlayApi`), while third-party navigation mods supply route planning. See the [Developer API guide](https://github.com/teamCreating/MTR-Map-Overlay/blob/main/docs/api/overlay-api-v1.md).
- **Four interface languages:** Map controls, layers popover, PIDS boards, tooltips, and command feedback follow Minecraft's language across English, Simplified Chinese, Traditional Chinese, and Japanese. Player-defined station and route names stay unchanged.

![Hovering a station and high-speed train consist](https://raw.githubusercontent.com/teamCreating/MTR-Map-Overlay/main/docs/assets/screenshots/station-hover-hsr.webp)

## Compatibility (v1.6.1 · 8 JARs)

| Minecraft | Loader | Java | MTR | Map versions |
| --- | --- | --- | --- | --- |
| **1.21.4** | NeoForge 21.4.x / Fabric + Fabric API | 21 | `4.1.0-beta.2` | Xaero's World Map / JourneyMap `6.0.0-beta.47+` |
| **1.21.1** | NeoForge 21.1.x / Fabric + Fabric API | 21 | `4.1.0-beta.2` | Xaero's World Map `1.45.0+` / JourneyMap `6.0.8+` |
| **1.20.1** | Forge 47.x / Fabric + Fabric API | 17+ | `>=4.0.5, <4.1` (tested `4.0.5`) | Xaero's World Map `1.45.0+` / JourneyMap `6.0.6+` |
| **1.20.4** | Forge 49.x / Fabric + Fabric API | 17+ | `>=4.0.5, <4.1` (tested `4.0.5`) | Xaero's World Map `1.45.0+` / JourneyMap `5.10.0` |

Choose the exact JAR matching your Minecraft version and loader (each filename specifies the tested MTR build). Fabric requires the matching Fabric API. Install Xaero's World Map, JourneyMap, or both.

## Client and server setup

- **Client-only:** Install one matching Overlay JAR, MTR, and a supported fullscreen map mod to view nearby MTR data loaded around your player.
- **Client + Server (Recommended):** Install matching Overlay and MTR on the server as well to unlock full-dimension network snapshots, whole-map live trains, and native station arrival boards. Dedicated servers do not need map mods.
- **Commands:** Use `/mtrmap config hudDock top_right|left`, `/mtrmap config pidsStyle british|european`, `/mtrmap config trainCars true|false`, or the in-game `MTR ▾` / `LAYERS` popover.

## Links and support

[Website and documentation](https://mtrmapoverlay.benli06.site/en/) · [Source and issues](https://github.com/teamCreating/MTR-Map-Overlay) · [v1.6.1 Release notes](https://github.com/teamCreating/MTR-Map-Overlay/releases/tag/v1.6.1)

Support development on [Ko-fi](https://ko-fi.com/Z8C424REOO) or [Afdian](https://afdian.com/a/benli06).

MIT licensed. Original attribution is retained in the project license. Developed independently for Minecraft Transit Railway.
