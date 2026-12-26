# Antique Atlas 4 railway overlay

Tested on Windows 10 on 2026-12-26 (UTC+08:00). The two source revisions are `f84ea3a` (1.21) and `d12064f` (1.20). [Test results and checksums](antique-atlas/results.json) identify the development JARs. Their version string remains 1.6.1.

## What changed

Open the book in normal viewing mode. The red rail bookmark follows the editable pins in the left column. It opens the existing layer settings. In a full column, the tab moves clear of the scroll arrows. Station notes, route and train tooltips, the live board, chooser and status strip use paper surfaces and Minecraft's localized type. The rail hatching is phased by track distance, so panning keeps the ties anchored. At overview zoom, ties disappear. Station selection and carriage picking retain the same underlying data.

![Station hover on Fabric 1.20.1](antique-atlas/atlas-hover.png)

![Arrival board on Fabric 1.20.1](antique-atlas/atlas-board.png)

![Left-hand bookmark and layer controls](antique-atlas/atlas-layers.png)

[Chinese hover](antique-atlas/hover-zh.png) · [Chinese station board](antique-atlas/board-zh.png) · [Chinese layers](antique-atlas/layers-zh.png)

These are native 1280 × 780 screenshots with GUI scale 2. For the illustrated test, a disposable copy of the MTR fixture supplied the network. Minecraft generated the terrain in the new world, and Surveyor mapped the explored area. The three other bookmarks came from the in-game marker tool. No terrain, labels or trains were added to the captures.

On Forge 1.20.1 the flat-world fixture also supplied [a train tooltip](antique-atlas/hover-car.png) and [the shared Express and Local line tooltip](antique-atlas/hover-line.png). [NeoForge 1.21.1 with navigation enabled](antique-atlas/neo-board.png) uses the bilingual station fixture.

## Regression coverage

| Client | Maps checked | Result |
| --- | --- | --- |
| Fabric 0.16.14 and Forge 47.4.0 on 1.20.1 | Antique Atlas 4, Ember’s Atlas, Xaero, JourneyMap 6 | Passed |
| Fabric 0.16.14 and NeoForge 21.1.268 on 1.21.1 | Same four hosts | Passed |
| Fabric 0.16.14 and Forge 49.2.0 on 1.20.4 | Xaero and JourneyMap 5 without the new hosts | Passed |
| Fabric and NeoForge on 1.21.4 | Build, shared tests and packaged artifacts only | Passed |

The four-host matrix used Antique Atlas 4 3.1.2, Surveyor 1.2.4, Ember’s Atlas 1.2.1, Xaero’s World Map 1.45.0 and JourneyMap 6.0.6 or 6.0.8. See the [integration matrix](atlas-surveyor.md) for matching MTR, Connector and Forgified Fabric API versions. No compatible upstream Atlas versions were tested on 1.20.4 or 1.21.4.

- Checked the Atlas layer menu and zoom, station pinning and dismissal, nonempty live arrivals with advancing clocks, and visible carriages. Some services had incomplete predictions. The board showed the limited-data notice. Long bilingual entries can still truncate to the column width.
- On Fabric 1.20.1 the bookmark moved from GUI y=43 to y=103 after three native pins. The open marker editor exposed zero MTR controls. The four-host run included English and an additional Simplified Chinese check of Antique Atlas.
- Compared the other three maps' 720 × 526 station cards to the earlier Fabric 1.20.1 run at the same station. All differing pixels were in the ETA column. This comparison covered the cards, not the surrounding world.
- On NeoForge 1.21.1, Navigate opened MTR Navigation from Antique Atlas and Ember. The first Fabric 1.21.1 book sample caught stationary trains. A separate run with only Antique Atlas and Surveyor as map hosts confirmed motion by tracking the same carriage across frames.
- Both 1.21 targets passed 123 shared tests. Checks reported 125 tests on both 1.20.1 loaders and 1.20.4 Forge, and 128 on 1.20.4 Fabric. The opt-in world generator stayed disabled. Four language files matched at 113 entries each. The eight JARs passed namespace, metadata, mapping, bytecode and licensing checks.

## Reproduction

Use isolated singleplayer profiles with a serviced railway, default layers and distinct keybindings. Install the matching opt-in QA companion separately. Join the world near the railway. Run `python tools/atlas_runtime_qa.py antique ember xaero journeymap` or pass only the installed hosts. Use `--output` and the JVM property `mtrmap.qa.output` for evidence. The tool toggles routes and tracks twice on Antique Atlas and leaves the client running. Check an editable native pin, an open marker editor, multiple zoom levels and localized labels separately. The tests did not exercise remote multiplayer.
