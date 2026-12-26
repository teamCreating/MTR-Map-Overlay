# Atlas and Surveyor acceptance · Minecraft 1.20

Windows 10, 2026-12-26 (UTC+08:00). Production code at `99b0d1b` on `feat/atlas-surveyor-mc120`. Tests used copies of Overlay153Test with MTR 4.0.5, three stations, three routes and six tracks. The development build retains version 1.6.1. [Measurements and SHA-256 values](atlas-surveyor/results.json) distinguish these binaries from the published release.

| Minecraft | Loader | Real client results |
| --- | --- | --- |
| 1.20.1 | Fabric Loader 0.16.14, Fabric API 0.92.6 | Ember’s Atlas, Antique Atlas 4, Xaero’s World Map and JourneyMap |
| 1.20.1 | Forge 47.4.0, Connector 1.0.0-beta.49, Forgified Fabric API 0.92.6+1.11.15 | Same four maps |
| 1.20.4 | Fabric Loader 0.16.14 and Forge 49.2.0 | Xaero and JourneyMap 5.10.0 without either Atlas or Surveyor |

The artifact checks reported 119 passing tests for each 1.20.1 target and Forge 1.20.4, and 122 for Fabric 1.20.4. The opt-in save generator was skipped. Metadata, mapping, bytecode, namespace and license checks passed. All four locales contain 113 keys.

Each 1.20.1 profile saved three distinct Surveyor station keys. Fabric also passed both Atlas tests with Xaero and JourneyMap removed. A first Forge-specific test save showed stationary carriages on all four maps during sampling. Running Forge again with a fresh copy of the same world used on Fabric produced multiple positions for each map, with three carriages and advancing board clocks. The cause of the first observation remains unknown. Both 1.20.4 clients completed quick-play, including the Forge combination that had disconnected in older testing.

![Curved routes, carriages and station hover in Ember’s Atlas](atlas-surveyor/ember-open.png)

![Antique Atlas 4 station board](atlas-surveyor/aa-board.png)

## Coverage and reproduction

The two new fullscreen hosts use [Ember’s Atlas 1.2.1](https://modrinth.com/mod/embers-atlas/versions) and [Antique Atlas 4 3.1.2](https://modrinth.com/mod/antique-atlas-4/versions) with [Surveyor 1.2.4](https://modrinth.com/mod/surveyor/versions). The control maps were Xaero’s World Map 1.45.0 and JourneyMap 6.0.6 on 1.20.1 and 5.10.0 on 1.20.4. Upstream version lists did not include 1.20.4 for the new hosts. The Surveyor bridge supplies station pins to other frontends. Full graphical layers require an implemented fullscreen host. Handheld and minimap views, remote servers and dimension switching were outside these client checks.

1. Use a disposable singleplayer save with active rail service. Install the production overlay JAR, matching map mods and the separate opt-in navigation QA companion. Assign distinct map keys. The test profile used English at 1280 × 780 with GUI scale 2.
2. Join the world and position the player near the serviced stations. Run `python tools/atlas_runtime_qa.py ember antique xaero journeymap` with the desired hosts. The script uses the existing loopback QA controller, which must be enabled separately. It leaves the game open. Use `--output` for the state files and set the companion’s `mtrmap.qa.output` to the same directory for screenshots.
3. Check map opening, the Atlas controls and layer popover, zoom, station selection, expansion, live board refresh, dismissal and unpaused trains. The recorded runs used native game input through the QA companion. The initial matrix used the same sequence with a two-second sample. The reusable script waits for an advancing board clock and visible cars.
4. Save and exit. Inspect the Surveyor store under `data/surveyor/landmarks.dat` for distinct station IDs. Confirm that toggling stations affects the overlay’s own keys and preserves unrelated pins.

The board can report `LIMITED` when some services have no prediction. Each recorded case returned live arrivals and an advancing board clock. In the JSON, `maxUniqueCarPositions` counts distinct X/Z positions sampled for the most mobile individual carriage on that screen. A single position in a short window does not establish movement. The clock and carriage data are separate checks.

No third-party mods are included in the build. For Ember’s Atlas, [EML section 8](https://www.tysontheember.dev/modding-license/) requires human authors to review, understand and test AI-generated code and disclose AI use in the README and on public project pages. The README includes the disclosure. Maintainer review and any distribution-page updates remain pending.
