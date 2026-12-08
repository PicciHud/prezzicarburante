# Data Sources, Persistence, and Mapping

## Primary Data Source: MIMIT

Italian Ministry of Enterprises and Made in Italy (Ministero delle Imprese e del Made in Italy), Fuel Price Observatory (Osservaprezzi carburanti).

- Official dataset: https://www.mimit.gov.it/it/open-data/elenco-dataset/carburanti-prezzi-praticati-e-anagrafica-degli-impianti
- Based on the status verified in December 2026: IODL 2.0 license, daily updates, dataset described as "experimental", and the field separator used in the Station Registry and Prices files ("alle 8") changed on February 10, 2026. Recheck this information before implementation.

### Initial Assumption: Official CSV Files

The official downloadable data channel is CSV. It is consistent with the project's principles: local radius filtering (coordinates never leave the device), offline usage, and no API request frequency limits. This is an assumption to be confirmed through the checks below, not a final decision.

Design implications:

- **Robust parser**: reads the header and does not assume a fixed separator (which has already changed once) or column order. Test against real data fixtures.
- **"8 AM" data**: the files appear to represent a morning snapshot (to be confirmed through official metadata). Never present them as real-time data.
- **File sizes**: verify current file sizes and their impact on network usage, memory, and battery before deciding on the synchronization strategy.

### API (Team Digitale Schema)

External reference, not a guarantee of support: https://github.com/teamdigitale/api-openapi-samples/blob/master/external-apis/carburanti.mise.gov.it-OssPrezziSearch.yaml.src

Use the API only if all the checks below have positive results, especially regarding the legitimacy of use by third-party apps and search privacy. Do not use internal or undocumented APIs without approval.

## Mandatory Checks Before Integration

1. Official MIMIT information and terms of use (CSV and API), and the IODL 2.0 license text, including required attributions.
2. File names, columns, encoding, separator, and field meanings (official metadata). Actual availability of the price reporting date and the self-service/full-service flag.
3. Actual update frequency and the meaning of timestamps.
4. File sizes and how to consistently retrieve the current version rather than the historical archive.
5. Whether station registry and prices are provided together or in separate files, and how they are linked (station identifier).
6. Whether the API schema endpoints are reachable, match the schema, permit third-party use, and what limits, authentication, or pagination they require.
7. Whether remote geographic searches require sending coordinates to the service (if so, do not use this approach for GPS-based searches without approval).

Do not design the final synchronization strategy until these checks have been completed. Document the supporting evidence here.

## Data Source Isolation

The component communicating with MIMIT must sit behind a data source/repository interface, so the source can be replaced or supplemented without rewriting the application logic.

## Data Model

- **Store prices as integers** (e.g. thousandths of a euro), not as `Double`. Verify the actual decimal precision used by the source.
- Store the following separately whenever available: price reporting date/time, data acquisition date/time, and local last update date/time. If the source does not provide a value, do not replace it with a timestamp representing something else.
- **Fuel type mapping**: the agent must list the actual names found in the data (e.g. gasoil/diesel, premium variants) and propose a mapping table to Petrol, Diesel, LPG, and CNG. The user must approve the table.

## Search by City/Town

The search center for a city/town is derived from the coordinates of the stations in that municipality found in the data, without external geocoding services (otherwise, the search query would leave the device). Decide how to handle duplicate city/town names and municipalities with no stations. Address and postal code searches are excluded from the first version.

Do not invent a geographical center. If the available data does not allow a reference point to be identified for a municipality, the app must display a message asking the user to choose another municipality or use GPS.

## Persistence and Updates

- Each device operates independently. Room stores data for offline browsing. Preferences are stored in DataStore.
- On first launch, retrieve data according to the verified strategy. Then use local data and check whether the source has newer data before replacing it.
- **Safe replacement**: download data to a temporary area, validate it, and then replace the existing data within a transaction. Partial responses, errors, or timeouts must not delete or replace local data. Remove or deactivate stations only after a complete and verifiable update.
- Retry with backoff, handling of rate limits and incomplete responses, duplicate or invalid data, compatible and incompatible schema changes (if the format is unexpected, retain previous data and notify the user).
- WorkManager for daily downloads: it does not guarantee an exact execution time, so do not promise punctual updates. Manual refresh must always be available.

## Mapping

- MapLibre Native for Android, OpenStreetMap geographic data, with OpenStreetMap attribution always visible.
- OpenFreeMap as the first provider to consider, **subject to evaluation before adoption**: coverage, availability, limits, terms of use, and privacy policy.
- Tile, style, and font requests reveal the displayed area to the provider. Document this (including in Settings) and do not claim that no location information is communicated.
- The provider must be replaceable without changing the application logic.