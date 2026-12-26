# Atlas and Surveyor acceptance · Minecraft 1.21

Windows 10, 2026-12-26 (UTC+08:00). Production code at `1bee7aa` on `feat/atlas-surveyor`. Tests used copies of HowToGoQa-20261111 with MTR 4.1.0-beta.2, four stations, four routes and ten tracks. The development build retains version 1.6.1. [Measurements and SHA-256 values](atlas-surveyor/results.json) distinguish these binaries from the published release.

| Minecraft | Loader | Real client results |
| --- | --- | --- |
| 1.21.1 | Fabric Loader 0.16.14, Fabric API 0.116.17 | Ember’s Atlas, Antique Atlas 4, Xaero’s World Map, JourneyMap and Hoofprint |
| 1.21.1 | NeoForge 21.1.268, Connector 2.0.0-beta.17, Forgified Fabric API 0.116.15+2.3.6 | Both Atlas screens, Xaero and JourneyMap |
| 1.21.4 | NeoForge and Fabric | Build and artifact checks only |

Each 1.21 line passed 117 shared tests with one opt-in save generator skipped. Both loaders passed the metadata, namespace, mapping, bytecode and license checks. All four locales contain 113 keys.

Each standalone Surveyor store held four distinct MTR Map Overlay station keys after saving. On Fabric, Hoofprint 1.3.0 showed [the station name on hover](atlas-surveyor/hoof-175.png). Changing the station layer in Ember’s Atlas [hid](atlas-surveyor/hoof-off.png) and [restored](atlas-surveyor/hoof-on.png) that pin. A second Fabric run omitted Xaero and JourneyMap and included MTR:Surveyor Integration 2.0.0-beta.1. The game kept the four `mtrsurveyor:train_station/` entries without adding `mtrmap:station/` copies. The QA companion now checks the current screen before requesting the optional Xaero projection.

With MTR Navigation 0.1.0-alpha.1 on NeoForge, Navigate opened the provider’s screen with [QA Destination from Ember](atlas-surveyor/ember-mtrnav.png) and [QA Transfer from Antique](atlas-surveyor/aa-mtrnav.png). An additional probe expected a HowToGo chooser and failed. Only `mtrnav:journey` registered in this profile, even with HowToGo 0.2.1 installed. The [generic navigation change](https://github.com/teamCreating/MTR-Map-Overlay/commit/af08a84) leaves registration to providers. No HowToGo handoff was verified.

The tested Forgified Fabric API requires NeoForge 21.1.262 or newer. The initial 21.1.249 profile stopped during dependency checks. With the same add-ons, 21.1.268 reached the world and completed the tests.

![Ember’s Atlas with the station board](atlas-surveyor/ember-board.png)

![Antique Atlas 4 station board](atlas-surveyor/aa-board.png)

## Coverage and reproduction

The two new fullscreen hosts use [Ember’s Atlas 1.2.1](https://modrinth.com/mod/embers-atlas/versions) and [Antique Atlas 4 3.1.2](https://modrinth.com/mod/antique-atlas-4/versions) with [Surveyor 1.2.4](https://modrinth.com/mod/surveyor/versions). The control maps were Xaero’s World Map 1.45.0 and JourneyMap 6.0.8. Upstream version lists did not include 1.21.4 for the new hosts. The Surveyor bridge supplies station pins to other frontends. Full graphical layers require an implemented fullscreen host. Handheld and minimap views, remote servers and dimension switching were outside these client checks.

1. Use a disposable singleplayer save with active rail service. Install the production overlay JAR, matching map mods and the separate opt-in navigation QA companion. Assign distinct map keys. The test profile used English at 1280 × 780 with GUI scale 2.
2. Join the world and position the player near the serviced stations. Run `python tools/atlas_runtime_qa.py ember antique xaero journeymap` with the desired hosts. The script uses the existing loopback QA controller, which must be enabled separately. It leaves the game open. Use `--output` for the state files and set the companion’s `mtrmap.qa.output` to the same directory for screenshots.
3. Check map opening, the Atlas controls and layer popover, zoom, station selection, expansion, live board refresh, dismissal and unpaused trains. The recorded runs used native game input through the QA companion. The initial matrix used the same sequence with a two-second sample. The reusable script waits for an advancing board clock and visible cars.
4. Save and exit. Inspect the Surveyor store under `data/surveyor/landmarks.dat` for distinct station IDs. Confirm that toggling stations affects the overlay’s own keys and preserves unrelated pins.

The board can report `LIMITED` when some services have no prediction. Each recorded case returned live arrivals and an advancing board clock. In the JSON, `maxUniqueCarPositions` counts distinct X/Z positions sampled for the most mobile individual carriage on that screen. A single position in a short window does not establish movement. The clock and carriage data are separate checks.

No third-party mods are included in the build. For Ember’s Atlas, [EML section 8](https://www.tysontheember.dev/modding-license/) requires human authors to review, understand and test AI-generated code and disclose AI use in the README and on public project pages. The README includes the disclosure. Maintainer review and any distribution-page updates remain pending.
