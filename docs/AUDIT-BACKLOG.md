# Technical backlog for 1.1.2

The 27 December 2026 audit covered revision `1106b46`. IDs 01–10 are local to this review. Priorities are recommendations. [M-013](../ROADMAP.md#maintenance-and-security) remains separate.

| ID | Priority | Finding and evidence | Proposed change and acceptance check |
| --- | --- | --- | --- |
| 01 | P1 | [Province selection](../app/src/main/java/com/dado/prezzicarburante/data/nearby/NearbyAreaSelector.kt#L156) can exclude points accepted by the final distance filter. Reproduced numerically at the Milan provincial boundary. | Make the area selection conservative. At every supported radius, verify that each in-range test point belongs to a requested area. |
| 02 | P2 | [Consent settings](../app/src/main/java/com/dado/prezzicarburante/feature/map/MapInformation.kt#L25) hide revocation after a failed read followed by a failed attempt to remember consent. | Keep revocation available. Simulate both failures and verify that removal can be retried without granting access. |
| 03 | P2 | [Nearby results](../app/src/main/java/com/dado/prezzicarburante/feature/search/NearbySearchViewModel.kt#L42) can sort by distance during composition. UI impact is unmeasured. | Prepare and reuse the order off the main thread. Switch sort repeatedly and verify ties, selection and unchanged request count. |
| 04 | P2 | [Marker lookup](../app/src/main/java/com/dado/prezzicarburante/feature/map/MapPriceMarkers.kt#L27) scans the station list for each newly composed chooser row. | Index stations once per result set. Test dense groups and keep rejecting duplicate IDs and mismatched markers. |
| 05 | P2 | [Fill-up estimates](../app/src/main/java/com/dado/prezzicarburante/feature/search/StationDetailDialog.kt#L179) repeat decimal calculations during composition. Frame cost is unmeasured. | Reuse calculations for unchanged inputs. Check both lists and simulations for rounding, ties and changes in quantity or minimum price. |
| 06 | P2 | [Map reload](../app/src/main/java/com/dado/prezzicarburante/feature/map/MapPreview.kt#L65) stays disabled if network monitoring cannot start. | Handle unavailable monitoring explicitly. Simulate registration failure and verify recovery on a validated connection without losing camera or selection. |
| 07 | P2 | The [release workflow](../.github/workflows/release.yml#L32) rejects duplicate tags but does not compare the version code with the highest published code. | Reject equal or lower codes before signing. Test older unused versions, duplicates and valid increases offline. |
| 08 | P3 | The [map overlay](../app/src/main/java/com/dado/prezzicarburante/feature/map/MapPriceOverlay.kt#L371) scans all markers during camera motion. Visible slowdown is unconfirmed. | Measure dense maps first. If needed, narrow the visible set and verify label priority and tap targets. |
| 09 | P3 | [Directions](../app/src/main/java/com/dado/prezzicarburante/feature/search/StationDetailDialog.kt#L398) handle a missing app but may fail if Android denies the launch. Not reproduced. | Handle SecurityException and verify that a denied launch displays the existing fallback message. |
| 10 | P3 | The [map sheet](../app/src/main/java/com/dado/prezzicarburante/feature/map/MapStationSheet.kt#L197) snaps back after a short drag. | Animate the return. Check interrupted drags, dismissal above the threshold and independent content scrolling. |

First group — **03, 04, 05, 08**. Compare both result lists and dense maps. After the first group is merged and pushed, proceed with **02, 06, 07**. Items **01, 09, 10** remain unselected.
