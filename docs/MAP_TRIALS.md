# Offline basemap trials and first-release decision

The owner closed the offline study after 2D.6 and chose the [online debug map](SPEC.md#map) as the target for the first release. The smallest national map still required 143.79 MB before adding the app and renderer. The owner found the offline experience too heavy, slow and sparse despite the improvement over the custom renderer. The online map still requires [review and approval](NOTES.md#current-handoff). No controlled online versus offline benchmark was performed.

These experiments used separate desktop tools and Android debug apps outside the repository. No prototype code, cartography, phone records or build outputs are distributed here. Sizes use decimal MB, memory uses MiB. The initial goal was a complete APK near 100 MB, with 150 MB considered acceptable for comparison.

## 2A · Data and format

- **2A.1–1d.** The owner verified the MD5 of the [Geofabrik Italy extract](https://download.geofabrik.de/europe/italy.html) dated 1 December 2026. SHA-256 was `59091e03b7860dc0835d589f957e7eaf47111c8589a31fe3941b8d9d5ca9d8ac`. The external inventory compared road profiles, absolute and delta encoding and coordinate precision. Profile C included 13 road classes and 2,668,699 ways, including residential streets.
- **2A.1e–1f.** Simplification, precision, compression and block-size tests favoured six decimal places (E6) and a two-metre tolerance. At that tolerance 16,246,220 of 28,039,498 road points remained. E5 produced 25,832 equal adjacent pairs against 30 at E6.
- **2A.2a–2b and 2A.3.** Compared name and reference dictionaries, locality labels, water, rail and land use. The owner chose all street names, geographically ordered pages of 64 entries and the complete C style after comparing three previews. Built-up areas represent land use. Individual building footprints were absent. Polygon checks retained E7 exceptions. PyOsmium and Shapely stayed in the external environment.
- **2A.4a–4d.** Tested coastline and island masks, coverage, subdivision of large shapes, zoom selection and transitions. The owner confirmed the visual zoom comparison. Retained cells of roughly 5.3 × 7.3 km and a 4 KiB road block target.
- **2A.4e–4f.** The consolidated PCM1 archive measured 97,867,875 bytes. Desktop checks included repeat packing, index and digest checks, malformed inputs, selected reads and cache replay. A 3 MiB least-recently-used cache reduced inflated bytes by 97.55% over 2,352 sampled frames. Larger caches offered no further reduction in that trace.

The derived maps used [© OpenStreetMap contributors](https://www.openstreetmap.org/copyright) data under [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/). Public demo prices came from [MIMIT](https://www.mimit.gov.it/it/open-data/elenco-dataset/carburanti-prezzi-praticati-e-anagrafica-degli-impianti) extracts dated 20 December 2026 under IODL 2.0. They were historical self-service petrol examples.

## 2B and 2C · Custom renderer

| Phase | Check and outcome |
| --- | --- |
| 2B.1–2 | Desktop renderer design and scene preparation assessed geometry, labels, memory, pixel output and replay. |
| 2B.3 | Pan and zoom replay reused 186 of 272 scenes with a 25% margin per side. |
| 2B.4 | At 55 ms per step, asynchronous preparation with two steps of lookahead covered 214 of 272 steps versus 146 without lookahead. The owner retained that setting, the margin and 3 MiB cache for the independent Android trial. |
| 2C.1 | The first Torino guided run recorded 47 late frames out of 52 and 3,364 ms to the first scene. The owner also saw stutter during manual gestures. |
| 2C.2 | Removing prices, text and finally road drawing in successive modes isolated a large improvement in mode D, confirmed by the owner. |
| 2C.3–4 | Tested prerendering roads into a bitmap and then reusable 192-pixel tiles. The owner still found interaction jerky and moved to MapLibre. |

Desktop scene reuse and cache results measure work avoided. They cannot establish Android frame rates.

## 2D.1–3 · MapLibre offline

The feasibility review covered native library size, glyph coverage and sampled road tiles. The first national road-only estimate was 124.14 MB. The Torino proof used 179 precomputed vector tiles (MVT) in a 2,442,094-byte PMTiles archive. It checked geometry, boundary crossings and route coverage. The independent Android app used local resources with network access disabled. The owner found the airplane-mode trial much smoother. The owner retained disabled rotation for comparison.

In 2D.3 both sources used the same MapLibre custom vector source interface. Desktop Python conversion reproduced ten reference tiles byte for byte. The independent Android converter failed one of ten fixed tiles in each order and recorded eight source errors per two-run session. The underlying exception was not identified. Median production time in the fixed test was 118.87–119.66 ms for successful dynamic conversions and 1.21–1.28 ms for precomputed tiles. In the full map mode, the latter settled in 73–140 ms. The dynamic version had no full callback in the 500 ms recovery window. This led to national measurements with precomputed tiles.

## 2D.4–5 · National archives

The baseline used zooms 7–13, vector overzoom through 16, extent 8,192, a 128-unit buffer, gzip and deduplication. All 48,903 addresses were checked. The base geometry audit found 774,601 valid encoded polygons. At the 179 Torino reference addresses the road and place layers matched exactly and the surface comparison found no area difference inside the tile cores. The experimental style lacked a lagoon fill rule even though the archive contained lagoon data.

A separate z13 footprint overlay measured 279,469,195 bytes for 24,519 tiles. One multipolygon relation failed assembly and five compressed tiles exceeded the prototype reader limit. The two archives together measured 449,380,762 bytes. The owner excluded the overlay from the first release.

The letters below describe cumulative encoding experiments within profile C. Each row represents a full national archive.

| Variant | Change | Measured archive bytes |
| --- | --- | ---: |
| Original | Complete C | 169,911,567 |
| A | Omit road text attributes below their style thresholds, keeping all at z13 | 165,266,965 |
| B | Group unlabelled paths by road class | 155,660,555 |
| C | Simplify unlabelled roads through z12 | 150,608,952 |
| D | Also simplify selected water rings through z12 | 148,904,366 |
| E | Also group z13 paths with matching class, name and reference | 143,792,790 |

The initial z8 boundary check caught a shift. Protecting neighbouring vertices fixed the tested crossings. Address, digest, path and modified polygon checks passed after correction. The tests did not prove complete topology equivalence. Grouping could affect text placement, so the owner compared B and E with the original on the phone.

The four native libraries totalled 41,825,028 bytes. A desktop DEFLATE round trip reduced them to 14,920,179 bytes. Adding E and the earlier 23,755,918-byte unsigned app gives **209.37 MB** with stored libraries or **182.47 MB** with compressed libraries. Both are arithmetic estimates excluding changes in code, resources, alignment and signing. No compressed-library Android install or offline release build was tested. The proposed 2D.7 experiment was cancelled.

## 2D.6 · Device comparison

The owner reported successful prototype builds and APK checks. The combined debug APK measured 525,033,219 bytes and contained all three archives. Desktop checks covered 5,005 simulated centre positions per variant. On one phone, two process launches per variant each included a first and warm run. The order was original, B, E and then E, B, original. Each route covered Torino, Venezia, Roma, Cortina d’Ampezzo and Genova with the same 56 style layers. The phone was in airplane mode with Wi-Fi off. The prior network settings were restored.

| Metric | Original | B | E |
| --- | ---: | ---: | ---: |
| First complete map, ms | 1,936–2,100 | 1,988–2,031 | 1,775–1,870 |
| Median end-of-run PSS, MiB | 183.55 | 177.40 | 166.45 |
| Late window frames | 54 / 6,569 | 51 / 6,572 | 65 / 6,542 |
| Partial renderer callbacks | 44.82% | 41.23% | 32.66% |
| Median of per-stop p95 intervals, ms | 21.955 | 21.750 | 21.665 |
| Gaps over 33.3 ms | 77 | 67 | 94 |
| Median time to full callback after movement, ms | 82 | 76.5 | 66 |

No dropped measurement samples, blocked HTTP attempts or reported source, tile, glyph or style errors occurred. The owner saw no meaningful visual difference **among these three offline variants**. E used less memory and had fewer partial callbacks, but more long gaps and late frames. Renderer callbacks do not establish physical display timing. These measurements do not predict performance on other devices or establish parity with the online map.
