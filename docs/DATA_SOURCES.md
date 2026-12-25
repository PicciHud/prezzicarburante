# Data Sources, Persistence, and Mapping

## Station brand logos

The result lists, shared station detail, debug map station card, chooser and selected price label resolve the optional MIMIT `brand` from live or restored rows using [StationBrandLogo.kt](../app/src/main/java/com/dado/prezzicarburante/feature/search/StationBrandLogo.kt). Match the entire trimmed value case-insensitively. Never infer a brand from the operator, name or address. Unmapped values use the local pump. No logo requests or new stored fields are needed.

The owner approved these Wikimedia Commons files for identification. Except for Costantin, the linked description revisions classify the artwork as public domain based on simple shapes or lettering. The [bundled notices](../app/src/main/assets/station-logos.txt) record sources, credits and conversions. Trademark rights remain separate. Use the marks only to identify stations, without implying endorsement. The MIMIT data licence covers a different source.

| Brand values | Commons file and page revision | Credited author | Source file SHA-256 |
| --- | --- | --- | --- |
| Api-Ip, IP | [IP_Logo.svg](https://commons.wikimedia.org/w/index.php?title=File:IP_Logo.svg&oldid=1189254738) | Anonima Petroli Italiana S.p.A. | `504d9abdf0a97b83eccb92b75c79b042a4b2f71f17b04db25ecec4d04fe510de` |
| Q8 | [Q8_logo.svg](https://commons.wikimedia.org/w/index.php?title=File:Q8_logo.svg&oldid=1120251842) | Kuwait Petroleum International | `9ad536a54d1469a17cb06cab0a4583d69182e8b3009690185055e7c38cc0b7d7` |
| Esso | [Esso_textlogo.svg](https://commons.wikimedia.org/w/index.php?title=File:Esso_textlogo.svg&oldid=1142159314) | ExxonMobil | `980c40440046cdaa32707a70a3129dfa9fb96dd3061798c8801edc386281f286` |
| Tamoil | [Tamoil.svg](https://commons.wikimedia.org/w/index.php?title=File:Tamoil.svg&oldid=849150906) | Unknown | `c8a4fb71543ae02573c64319bc6a53f2cd15b7b49bd17ea7d2388fdb4731e6e8` |
| Agip Eni, AgipEni, Eni | [Eni_wordmark.svg](https://commons.wikimedia.org/w/index.php?title=File:Eni_wordmark.svg&oldid=1235107881) | Eni S.p.A. | `657c0179ae046bb90848f30b5aff9cbe78386170d10b49c37f613e6630feda4b` |
| Giap | [Giap_logo.png](https://commons.wikimedia.org/w/index.php?title=File:Giap_logo.png&oldid=1272929945) | Giap – Gestione impianti autonomi petroli S.r.l. | `275be6aad1a73d423e760170ba1b54207d4603c7cf43ce82758d312894314844` |
| Vega | [Logo_VEGA_Carburanti.png](https://commons.wikimedia.org/w/index.php?title=File:Logo_VEGA_Carburanti.png&oldid=1211205899) | VEGA S.r.l. | `732f1e06219728ba7010ba83008226678fc268c10643e880c3cb2f6da75baf92` |
| Costantin | [Logo_Costantin.svg](https://commons.wikimedia.org/w/index.php?title=File:Logo_Costantin.svg&oldid=679167639) | Cosbormeca | `967066288609d26a1059f547e5e478575877a5d1b8fd7065cab9c832dfeba4ec` |

The owner approved Costantin after reviewing the provenance uncertainty. Commons credits Cosbormeca as the author of an original work. The uploader’s authority to license the company logo has not been independently confirmed. Preserve the [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) notice for the vector and credit the source and conversion separately from the app code.

Settings uses [localised credit resources](../app/src/main/res/values/station_logo_credits.xml) and the shared station tiles. Keep the names, author credits, changes, terms and pinned URLs in sync with the bundled notice and [credit rows](../app/src/main/java/com/dado/prezzicarburante/feature/settings/StationLogoCredits.kt). Expanding the section makes no requests. Only an explicit link tap invokes the external URI handler.

For manual updates, review the file history, terms and brand mapping before changing a pin. Compare the original file bytes with the hashes above. IP embeds a 241 × 295 PNG. Decode the image data URI directly into `drawable-nodpi/ic_brand_ip.png`. For Q8, Esso and Tamoil, preserve the SVG viewport, aspect ratio, path order and fill colours in Android vectors. Convert Tamoil's ellipse to two arcs and close the filled point lists. Compare the output against the originals at list size. For Eni, use only the Commons wordmark. Keep the path translation and apply the gradient transform to its endpoints. Both Compose and Canvas use the same fixed anthracite background. The Eni media kit is excluded. Crop Giap to 112 × 112 pixels at (4, 4) without resampling to isolate the left emblem. Keep the Vega PNG byte-for-byte. Preserve both Costantin paths and the even-odd fill, replacing the uniform gradient with its single colour.

## Primary Data Source: MIMIT

Italian Ministry of Enterprises and Made in Italy (Ministero delle Imprese e del Made in Italy), Fuel Price Observatory (Osservaprezzi carburanti).

The project owner selected the [Osservaprezzi portal service](https://carburanti.mise.gov.it/ospzApi/registry/servicearea/15350) (`ospzApi`) as the primary source for the first version. The app uses municipality search and station detail by ID. Both work without sending device coordinates. Province and region searches also returned stations across municipal boundaries in the [nearby search check](#nearby-search-check-on-9-december-2026). Radius filtering remains local. For nearby search in Sardinia, the owner approved [regional retrieval](#approved-sardinia-coverage-policy).

The verification below records the observed responses, privacy implications and outstanding questions about automated reuse, quotas and completeness. The historical Team Digitale schema describes an earlier service. The CSV findings are retained as a comparison with the published daily snapshot.

## Mandatory Checks Before Integration

1. Official MIMIT information and terms of use (CSV and API), and the IODL 2.0 license text, including required attributions.
2. File names, columns, encoding, separator, and field meanings (official metadata). Actual availability of the price reporting date and the self-service/full-service flag.
3. Actual update frequency and the meaning of timestamps.
4. File sizes and how to consistently retrieve the current version rather than the historical archive.
5. Whether station registry and prices are provided together or in separate files, and how they are linked (station identifier).
6. Whether the API schema endpoints are reachable, match the schema, permit third-party use, and what limits, authentication, or pagination they require.
7. Whether remote geographic searches require sending coordinates to the service (if so, do not use this approach for GPS-based searches without approval).

Do not design the final synchronization strategy until these checks have been completed. Document the supporting evidence here.

## Verification on 8 December 2026

The [MIMIT dataset page](https://www.mimit.gov.it/it/open-data/elenco-dataset/carburanti-prezzi-praticati-e-anagrafica-degli-impianti) links the two current files under Download, separately from its historical archive. MIMIT describes a daily experimental publication reflecting information in force at 08:00 on the previous day. Both downloads identified 7 December 2026 on their first line. This check covers one publication. The two HTTP Last-Modified times on 8 December differed by six minutes.

| Current file | Downloaded bytes | Logical data records | SHA-256 |
| --- | ---: | ---: | --- |
| [Station registry](https://www.mimit.gov.it/images/exportCSV/anagrafica_impianti_attivi.csv) | 3,582,433 | 23,972 | `17d4204644d2abdd389ad85ebe79ee8ce194dfa359cf53dda86cb4673cf7a3f8` |
| [Prices](https://www.mimit.gov.it/images/exportCSV/prezzo_alle_8.csv) | 3,941,414 | 92,806 | `dd71856bac0ec48ac2130539ab36e1ac02708e20e287890a61872516b7958cc0` |

Both bodies decoded strictly as UTF-8. Prices contained only ASCII bytes. Both responses used `text/csv` without a charset and provided an ETag and Last-Modified. The extraction date precedes the header. The separator is a vertical bar. The observed headers were:

```text
idImpianto|Gestore|Bandiera|Tipo Impianto|Nome Impianto|Indirizzo|Comune|Provincia|Latitudine|Longitudine
idImpianto|descCarburante|prezzo|isSelf|dtComu
```

The [official field definitions](https://www.mimit.gov.it/images/stories/documenti/Metadati_prezzi_carburanti_20260128.pdf) identify `dtComu` as the operator's reporting time. Every value parsed as day/month/year and hours:minutes:seconds. Values spanned 23 May 2013 to 7 December 2026. A single day's snapshot cannot establish reporting frequency or a stale-price threshold. All prices used a decimal point and three fractional digits. Standard petrol, diesel and LPG are priced in EUR/litre, methane in EUR/kg. The file contained 51,205 self-service records (1) and 41,601 attended records (0). Coordinates are voluntary and may be unverified.

**Integrity findings.** With quote-aware, pipe-delimited CSV reading, 23,856 registry records had the expected ten fields, 112 had eleven and four had twelve. Some names contained unescaped pipes. The first field gave 23,972 distinct station IDs across all records, including malformed ones. Even using all those IDs, 144 prices referred to 32 absent stations, and 2,380 registry IDs had no price. Four correctly shaped records lacked a coordinate. All price records had five fields and distinct station/fuel-label/service-mode keys. These findings require an explicit acceptance policy before import. Dropping malformed rows silently or guessing column boundaries could misidentify stations.

**Candidate mapping from the CSV sample, pending verification against API responses and owner approval.** Preserve the original label on every record. The four exact matches below avoid silently combining standard products with premium, alternative or differently priced fuels.

| Observed label | Proposed visible category | Unit |
| --- | --- | --- |
| Benzina | Petrol | EUR/litre |
| Gasolio | Diesel | EUR/litre |
| GPL | LPG | EUR/litre |
| Metano | CNG | EUR/kg |

The remaining 55 distinct labels in this extraction would be retained outside those four comparisons pending review:

`BCHVO`, `Benzina 100 ottani`, `Benzina 102 Ottani`, `Benzina Energy 98 ottani`, `Benzina Plus 98`, `Benzina Shell V Power`, `Benzina speciale`, `Benzina Speciale 98 Ottani`, `Benzina WR 100`, `Blu Diesel Alpino`, `Blue Diesel`, `Blue Super`, `Diesel HVO`, `Diesel HVO Energy`, `Diesel Shell V Power`, `DieselMax`, `E-DIESEL`, `Excellium Diesel`, `Excellium diesel`, `F-101`, `F101`, `Gasolio Alpino`, `Gasolio Artico`, `Gasolio artico`, `Gasolio Artico Igloo`, `Gasolio Bio HVO`, `Gasolio Ecoplus`, `Gasolio Energy D`, `Gasolio Gelo`, `GASOLIO HVO`, `Gasolio HVO`, `Gasolio Oro Diesel`, `Gasolio Plus`, `Gasolio Premium`, `Gasolio Prestazionale`, `Gasolio speciale`, `GNL`, `GP DIESEL`, `Hi-Q Diesel`, `HiQ Perform B100 Ottani`, `HiQ Perform+`, `HVO`, `HVO eco diesel`, `HVO Energy Diesel`, `HVO Future`, `HVO100`, `HVOlution`, `HVOvolution`, `L-GNC`, `REHVO`, `S-Diesel`, `Supreme Diesel`, `V-Power`, `V-Power Diesel`, `Verde speciale`.

**Reuse.** MIMIT identifies the dataset as IODL 2.0. Credit the dataset and the Ministry by name and include a licence link where possible. Suggested attribution: “Fonte: Ministero delle Imprese e del Made in Italy, Osservaprezzi carburanti — IODL 2.0.” [Licence text (ISPRA copy)](https://www.isprambiente.gov.it/++plone++ispra.gara/iodl2.pdf).

### Published API examples and current portal service

On 8 December 2026, manual HTTPS requests from outside the app used public examples, without credentials, cookies or device coordinates.

| Service and request | Observation |
| --- | --- |
| [Team Digitale sample](https://github.com/teamdigitale/api-openapi-samples/blob/master/external-apis/carburanti.mise.gov.it-OssPrezziSearch.yaml.src), form POST to `/OssPrezziSearch/ricerca/localita` for Latina | HTTP 302 to the portal instead of the specified JSON. The previously checked province lookup also redirected, ending in HTML. The historical schema supports locality in principle, but neither tested route delivered its documented response. |
| Current host, JSON POST to `/ospzApi/search/area` for Arese (MI) | HTTP 200 JSON with three station results, fuel prices and service modes. One result had a station-level `insertDate` of 8 December 2026 at 12:11:55 +01:00, later than the CSV snapshot. Coordinates in the response described the area and stations. |
| [Station lookup by public ID](https://carburanti.mise.gov.it/ospzApi/registry/servicearea/15350) | HTTP 200 JSON with per-fuel prices, service modes, `insertDate` and `validityDate`. For self-service petrol the price was EUR 1.899/litre, with `insertDate` 7 December at 10:03:09 UTC. The CSV had the same price and a reporting time of 4 December at 08:51:17. Timestamp field semantics and maximum publication delay lack a verified API contract. |

The current request formats were located in [third-party examples](https://gist.github.com/ffermi/cb6bfb01656c9d45c4eb54768b5d2699) and checked on the ministry host. A municipality search discloses the selected municipality, and a station lookup discloses its ID. Neither request requires the phone's GPS position. A local list of nearby IDs sent together or in succession could still reveal the area of interest.

The [portal legal notice](https://carburanti.mise.gov.it/documenti/NoteLegali.pdf) describes reuse of site texts under CC BY 3.0 by default. The [open-data publication](https://www.mimit.gov.it/it/open-data/elenco-dataset/carburanti-prezzi-praticati-e-anagrafica-degli-impianti) identifies IODL 2.0 for its datasets. The public materials reviewed did not establish terms for automated third-party use of the current service, a supported OpenAPI specification, request quotas, page sizes, pagination guarantees or a service-level commitment. Neither successful response carried a rate-limit or Retry-After header. Two anonymous requests cannot establish unlimited access or complete coverage. The [ministry contact](https://carburanti.mise.gov.it/ospzSearch/contatti) is the appropriate channel for confirmation before integration.

The municipality form uses the 20 names and portal IDs from the [MIMIT region registry](https://carburanti.mise.gov.it/ospzApi/registry/region), checked on 8 December 2026. Arese queries without a region returned an empty list in this check. The single municipality field now resolves the selected ISTAT code to the registered MIMIT tuple before submission. The search screen uses four standard entries verified against the [portal fuel registry](https://carburanti.mise.gov.it/ospzApi/registry/fuels) and successful municipality queries for Milano on 8 December 2026. The suffix after the fuel ID selects the service mode: `x` includes all modes (default), `1` selects self-service and `0` selects attended service. Local filtering also checks the returned fuel ID and `isSelf` before computing the lowest available price per station. An unspecified service mode appears only with the all-modes filter.

| Fuel | All-modes filter | Response fuelId | Display unit |
| --- | --- | ---: | --- |
| Benzina | `1-x` | 1 | EUR/litre |
| Gasolio | `2-x` | 2 | EUR/litre |
| GPL | `4-x` | 4 | EUR/litre |
| Metano | `3-x` | 3 | EUR/kg |

Selecting or editing fields does not send a request.

### LPG and methane service modes

On 13 December 2026 the [MIMIT daily prices](https://www.mimit.gov.it/images/exportCSV/prezzo_alle_8.csv) were labelled 12 December (SHA-256 `3cec30c9bd1be3738f102bdfb1dfa93028658f747775387277707649b05a0480`). Count distinct numeric station IDs in five-column records with a positive price, exact fuel name and `isSelf` equal to 1 or 0. No registry or location filter was applied.

| Fuel | Self | Attended | Both recorded | Self only |
| --- | ---: | ---: | ---: | ---: |
| GPL | 165 | 4,549 | 108 | 57 |
| Metano | 103 | 1,470 | 71 | 32 |

The counts describe price reports for one day. They do not establish current availability or access conditions. [GNP](https://www.nordpetroli.it/servizi/gpl-card) describes an LPG self-service programme and [Federmetano](https://www.federmetano.it/distributori-metano/distributori-metano-self-service/) lists methane self-service stations.

The owner chose attended service as the editable LPG preset (`4-0`). Self (`4-1`) and both (`4-x`) stay selectable. Settings saves an independent LPG mode for both forms. Request construction, local filtering, Room restoration and retries continue to use the displayed mode. The general DataStore preference stays unchanged.

### Price dates shown by the portal

On 8 December 2026, the portal's “in vigore dal” time for an individual price matched `fuels[].validityDate` to the displayed minute. To reproduce the comparison, use [Per impianto](https://carburanti.mise.gov.it/ospzSearch/nome), search by station name and open the result. Match each row to the station-detail JSON by station ID, fuel, service mode and price. The API timestamps below are UTC. The portal showed Italian local time (UTC+01:00 on these dates) without seconds.

| Station | Fuel and mode | Price | Detail `insertDate` (UTC) | Detail `validityDate` (UTC) | Portal “in vigore dal” (local) |
| --- | --- | --- | --- | --- | --- |
| Muggiano Est, Milano (54710) | Benzina, self | 1.979 EUR/L | 2026-12-05 20:45:00 | 2026-12-05 20:44:59 | 05/12/2026 21:44 |
| Muggiano Est, Milano (54710) | Benzina, attended | 2.269 EUR/L | 2026-12-05 20:45:00 | 2026-12-05 20:44:59 | 05/12/2026 21:44 |
| Iper Station Arese (30892) | Benzina, self | 1.875 EUR/L | 2026-12-07 22:43:14 | 2026-12-07 22:43:14 | 07/12/2026 23:43 |
| Iper Station Arese (30892) | Metano, self | 2.065 EUR/kg | 2026-12-07 06:58:36 | 2026-12-07 06:58:36 | 07/12/2026 07:58 |

At Muggiano Est the two timestamps fell on opposite sides of a minute boundary. For both petrol offers the portal showed 21:44. Formatting the per-offer `insertDate` would give 21:45. The municipality response had a separate station-level `insertDate` of `2026-12-05T21:44:59+01:00`, consistent with the station heading “Ultima comunicazione rilevata” (21:44). [Portal detail](https://carburanti.mise.gov.it/ospzSearch/dettaglio/54710) · [API detail](https://carburanti.mise.gov.it/ospzApi/registry/servicearea/54710)

At Iper Station Arese the station heading showed 23:43 while methane was in force from 07:58. The municipality response included a station-level `insertDate` of `2026-12-07T23:43:14+01:00` and supplied no dates on individual offers. A date shown for a specific price therefore needs the matching offer's validity timestamp. The precise event recorded by the per-offer `insertDate` remains undocumented. [Portal detail](https://carburanti.mise.gov.it/ospzSearch/dettaglio/30892) · [API detail](https://carburanti.mise.gov.it/ospzApi/registry/servicearea/30892)

## Nearby search check on 9 December 2026

The administrative area search can return stations in neighbouring municipalities without receiving a device position. To check this across a boundary, we used Iper Station Arese (ID `30892`) as a public reference point. Its municipality result supplied latitude `45.56176087890731` and longitude `9.053292274475098`. All requests were manual HTTPS requests from outside the app. No phone location was used. [MIMIT station record](https://carburanti.mise.gov.it/ospzApi/registry/servicearea/30892)

**Administrative area.** We sent JSON to `POST /ospzApi/search/area` with `{"region":19,"fuelType":"1-x","priceOrder":"desc"}` (Lombardia, petrol, both service modes). The first four rows below add the indicated province and, where specified, town. Omitted fields were absent from the request. Each response returned HTTP 200, `success: true`, station IDs, petrol prices and station coordinates. We counted distinct IDs and calculated straight-line distances locally from `location.lat` and `location.lng` using the haversine formula with Earth radius 6,371 km. [MIMIT area search](https://carburanti.mise.gov.it/ospzSearch/area)

| Area fields | Station IDs returned | IDs within 5 km of station 30892 |
| --- | ---: | ---: |
| `province=MI`, `town=Arese` | 3 | 3 |
| `province=MI`, `town=Rho` | 15 | 12 |
| `province=VA`, `town=Caronno Pertusella` | 4 | 4 |
| `province=MI`, town omitted | 668 | 34 |
| Province and town omitted (whole region) | 2,759 | 39 |

**Radius control.** The portal client uses `POST /ospzApi/search/zone` for a circle. We repeated the check using only the public station coordinates above in `points: [{lat, lng}]`, with `radius: 5`, `fuelType: "1-x"` and `priceOrder: "desc"`. The 39 distinct IDs returned matched the locally filtered region result exactly. The Arese and Rho queries had disjoint IDs, yet Rho station `27031` was only 2.34 km from the reference point. The Milan province query missed five of the 39, including all four Caronno Pertusella stations in Varese province. Using the phone as the centre of this zone request would disclose its coordinates to MIMIT. [MIMIT zone search](https://carburanti.mise.gov.it/ospzSearch/zona) · [Portal client inspected](https://carburanti.mise.gov.it/ospzSearch/main.ee9a1e3529ef567bca33.js)

**Coverage and privacy limits.** This comparison covers one point, one 5 km circle and one fuel filter. Agreement between two operations of the same service does not establish registry completeness. A 5–50 km circle can cross provincial and regional borders and extend beyond immediately adjacent municipalities. Local filtering needs candidates from every intersecting area, with usable station coordinates and deduplication by station ID. Missing or inaccurate coordinates limit the distance calculation. Selecting areas from the phone position would require an on-device way to identify those areas. Even a request containing only their names or IDs discloses an area of interest.

The single Lombardia response body was 1,561,679 bytes. It contained no total-count or pagination metadata. This sample establishes neither a server-side result limit nor a guarantee that larger searches fit the app's 4 MiB response limit. Quotas, permitted automated reuse and completeness across filters and areas remain unconfirmed. The evidence supports testing local filtering of administrative results. At the time of this check, area selection and incomplete coverage were open questions.

### Proposed on-device province selection

1. **Prepare the boundary data.** Use the detailed ISTAT provincial-level polygons, including metropolitan cities and equivalent units. Generate a versioned offline asset with each unit’s bounding box, polygon parts, holes and parent region. Read the supplied projection metadata before transforming to geographic coordinates. Check each region/province pair against the MIMIT registries, including areas affected by administrative changes. Before packaging, record the source edition, checksum, licence, attribution, generated size and update procedure. [ISTAT administrative boundaries](https://www.istat.it/notizia/confini-delle-unita-amministrative-a-fini-statistici-al-1-gennaio-2018-2/) · [ISTAT territorial codes](https://www.istat.it/classificazione/codici-dei-comuni-delle-province-e-delle-regioni/)
2. **Intersect locally.** Centre a closed disk on the location supplied by Android. Use a conservative bounding box around the disk to shortlist provinces. Include a province if the centre is in its territory or the minimum surface distance from the centre to any of its boundary segments is at most the radius. Check every polygon part and interior ring. This includes islands, enclaves, a province wholly inside the disk and tangencies shared by two areas. The selected provinces identify all parent regions. Validate numerical tolerance and any geometry compression against the detailed source so rounding near the boundary can only add candidates. Distances use the position reported at the granted precision.
3. **Request and filter.** Apply the [approved regional policy for Sardinia](#approved-sardinia-coverage-policy). Elsewhere, the proposal is one area search per selected province using its verified MIMIT region ID, province code and existing fuel, mode and sort fields. Coordinates and radius stay on the device. MIMIT can infer an area of interest from the requested provinces. Merge by MIMIT station ID, validate coordinates, apply fuel and service-mode filters, then include stations at straight-line distance less than or equal to the selected radius. Track missing area mappings, failed or oversized responses, and unusable station locations. Show incomplete coverage when a required area is unavailable. Even when all requests succeed, the service provides no verified completeness guarantee.
4. **Validate before Android integration.** The [offline boundary check](#offline-boundary-check-on-10-december-2026) covers the test points, identifier mapping, asset size and desktop lookup cost. The [Arese comparison](#arese-province-union-on-10-december-2026) checks merged station IDs against a regional control. The [packaged selector](#packaged-offline-selector) uses the validated asset format and Kotlin platform APIs.

**Five-kilometre comparison.** Applying a 5 km circle and a self-service petrol filter locally to the saved 9 December Lombardia response yielded 38 distinct station IDs at the public Arese reference point. Both service modes together gave 39. The comparison site returned HTTP 403, so its list and acquisition time could not be verified.

### Offline boundary check on 10 December 2026

The inputs were the detailed ISTAT boundaries at 1 January 2026 and a snapshot of the MIMIT administrative registries. All intersections ran offline on the development machine. Only public landmarks were used. The ISTAT ZIP SHA-256 was `a9075f8d839dcb2b409099703da7bdd37cc214f8967fa7372b32305875ad046f`. Its provincial and regional projection files specify WGS 84 / UTM zone 32N (EPSG:32632). ISTAT's standard terms are CC BY 4.0 unless otherwise indicated. A distributed derivative should credit ISTAT, identify the edition and conversion, and link the licence. [Detailed ISTAT archive](https://www.istat.it/storage/cartografia/confini_amministrativi/non_generalizzati/2026/Limiti01012026.zip) · [ISTAT legal notice](https://www.istat.it/note-legali/)

**Geometry.** For each centre we projected the original provincial polygons into a WGS 84 azimuthal equidistant projection centred on the landmark. The reference selected every polygon whose distance from the origin was at most the radius, scanning all 110 units. We independently repeated this with the 20 regional polygons to check the selected parent regions. The trial used the decoded asset described below, shortlisted bounding boxes and allowed one extra metre on the provincial distance test for numerical rounding.

| Public centre (latitude, longitude) | Provincial codes at 5 km | Provincial codes at 50 km |
| --- | --- | --- |
| Iper Station Arese (45.56176088, 9.05329227) | MB, MI, VA | BG, CO, CR, LC, LO, MB, MI, NO, PV, VA, VB, VC |
| Piacenza railway bridge over the Po (45°03′43.51″ N, 9°42′24.54″ E) | LO, PC | BG, BS, CR, LO, MI, MN, PC, PR, PV |
| Punta Pezzo lighthouse (38.231090, 15.636527) | ME, RC | ME, RC, VV |

The province and parent-region sets agreed for all five supported radii at each landmark. At 5 km the bridge touched Lombardia and Emilia-Romagna, and the lighthouse reached Sicilia across the Strait from Calabria. At Arese the 50 km disk also reached Piemonte. For a tangency control we used the full-precision reference distance from the Arese station to Varese province (1,770.189 m rounded). Varese was excluded two metres below that distance and included at the distance and two metres above it. All 18 cases matched. This tests geometric selection against the dated ISTAT edition. Price coverage and Android performance require separate checks. [Arese station](https://carburanti.mise.gov.it/ospzApi/registry/servicearea/30892) · [Piacenza bridge](https://it.wikipedia.org/wiki/Ponte_ferroviario_di_Piacenza) · [Punta Pezzo lighthouse catalogue](https://www.sardegnaambiente.it/documenti/23_508_20171219171915.pdf#page=110)

**MIMIT codes.** We matched the 20 ISTAT regions to the portal region IDs by name, then fetched `GET /ospzApi/registry/province?regionId={id}` once per region. We compared the returned `id` with ISTAT `SIGLA` under the matched parent. Of 110 ISTAT pairs and 107 MIMIT pairs, 106 matched. Every discrepancy was in Sardegna (MIMIT region 10). ISTAT alone listed CI (Sulcis Iglesiente), OG (Ogliastra), OT (Gallura Nord-Est Sardegna) and VS (Medio Campidano). MIMIT alone listed SU (Sud Sardegna). CA, NU, OR and SS matched by code, which does not establish identical territories. No substitute provincial mapping has been verified. The [regional follow-up](#sardinia-regional-check-on-10-december-2026) tested the affected areas and the 4 MiB limit. [MIMIT regions](https://carburanti.mise.gov.it/ospzApi/registry/region) · [MIMIT Sardegna province registry](https://carburanti.mise.gov.it/ospzApi/registry/province?regionId=10)

**APK size estimate.** The trial preserved all 1,354,858 provincial vertices, polygon parts and holes. It converted coordinates to integer microdegrees, delta-encoded each ring with signed ZigZag varints, and stored bounding boxes, ISTAT unit IDs, province abbreviations and MIMIT parent region IDs. All 110 features were decoded and checked against the rounded coordinates before the lookup. The payload measured **4,511,827 bytes (4.30 MiB)**. A single-entry ZIP using DEFLATE level 6 measured **3,917,895 bytes (3.74 MiB)**. These figures bound the two measured packaging choices, compressed or stored, before APK-specific overhead. The trial contains geometry for all of Italy, including Sardinia. On the development machine the median of three in-memory lookups per case ranged from 9 to 125 ms, excluding decoding and projection setup. The trial used temporary desktop tools (PyShp, pyproj and Shapely). Actual APK growth, device timings and the production asset format remain to be verified.

### Sardinia regional check on 10 December 2026

Between 19:41:25 and 19:41:28 Italian time, we sent four HTTPS requests from the development machine to `POST /ospzApi/search/area`. Each used `{"region":10,"fuelType":"1-x","priceOrder":"desc"}` with the fuel code in the table substituted for `1-x`. The requests included both service modes and omitted province, town and coordinates. Each returned HTTP 200, UTF-8 JSON and `success: true`. With `Accept-Encoding: identity`, the responses had neither a content encoding nor a declared content length. We counted the actual body bytes with a read bound of 4,194,305 bytes. The app's limit is 4,194,304 bytes per response. [MIMIT area search](https://carburanti.mise.gov.it/ospzSearch/area)

| Fuel filter | Response bytes | Distinct API stations with the selected fuel priced | Daily reference IDs found / eligible |
| --- | ---: | ---: | ---: |
| Benzina `1-x` | 333,658 | 606 | 604 / 604 |
| Gasolio `2-x` | 333,131 | 605 | 603 / 603 |
| GPL `4-x` | 53,371 | 86 | 86 / 86 |
| Metano `3-x` | 71 | 0 | 0 eligible |

**Reference selection.** We joined the MIMIT station and price files labelled 9 December by station ID. We used correctly shaped records in Sardinia's province codes and required a positive price for the exact fuel label in either service mode. All 670 selected registry rows mapped by municipality name to an ISTAT 2026 Sardinian unit. This let us locate the references in the new provinces without relying on MIMIT's older province assignments. We compared distinct IDs and checked for a positive offer with the matching API fuel ID. All returned rows also had numeric coordinates within latitude/longitude range. The daily files and the live portal are separate publications of MIMIT data at different times. [MIMIT daily files and publication schedule](https://www.mimit.gov.it/it/open-data/elenco-dataset/carburanti-prezzi-praticati-e-anagrafica-degli-impianti) · [ISTAT 2026 boundaries and municipality attributes](https://www.istat.it/storage/cartografia/confini_amministrativi/non_generalizzati/2026/Limiti01012026.zip)

| ISTAT unit absent from MIMIT's province list | Petrol IDs found / eligible | Diesel | LPG | Public reference IDs (petrol and diesel / LPG) |
| --- | ---: | ---: | ---: | --- |
| CI · Sulcis Iglesiente | 47 / 47 | 47 / 47 | 6 / 6 | Carbonia 6690 / Musei 37141 |
| OG · Ogliastra | 26 / 26 | 26 / 26 | 2 / 2 | Girasole 4131 for all three |
| OT · Gallura Nord-Est Sardegna | 76 / 76 | 76 / 76 | 14 / 14 | Arzachena 6684 / Olbia 9182 |
| VS · Medio Campidano | 39 / 39 | 39 / 39 | 6 / 6 | Gonnosfanadiga 5766 / Guspini 22856 |

**Methane.** The daily files contained no eligible Sardinian ID for the exact label `Metano` in any of the eight ISTAT units. Elmas station 51354 listed `L-GNC` and `GNL`, which are distinct source products. The empty `3-x` response is consistent with the daily sample. Positive coverage for standard methane remains untested. [Elmas station detail](https://carburanti.mise.gov.it/ospzApi/registry/servicearea/51354)

**Sample limits.** Regional retrieval avoided the provincial code mismatch for all eligible controls. The largest response used 7.96% of the limit, leaving 3,860,646 bytes. Two additional IDs (64173 and 64206) appeared in both the petrol and diesel results. A single comparison cannot establish future response sizes, completeness or permission for automated reuse.

### Approved Sardinia coverage policy

For each nearby search whose disk touches Sardinia, send exactly one area request for Sardinia, even if several Sardinian provinces intersect the disk. Use MIMIT region ID 10 and the selected fuel, omit province and town, and filter by distance on the device. If the regional request fails, returns an invalid response or exceeds 4 MiB (4,194,304 bytes), display “Copertura della Sardegna non disponibile”. Keep any results from other responding areas visible. A valid empty regional response counts as a successful search with zero matches.

### Arese province union on 10 December 2026

Between 19:53:22 and 19:53:27 Italian time, four successive HTTPS requests to `POST /ospzApi/search/area` returned HTTP 200 and `success: true`. All used `{"region":19,"fuelType":"1-x","priceOrder":"desc"}` (petrol, both service modes). For the three provincial requests we added `province` with MI, MB or VA. The Lombardia control omitted this field. The MI and Lombardia responses placed Iper Station Arese (ID 30892) at the same coordinates, 45.56176087890731 N, 9.053292274475098 E. No request included the centre, radius or town. [MIMIT area search](https://carburanti.mise.gov.it/ospzSearch/area)

All rows had valid coordinate ranges and an offer with `fuelId=1`. For each response we collected distinct station IDs at an unrounded haversine distance of at most 5 km from station 30892 (Earth radius 6,371 km). We compared the union of the three provincial sets with the regional set in both directions.

| Scope | Distinct IDs before distance filtering | Distinct IDs within 5 km |
| --- | ---: | ---: |
| MI | 668 | 34 |
| MB | 203 | 0 |
| VA | 235 | 5 |
| Lombardia control | 2,759 | 39 |

Both sets contained exactly the same 39 IDs. The provincial sets had no overlapping IDs within the radius. MB intersected the disk and returned 203 stations in the province, all outside the disk for this filter. The matching IDs are recorded below so the comparison can be audited even if prices or stations change.

- MI: `3555, 6831, 8741, 11685, 11686, 11689, 11699, 11703, 11712, 11975, 12063, 12065, 17687, 23101, 24279, 27031, 27947, 28454, 30892, 35445, 35748, 36375, 36451, 37165, 42136, 49834, 50557, 51333, 53471, 57362, 62694, 63157, 63490, 63980`
- VA: `30797, 39660, 44094, 47237, 60037`

This confirms agreement with the regional control for this centre, radius, fuel filter and acquisition window. Coverage elsewhere and completeness of the underlying service remain unverified.

### Packaged offline selector

The PCB2 reader streams the asset through an 8 KiB buffer. The little-endian unit count, unit metadata, bounding boxes and polygon and ring counts follow PCB1. Each ring starts with the point count. Each unsigned base-128 command encodes the run length in the upper bits and its type in the low bit. Even commands carry longitude and latitude ZigZag deltas in microdegrees from the preceding point, initially (0, 0). Odd commands carry a zero-based earlier ring index in file order and a zero-based starting point index. Copy that point and continue backwards without wrapping. Literal deltas resume at the last point copied.

The encoder uses the latest occurrence of a point in completed rings and emits references for exact reverse matches of at least five points. This edition reuses 437,312 points across 373 runs. During decoding only a temporary list of references to the existing ring arrays is needed. The reader bounds the input to 110 units, 552 rings and 1,354,858 points, with at most 31,304 points per ring. It rejects invalid references, run lengths, open rings, truncated or trailing data. The offline check compares a SHA-256 digest of ring sizes and all ordered coordinate pairs against PCB1, using big-endian signed 32-bit integers. Recheck counts, limits and digests when changing the edition.

**Packaged verification at `3ec1229`.** The PCB2 entry occupied 2,618,740 bytes in the optimized release APK, down from 3,917,757 bytes for PCB1. Independent Python decoding of the signed test copy reconstructed all 4,511,827 bytes of the PCB1 asset at `178a9ae`, including metadata, ring order and all 1,354,858 points. The municipal catalogue and boundary file matched that revision byte for byte. The boundary file remained uncompressed in the APK for positional reads.

The Kotlin component in `data.nearby` loads the bundled province index through `NearbyAreaSelector.load(assets)`. Its `select(latitude, longitude, radiusKm)` entry point accepts 5, 10, 15, 20 or 50 km and returns distinct MIMIT scopes. A province scope carries a region ID and province abbreviation. An intersection with any Sardinian unit yields the single scope (10, null). A disk outside Italian territory returns an empty set. These scopes are inputs to the nearby area search. The selector performs no I/O beyond reading the bundled asset.

The index retains all polygon parts and holes. The selector discards distant bounding boxes, projects the remaining vertices onto the local east/north tangent plane of the WGS84 ellipsoid and checks whether any segment reaches the disk or the centre is inside the territory (even/odd ring crossings). The candidate radius includes a one-metre margin for rounding. This projection can slightly overselect near a tangent. The station filter below applies the selected radius to individual station coordinates.

Using the decoded asset, a desktop PROJ/GEOS check compared tangent-plane selection to the detailed source in a local azimuthal equidistant projection at all five radii for Arese, Piacenza, Punta Pezzo and Elmas. All 20 province sets agreed. Arese at 5 km selected MI, MB and VA. Elmas station 51354 (39.26468829561399 N, 9.07204329352014 E) touched CA, CI, OG, OR and VS at 50 km. The JVM check `:app:checkNearbyAreas` exercises the production Kotlin reader and selector on the shipped asset and expects one Sardinia scope at every radius for Elmas.

**Asset reproduction.** Use the detailed ISTAT ZIP and licence cited in the [boundary check](#offline-boundary-check-on-10-december-2026). From the repository root, run `python3 tools/generate_provinces.py /path/to/Limiti01012026.zip /tmp/provinces.bin` and compare the result with `app/src/main/assets/nearby/provinces.bin` using `cmp`. The generator verifies the archive checksum before reading it. At `8bcd70b`, direct regeneration from the pinned ISTAT ZIP with Python 3.14.11, PyShp 3.1.14 and pyproj 3.8.0 passed both checksum checks and matched the bundled asset byte for byte. The generator checks the PCB2 output against SHA-256 `b2b0f5e88ec419e725a26ffab0aa2c9d093f6f945aacf4362c00977645af3e3d` before writing. The bundled PCB2 file (3,015,943 bytes) was encoded from the reviewed PCB1 data (4,511,827 bytes, SHA-256 `1390b1a4f1c15230ae87a859b79407ec9a293d7f98669128cf3555e99cfe9378`). Attribution ships alongside the asset in `nearby/NOTICE.txt`. A source edition update requires rechecking the MIMIT mapping, geometry cases and checksums.

### Offline nearby station filter

Each search creates one `NearbyStationFilter` with its centre and one of the five supported radii. After each area response has fully decoded, the filter retains only rows with usable coordinates within the unrounded haversine distance limit (Earth radius 6,371 km), including the boundary. An area with no retained rows still counts as successful.

After all requests, the filter merges repeated in-range IDs in response order. It retains the first eligible station and its distance and combines complementary offers by fuel ID and service mode, as for paired municipality searches. The existing fuel and mode filter orders the results by lowest matching price. The result carries the distance in kilometres for later display.

**Arese replay.** With owner approval, on 11 December 2026 at 20:31:56–57 Italian time the development machine acquired three provincial responses from the MIMIT area endpoint with region 19, petrol `1-x` and descending portal price order. The requests contained MI, MB or VA. The station-30892 centre and 5 km radius were applied locally. The earlier Lombardia comparison supplies the independent [expected IDs](#arese-province-union-on-10-december-2026).

| Province | Source rows | Matching unique IDs | SHA-256 of original response bytes |
| --- | ---: | ---: | --- |
| MI | 668 | 34 | `df323debc3ef60abec375c6c0adc733cde4945d275140f3590a04671e9fd45b8` |
| MB | 203 | 0 | `f54e8cd860dafacfe7fa1ecf8e59f8fd7c47d28fed108b280d7d0c81dad5fef6` |
| VA | 235 | 5 | `a24a4e77e46b62f9721834e05929f3319875f16f87bba20802da33a8dd98566d` |

The test fixtures in `app/src/test/fixtures/nearby/arese/` retain all 1,106 candidate rows sorted by ID, including those outside the disk. Each row keeps the public station ID, coordinates and standard petrol offers (fuel ID, name, price and service mode). A desktop calculation reproduced the earlier provincial sets and their 39-ID union. Run `./gradlew --offline :app:checkNearbyStations` to replay the fixtures with the production Kotlin parser and filter. The check compares IDs in both directions and checks the centre distance. Separate constructed cases exercise boundary inclusion, rounding, fuel and mode exclusion, missing coordinates and overlapping station IDs. No fixtures ship with the application. Source: Ministero delle Imprese e del Made in Italy, Osservaprezzi carburanti. [MIMIT portal and reuse information](#published-api-examples-and-current-portal-service)

### Nearby area requests

`NearbySearch.search` takes the centre, radius, fuel and service mode. It calls the packaged selector and sends one HTTPS area POST per distinct scope, sequentially. Region, optional province, fuel/mode code and price order are the only request fields. Centre and radius stay on the device. Both nearby and municipality searches use the same area encoder, response parser, timeouts and 4 MiB limit.

The nearby result contains the locally filtered stations, the number of successful area responses and the set of unavailable areas. A valid empty response counts as successful. An HTTP, transport or decoding error marks only that area unavailable, and the remaining areas are still queried. A cancelled search propagates cancellation.

`NearbySearchResult` classifies coverage independently of the station count. If at least one area responded successfully and none failed, the outcome is `Complete` and `canSave` is true. Mixed responses yield `Partial` and show a coverage warning even with zero matches. Zero successful responses yield `Failed`, including when the selector found no areas. A failed Sardinia request always selects “Copertura della Sardegna non disponibile”. Other failures with no successful responses show the retry message.

“Vicino a me” opens the [nearby form](../app/src/main/java/com/dado/prezzicarburante/feature/search/NearbySearchScreen.kt) in `Idle`. Only “Cerca entro … km” can request foreground location. A `Failed` coverage outcome keeps the empty list and warning visible and adds the same button below the warning. The [ViewModel](../app/src/main/java/com/dado/prezzicarburante/feature/search/NearbySearchViewModel.kt) rejects submission while hidden or busy. Each submission preserves the displayed filters and sort order, clears the previous warning and origin, and enters `AwaitingPermission`. Permission callbacks outside this state are ignored.

The app requests `ACCESS_FINE_LOCATION` together with `ACCESS_COARSE_LOCATION` and checks the actual grants after the dialog. With approximate permission already granted it requests an upgrade at most once per search ViewModel lifetime. [Android location permission choices](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime)

Each lookup records the monotonic start time after permission is granted. With precise access the app requests high accuracy updates from the enabled Android GPS, fused and network providers concurrently. GPS hardware is optional. The providers share a 30-second deadline. The first valid update measured since the lookup began wins. Earlier readings leave the listeners active.

With approximate access alone, the app explains the ten-minute age limit before the first accepted lookup of the session. It reads the last known fixes of enabled fused and network providers and uses the newest eligible one immediately. If none qualifies, it requests updates from those providers concurrently for up to six seconds. This trial deadline allows a short wait for a first reading. The previous five-second observations were made with precise permission and do not establish an approximate response time. The first valid update up to and including 600 seconds old wins. The app rechecks age at selection and displays it in whole minutes and seconds. [Android last known location](https://developer.android.com/reference/android/location/LocationManager#getLastKnownLocation(java.lang.String))

Each provider subscription has the same duration limit as the corresponding lookup. A configuration change keeps the same lookup alive. The app removes listeners on selection, cancellation or timeout. Leaving the nearby screen or sending the app to the background cancels a pending lookup. [Android location updates](https://developer.android.com/reference/android/location/LocationManager#requestLocationUpdates(java.lang.String,%20android.location.LocationRequest,%20java.util.concurrent.Executor,%20android.location.LocationListener))

Both paths reject invalid coordinates, nonpositive timestamps and future readings using Android’s monotonic elapsed realtime clock. If no provider supplies an eligible fix, the search ends before area selection or MIMIT access. The first fresh fix can come from the network even with precise access. The permission does not guarantee GPS accuracy or an immediate response. [Android location timestamps](https://developer.android.com/reference/android/location/Location#getElapsedRealtimeNanos())

The app uses the phone coordinates in memory for area selection and distance filtering. The [last search cache](#approved-extension-to-nearby-searches) stores distances and public station coordinates for complete nearby searches. The offline [search disclosure in Settings](SPEC.md#settings) identifies the areas and filters shared with MIMIT and explains that they can reveal the vicinity. Opening a station uses the selected result locally. Only an explicit request for full details sends its ID to MIMIT.

`./gradlew --offline --console=plain :app:checkNearbySearch` uses the real selector, request encoder, parser and station filter with an in-memory transport. It compares all three Arese request bodies and the exact 39 reference IDs. It then changes only the VA response to HTTP 503 and expects the 34 MI IDs and VA as the sole unavailable area. Further checks cover all three outcomes with zero stations, no selected areas, cancellation and eligibility for saving. At Elmas, a 50 km disk intersects five Sardinian units. Each test search must send exactly one region-10 request for the selected fuel and mode. The check covers an empty successful regional response, an invalid response and a simulated transport rejection using the production size limit.

For the precise path the same task checks the lookup start boundary, rejection of previous and future fixes, a stale update followed by a new one, both providers winning in turn, missing providers and cancellation. Android provider availability, timing and lifecycle events require device checks.

**Historical device observations.** The owner reported the following results from earlier versions. Temporary debug diagnostics recorded provider events and relative timings. Commit `ad1853a` removed them. See the [device handoff](NOTES.md#earlier-device-observations).

| Revision | Result |
| --- | --- |
| `7566400` | Approximate lookups timed out before area selection or MIMIT access. The messages alone could not establish the cause. |
| `2978e35` | All five lookups selected a fix. One waited the full 30 seconds before returning a position already available at the start. The measurements covered location acquisition only. |
| `a6ba32f` | Two approximate lookups received only fixes older than eight minutes. Both timed out under the fresh-fix requirement. The owner approved testing precise access. |
| `f8349bb` | Network supplied fresh positions in both precise lookups in about five seconds each. All three subscriptions stopped after selection. These checks did not measure spatial accuracy. |

### Offline municipality catalogue check on 10 December 2026

**Inputs.** The ISTAT workbook dated 21 February 2026 contains 7,894 distinct six-digit municipality codes, including Castegnero Nanto, a merger after the January boundary edition. We read the official, Italian and other-language names, province abbreviation and region as data. The workbook SHA-256 was `83842076860450f7e482daecea6b7a769f5f93d0bf5b0d48802b44896d7a26d5`. For the 107 province abbreviations from the 20 MIMIT regional registries checked on the same day, we fetched `GET /ospzApi/registry/town?province={code}`. The resulting 7,944 distinct (region ID, province, town ID) tuples all used the same text in `id` and `description`. The ID is a town name in this API. ISTAT codes identify the proposed local selections. [ISTAT classification and workbook permalink](https://www.istat.it/classificazione/codici-dei-comuni-delle-province-e-delle-regioni/) · [MIMIT municipality registry example](https://carburanti.mise.gov.it/ospzApi/registry/town?province=MI)

**Matching result.** We compared all three ISTAT name fields within the mapped region and province. For Sardinia we searched across the five MIMIT provinces of region 10. For comparison only, names were case-folded, decomposed with Unicode NFKD and reduced to letters and digits. We required exactly one candidate, even when an exact spelling existed. For every match we retained the verbatim MIMIT town ID and its province. We also checked that no request tuple was assigned to two ISTAT codes.

| Result | ISTAT municipalities |
| --- | ---: |
| Unique candidate with an exact spelling in an ISTAT name field | 7,873 |
| Unique only after normalization (e.g. Châtillon → Chatillon) | 8 |
| Multiple candidates within the search scope | 0 |
| No candidate under these rules | 13 |

63 MIMIT tuples were unused. The 13 unresolved ISTAT entries are Montemagno Monferrato (AT), Murisengo Monferrato (AL), Uggiate con Ronago (CO), Puegnago del Garda (BS), Campospinoso Albaredo (PV), Montagna sulla strada del vino/Montan an der Weinstraße (BZ), Castegnero Nanto (VI), Setteville (BL), Santa Caterina d'Este (PD), Popoli Terme (PE), Montebello Jonico (RC), Tripi - Abakainon (ME) and Jonadi (VV). The [individual review](#municipality-catalogue-exceptions-on-10-december-2026) below records their identities and the remaining coverage questions. A missing mapping is distinct from a successful search with zero stations.

- **Sardinia.** All 377 municipalities matched exactly by name in the region. For 222 the province code also matched and for 155 it differed. Examples of display and request codes are Carbonia CI → SU, Guspini VS → SU, Tortolì OG → NU and Olbia OT → SS. Municipality searches use the selected town tuple. The Sardinia-wide policy applies to nearby search.
- **Homonyms.** Five pairs share an identical Italian name: Castro (BG/LE), Livo (CO/TN), Peglio (CO/PU), Samone (TO/TN) and San Teodoro (ME/OT). For example, Castro 016065 selects (19, BG, Castro) and Castro 075096 selects (6, LE, Castro). Show the display province and region even where the API uses a different province.
- **Bilingual entries.** Of 124 ISTAT entries with an explicit other-language name, 122 matched an exact spelling, one matched after normalization and one remained unresolved. Both Bolzano and Bozen should find code 021008 and submit (5, BZ, Bolzano). Bressanone/Brixen and San Dorligo della Valle-Dolina can similarly retain their official aliases while submitting the registered Italian name.
- **Live spot checks.** Six municipality requests with standard petrol and both modes returned HTTP 200 and success. Castro BG returned 0 stations and Castro LE returned 2. Carbonia SU returned 9, Olbia SS 24, Bolzano BZ 21 and Aosta AO 18. These counts describe the sample. Registry membership alone does not establish station coverage.

**Estimated APK contribution.** A temporary compact UTF-8 JSON catalogue included a version, 20 region labels/IDs and all 7,894 rows sorted by ISTAT code. Each row held the code, combined and Italian names, optional other-language name, display province, region ID and the request province/town pair (null for unresolved entries). We decoded the compressed catalogue and compared all rows with the input. The payload measured 577,199 bytes stored and 118,008 bytes (115.2 KiB) in a single-entry ZIP using DEFLATE level 6. This excludes a precomputed search index, UI code and APK-specific overhead. The packaged edition is documented below.

**Picker input handling.** Typed text is a local, literal suggestion filter. Render names as plain text. After an explicit selection, retain the ISTAT code; editing the field clears it. On submission resolve that code again against the validated, bundled catalogue. Only its registered region, province and town and the enumerated fuel/mode may enter the structured JSON body at the fixed MIMIT HTTPS endpoint. An unknown code or unresolved mapping must prevent a request. Keep input and upstream labels out of prompts, executable expressions, URL construction and SQL concatenation. Preserve legitimate apostrophes, accents and bilingual spellings. The form filters a local name index, clears its selected municipality on edit and resolves the selected code again before calling the existing JSON transport. The search issues one request per registered town for that selection. The offline trial checked code uniqueness, exact registry membership of every mapped town and rejection by exact key lookup of free text and unknown codes.

### Municipality catalogue exceptions on 10 December 2026

**Outcome.** All eight spelling differences identify a single municipality. Of the 13 entries missed by normalization, eight identify one registered MIMIT town and five identify two former municipalities. Across the February ISTAT workbook this gives 7,889 single registered keys (7,873 exact + 8 normalized + 8 individually identified) and five predecessor pairs. These counts describe name mappings. Station coverage was tested only for the 21 entries below.

**Method.** For each ISTAT code, we checked the exact town ID in its MIMIT region and province and checked that no other catalogue entry claimed that tuple. We sent 26 town requests and 17 province controls to the area endpoint, all for standard petrol and both service modes. Each returned HTTP 200 and `success: true`. To repeat a town check, POST JSON with the table’s numeric `region`, string `province`, verbatim `town`, `fuelType` set to `1-x` and `priceOrder` set to `desc`. Omit only `town` for the province control. Locally compare distinct station IDs against provincial results whose public coordinates fall inside or on the ISTAT municipality boundary. Use the January 2026 detailed polygons keyed by `PRO_COM_T`, project station longitude/latitude from WGS84 to the layer CRS, and for Castegnero Nanto use the union of January codes 024027 and 024071. Every provincial result had coordinates. All 31 distinct IDs returned by the town queries fell within the respective boundaries. A zero in the tables is a successful empty response for this fuel and acquisition. [MIMIT area endpoint](https://carburanti.mise.gov.it/ospzApi/search/area) · [ISTAT workbook and classification](https://www.istat.it/classificazione/codici-dei-comuni-delle-province-e-delle-regioni/) · [Boundary edition and source](#offline-boundary-check-on-10-december-2026)

#### Eight spelling differences

Each MIMIT key is unique within its province after comparing the official, Italian and other-language fields. Five keys omit a diacritic and three substitute a hyphen for a space. For Duino Aurisina the comparison uses the Italian field. Keep the official bilingual label and the Slovenian alias for display and local lookup. The town and polygon-filtered province ID sets agreed for every row.

| ISTAT code | ISTAT name | MIMIT region / province | Exact MIMIT town ID | Petrol stations |
| --- | --- | --- | --- | ---: |
| 001199 | Pont Canavese | 13 / TO | Pont-Canavese | 1 |
| 007020 | Châtillon | 16 / AO | Chatillon | 4 |
| 007034 | Hône | 16 / AO | Hone | 1 |
| 007038 | Jovençan | 16 / AO | Jovencan | 0 |
| 007055 | Rhêmes-Notre-Dame | 16 / AO | Rhemes-Notre-Dame | 0 |
| 007056 | Rhêmes-Saint-Georges | 16 / AO | Rhemes-Saint-Georges | 0 |
| 032001 | Duino Aurisina-Devin Nabrežina | 15 / TS | Duino-Aurisina | 5 |
| 061094 | Trentola Ducenta | 8 / CE | Trentola-Ducenta | 6 |

#### Thirteen entries missed by normalization

The first eight rows below each have one identified key. ISTAT documents the five renamings and the five mergers or incorporations in its historical summary. For the other three single-key entries, the 1971 decree expressly connects both Puegnago names, the regional school register uses both spellings of Montebello, and the municipality of Jonadi confirms the administrative spelling with J and explains the recurring I variant. These independent sources also identify the municipality when the petrol query is empty. [ISTAT administrative changes, 2017–2026](https://www.istat.it/wp-content/uploads/2026/02/Novita-2026-2017-26febbraio2026.pdf) · [Puegnago decree](https://www.gazzettaufficiale.it/atto/vediMenuHTML?atto.codiceRedazionale=071U0455&atto.dataPubblicazioneGazzetta=1971-07-22&tipoSerie=serie_generale&tipoVigenza=originario) · [Regione Calabria school register](https://www.regione.calabria.it/website/organizzazione/dipartimento6/subsite/edilizia/scuole/anagrafeediliziascolastica/rc/) · [Jonadi municipal clarification](https://www.comune.jonadi.vv.it/novita/comunicati_stampa/novita_31.html)

Counts in the town column follow the order of the exact keys. The final column counts distinct provincial IDs inside the present municipality.

| ISTAT code | Current ISTAT name | MIMIT region / province | Exact MIMIT town ID(s) | Identity evidence | Town IDs returned (count) | Provincial IDs inside (count) |
| --- | --- | --- | --- | --- | ---: | ---: |
| 005077 | Montemagno Monferrato | 13 / AT | Montemagno | Renamed in 2023 | 0 | 0 |
| 006113 | Murisengo Monferrato | 13 / AL | Murisengo | Renamed in 2025 | 1 | 1 |
| 017158 | Puegnago del Garda | 19 / BS | Puegnago sul Garda | Name corrected by decree | 0 | 0 |
| 021053 | Montagna sulla strada del vino/Montan an der Weinstraße | 5 / BZ | Montagna | Former Italian name, renamed in 2023 | 0 | 1 |
| 068033 | Popoli Terme | 2 / PE | Popoli | Renamed in 2023 | 3 | 4 |
| 080053 | Montebello Jonico | 7 / RC | Montebello Ionico | I/J variant | 2 | 2 |
| 083100 | Tripi - Abakainon | 11 / ME | Tripi | Renamed in 2025 | 1 | 1 |
| 102017 | Jonadi | 7 / VV | Ionadi | I/J variant | 0 | 0 |
| 013256 | Uggiate con Ronago | 19 / CO | Ronago + Uggiate-Trevano | Merger, 2024 | 0 + 0 | 0 |
| 018026 | Campospinoso Albaredo | 19 / PV | Albaredo Arnaboldi + Campospinoso | Incorporation and renaming, 2023 | 1 + 0 | 1 |
| 024129 | Castegnero Nanto | 17 / VI | Castegnero + Nanto | Merger, 2026 | 1 + 1 | 2 |
| 025075 | Setteville | 17 / BL | Alano di Piave + Quero Vas | Merger, 2024 | 1 + 3 | 4 |
| 028108 | Santa Caterina d'Este | 17 / PD | Carceri + Vighizzolo d'Este | Merger, 2024 | 0 + 0 | 0 |

**Open coverage questions.** The provincial control found two additional IDs. Station `26478` plots inside Montagna but both its API address and the 9 December daily station register name Trodena nel parco naturale. Station `51768` plots inside Popoli Terme but both sources name Scafa. The data do not establish which field reflects the physical site. The mapping for each town name is certain, while exhaustive geographic coverage for these two municipalities remains unverified. [MIMIT daily station register](https://www.mimit.gov.it/images/exportCSV/anagrafica_impianti_attivi.csv)

**Predecessor coverage.** None of the five combined municipalities had a single registered key for its current name. For each, the union of the two predecessor ID sets matched the provincial control in this sample. In Castegnero Nanto the two keys contributed different IDs (56853 and 24493). In Setteville, Alano di Piave contributed 27721 and Quero Vas contributed 23193, 32220 and 32315. In Campospinoso Albaredo only Albaredo Arnaboldi returned station 46032. The two empty unions have no positive petrol example. Other fuels, future register changes and coverage outside the sample require separate checks.

#### Approved search policy for the five predecessor pairs

For Uggiate con Ronago, Campospinoso Albaredo, Castegnero Nanto, Setteville and Santa Caterina d’Este, one explicit search of the selected current municipality sends two area requests, one for each verified predecessor key in the table above. Both use the same selected filters.

| Outcome | Search result and cache |
| --- | --- |
| Both responses succeed and validate | Combine the stations by MIMIT station ID, so each appears once. Replace the last-search snapshot in one Room transaction under the selected current municipality and filters. An empty response contributes zero stations. Two empty responses save a successful empty search. |
| Either request fails or either response is invalid | Mark the search incomplete and offer “Riprova”. Preserve the previous snapshot, including its criteria, results and acquisition time. |

The search starts both requests in one cancellable coroutine scope. Only after both responses are decoded does it combine stations by ID, filter offers and sort by price. For a repeated station, catalogue order determines which record supplies the station details and the first offer for each fuel ID and service mode. Complementary offers from the other response are retained. The screen saves the combined snapshot in one Room transaction. Retry starts a fresh search of both towns. The device cache check exercises overlapping IDs, one empty response, two empty responses, a failed request and a malformed response.

### Packaged offline municipality catalogue

The suggestion index sorts normalized Italian names by name and then display province. Only 124 of the 7,894 municipalities in this edition need additional name entries. A binary search locates the first possible Italian match. Matching Italian names are contiguous, so only the first ten positions can contribute to the ten suggestions. The lookup also checks all alternate names in the same display order, visiting each candidate municipality once. Exact matches precede prefixes in both languages.

The v1 UTF-8 asset `municipalities/catalogue.json` contains 7,894 rows ordered by six-digit ISTAT code. Each row stores the code, official name, Italian name, optional other-language name, display province, numeric MIMIT region ID and a list of request province/town pairs. The region table maps that ID to the ISTAT display label. For example, Carbonia displays CI and uses (10, SU, Carbonia). The Kotlin reader `MunicipalityCatalogue.load(assets)` exposes the entries and resolves a selection by exact ISTAT code. Unknown codes return null. All reads are local. The search ViewModel loads and indexes the asset off the UI thread. Older cached results retain their submitted town and province if the tuple cannot identify a single current municipality.

**Sources and reproduction.** Use the [ISTAT workbook](https://www.istat.it/storage/codici-unita-amministrative/Elenco-comuni-italiani.xlsx) from 21 February 2026 and the public MIMIT registries acquired on 11 December 2026. In one source directory save the workbook as `istat.xlsx`, the [region registry](https://carburanti.mise.gov.it/ospzApi/registry/region) as `region.json`, each `registry/province?regionId={id}` response as `region-{id}.json` and each `registry/town?province={code}` response as `{code}.json`. The offline generator checks the workbook checksum and a checksum of the region mapping and all 7,944 registered tuples. A new source edition requires reviewing the associations before updating these checksums.

```sh
python3 tools/generate_municipalities.py /path/to/source-directory /tmp/municipalities.json
cmp /tmp/municipalities.json app/src/main/assets/municipalities/catalogue.json
./gradlew :app:checkMunicipalityCatalogue
```

The packaged asset is 601,256 bytes with SHA-256 `57cae9c036101bbd2febf9f2f649c51603237919ec4b94189cb25b9c378e1936`. A single-entry ZIP with DEFLATE level 6 measured 119,250 bytes. Source comparison verified every ISTAT display field, all 7,899 assigned MIMIT tuples and the exact keys for the 21 individually reviewed cases. The Gradle check reads the packaged source asset through the Kotlin reader and exercises code lookup, all five pairs, homonyms, spelling differences, bilingual names and Sardinian province differences. Attribution ships in `municipalities/NOTICE.txt`.

## Data Source Isolation

The municipality search sends the portal region ID, province, municipality, source fuel filter and price order to the HTTPS area endpoint through an injectable JSON POST transport. The offline check replays the observed Arese request and response. The request retains the observed portal order. Display sorting belongs to the List and Map. A failed HTTP status propagates as an error before JSON decoding. The Android manifest grants INTERNET and the network security configuration disables cleartext traffic app-wide. The default transport uses Ktor 3.6.2 with the Android engine (Apache-2.0) and platform TLS verification. It posts JSON to the verified area URL. Tapping “Carica dettaglio completo” or “Riprova” in the [station detail sheet](SPEC.md#station-detail) sends an HTTPS GET with the selected station ID to `/ospzApi/registry/servicearea/{id}`. The detail reader checks that the returned ID matches the request. Both operations disable redirects. Client-side limits are 10 seconds to connect, 15 seconds for socket inactivity, 30 seconds per request and 4 MiB per response. These limits apply locally. The service quota remains unknown. Only a successful JSON response is decoded. Municipality searches disclose the selected area to MIMIT.

The component communicating with MIMIT must sit behind a data source/repository interface, so the source can be replaced or supplemented without rewriting the application logic.

## Data Model

For both search modes, `SearchFuel.matchingStations` keeps matching offers in input order and computes the lowest known price in integer thousandths during the same pass. The stable ascending sort uses that temporary value and places stations with only unpriced offers last. The sort key is discarded after ordering.

The initial Kotlin model for `ospzApi` keeps the source fuel ID and label, the optional service mode, and an exact integer amount in thousandths of a euro per source unit. It distinguishes missing prices from zero. The station-level `insertDate` returned by area searches and the per-offer `insertDate` and `validityDate` in station details retain their source names and scopes. See [Price dates shown by the portal](#price-dates-shown-by-the-portal) for the observed display semantics. A station detail can lack coordinates. The model introduces no network access.

- **Store prices as integers** (e.g. thousandths of a euro), not as `Double`. Verify the actual decimal precision used by the source.
- Store the following separately whenever available: price reporting date/time, data acquisition date/time, and local last update date/time. If the source does not provide a value, do not replace it with a timestamp representing something else.
- **Fuel type mapping**: the agent must list the actual names found in the data (e.g. gasoil/diesel, premium variants) and propose a mapping table to Petrol, Diesel, LPG, and CNG. The user must approve the table.

## Search by City/Town

The [municipality search](../app/src/main/java/com/dado/prezzicarburante/data/mimit/OspzMunicipalitySearch.kt) uses administrative keys and a fuel and service code. It has no search centre or radius. The [catalogue](#packaged-offline-municipality-catalogue) identifies the selected municipality. Only the [nearby filter](#offline-nearby-station-filter) uses the device fix for distance calculations. Address and postal code searches are excluded from the first version.

For a single town, index the first row by station ID before filtering. Keep that row’s station metadata and coordinates. When an ID repeats, accumulate its offers in an insertion-ordered set, starting with the first row’s offers. A single row with up to two distinct offers can be reused directly. In all cases retain first-seen order and remove only exact matches across decoded fuel ID, name, service mode, price, insertion time and validity time. Room stores the matching offers by position under one station ID. The [predecessor pairs](#approved-search-policy-for-the-five-predecessor-pairs) retain their separate merge rule.

The [map camera](#map-reference-points) can include an offline municipal centre after filtering. If the centre is unavailable, fit the eligible stations alone. Empty results leave the map unloaded.

### Municipality membership review

**Step 3C.1, 13 December 2026. Analysis only.** The owner reported a distant price marker after expanding a municipality view. The following comparison uses fresh public searches and public station IDs. No device position, screenshot, saved search, operator information or response body is included. This is a reproducible example of the symptom. The screenshot alone cannot identify the original station or establish the location of a physical pump.

#### Request and display path

**Historical behaviour before [step 3C.2a](#municipal-result-filter).** The [municipality form](../app/src/main/java/com/dado/prezzicarburante/feature/search/MunicipalitySearchScreen.kt) also displays nearby controls. The visible radius belongs to “Vicino a me”. The [municipality source](../app/src/main/java/com/dado/prezzicarburante/data/mimit/OspzMunicipalitySearch.kt) uses the catalogue keys, including the [five predecessor pairs](#approved-search-policy-for-the-five-predecessor-pairs). The [area request](../app/src/main/java/com/dado/prezzicarburante/data/mimit/OspzAreaSearch.kt) has no centre, radius or boundary. The [ViewModel](../app/src/main/java/com/dado/prezzicarburante/feature/search/MunicipalitySearchViewModel.kt) filters offers and saves the ordered results. There is no municipal point-in-polygon test. The bundled nearby asset has province outlines only. The municipality catalogue has names and keys but no shapes.

The [former initial fit](#initial-municipality-fit) could leave one distant station outside the view. “Mostra tutti” widened the camera bounds without changing the stations. The [municipal result filter](#municipal-result-filter) now checks membership before display.

#### Public comparison in Friuli Venezia Giulia

Repeat the app's HTTPS POST to `https://carburanti.mise.gov.it/ospzApi/search/area` with integer `region=15`, `fuelType="1-1"` and `priceOrder="desc"`. For town queries include the exact town and province below. Omit town for the province control and both town and province for the region control. Require success, retain distinct station IDs with standard petrol (fuel ID 1) and self-service, and compare the reported locations against the detailed January polygons. These were independent requests during the review. Prices and membership can change between requests.

| Scope | Matching IDs | Response bytes | Inside Udine 030129 | Inside Cervignano del Friuli 030023 |
| --- | ---: | ---: | ---: | ---: |
| UD, Udine | 36 | 20,419 | 34 | 1 |
| UD, Cervignano del Friuli | 3 | 1,526 | 0 | 3 |
| PN, Pordenone | 24 | 13,212 | At least 1 | Unchecked |
| UD province | 217 | 123,686 | 36 | 4 |
| Region 15 | 411 | 229,692 | 37 | 4 |

- **Udine to Cervignano.** Public station [55979](https://carburanti.mise.gov.it/ospzApi/registry/servicearea/55979) appeared in the Udine response and was absent from the Cervignano response. The daily registry names Udine in its municipality field and mentions Cervignano in the station name. The town and registry coordinates agree. Both ISTAT editions put that point inside Cervignano. With the detailed layer it lies about 19.8 km from the nearest Udine boundary and 1.1 km inside Cervignano. The other Udine result outside the polygon, 35355, plots in Pozzuolo del Friuli (030079), around 190 m beyond the Udine boundary.
- **The same count can hide different stations.** Starting with UD province and selecting points inside Udine removes those two IDs but adds 7293 and 54414. Their registry municipalities are Pradamano and Remanzacco. The first is only about 5 m inside the detailed outline. The generalised layer replaces 7293 with 23443 in this comparison. Both layers yield 36 provincial candidates inside Udine. Comparing counts alone misses the difference.
- **A wider search can import errors.** The Pordenone query and the regional control both return 7261. The registry and portal address indicate Pordenone. The supplied point lies about 2.8 km inside Udine. A provincial query in UD misses it. The regional query includes it even though the address conflicts. No test establishes which field is physically correct for every station.

The [MIMIT daily publication](https://www.mimit.gov.it/it/open-data/elenco-dataset/carburanti-prezzi-praticati-e-anagrafica-degli-impianti) is a cross-check from the same provider. Both files were labelled 12 December 2026. The station file SHA-256 was `4d6ed61146e37a03687f6aced8f63194cbb506c931f2e03c89c25ce02c13caa1` and the price file SHA-256 was `3cec30c9bd1be3738f102bdfb1dfa93028658f747775387277707649b05a0480`. Split each data line on pipes and accept only ten registry fields and five price fields. For price comparisons join by ID with exact “Benzina”, self flag 1 and positive price. The daily declared ID sets for both UD towns matched their respective town responses. Of 411 regional candidates, 410 matched the daily reference IDs for the four regional provinces and their coordinates agreed to within 0.0000001 degrees per axis. The other candidate was outside that daily selection. The [MIMIT metadata](https://www.mimit.gov.it/images/stories/documenti/Metadati_prezzi_carburanti_20260128.pdf) describe voluntary coordinates that may be unverified. Keep the existing IODL 2.0 attribution for the daily files and the [separate portal reuse caveats](#published-api-examples-and-current-portal-service).

#### Municipal geometry and size trial

[ISTAT publishes statistical boundaries](https://www.istat.it/notizia/confini-delle-unita-amministrative-a-fini-statistici-al-1-gennaio-2018-2/) in two resolutions. The 1 January 2026 [detailed archive](https://www.istat.it/storage/cartografia/confini_amministrativi/non_generalizzati/2026/Limiti01012026.zip) matched the [province input checksum](#offline-boundary-check-on-10-december-2026). The [generalised archive](https://www.istat.it/storage/cartografia/confini_amministrativi/generalizzati/2026/Limiti01012026_g.zip) had SHA-256 `b011a590656c3a3ebc297fba80726a376aa843b6f164641cf6a4a990021a81d6`. Both municipal layers use WGS 84 / UTM zone 32N. [ISTAT's default CC BY 4.0 terms](https://www.istat.it/note-legali/) call for attribution, a licence link and identification of changes. Credit the edition, conversions, mergers and any simplification if distributed. No boundary asset is added in this review.

Both layers have 7,896 municipal records. The [bundled catalogue](#packaged-offline-municipality-catalogue) has 7,894 places. Comparing code sets and the [ISTAT changes](https://www.istat.it/wp-content/uploads/2026/02/Novita-2026-2017-26febbraio2026.pdf) identifies two required unions. Include Lirio (018082) in Montalto Pavese (018094) from 31 January. Combine Castegnero (024027) and Nanto (024071) for Castegnero Nanto (024129) from 21 February. These geometry mappings are separate from MIMIT request aliases. Verify every catalogue code and preserve disconnected parts, islands and holes.

**Method.** Read the municipal SHP and DBF in archive order. Convert public station positions to the source projection using a fourth-order transverse Mercator series. Shortlist shapes with 10 km grid cells and bounding boxes. Test membership by even-odd ring crossings. Distances quoted above are approximate planar point-to-segment minima. The test does not decide exact edge ownership. The national comparison retained 23,882 unique registry IDs from 24,002 data lines. Of these lines, 116 failed the ten-field check and four more lacked a usable point in the broad test window of 35–48° N and 6–19° E. Compare each point's complete set of January codes with the detailed layer, independently of fuel, offer and declared municipality.

**Payload estimate.** For each shape, write a four-byte code and unsigned variable-length ring and vertex counts. Round projected coordinates to decimetres and encode successive signed differences from zero per ring with ZigZag variable-length integers. Measure level 6 zlib output separately per municipality so individual shapes can be read on demand. The first two membership tests use the original geometry before encoding. The third uses the rounded simplified rings.

| Geometry | Vertices | Encoded bytes | Compressed bytes | Points with different membership |
| --- | ---: | ---: | ---: | ---: |
| Detailed | 6,968,899 | 23,887,316 | 20,958,794 (19.99 MiB) | Reference |
| Generalised | 767,757 | 3,095,184 | 3,172,691 (3.03 MiB) | 347 |
| Detailed, simplified independently at 5 m | 2,374,198 | 9,265,064 | 8,626,272 (8.23 MiB) | 11 |

The generalised data leave 51 points outside all shapes versus 15 in the detailed data. A change in membership shows sensitivity to geometry. It cannot establish the true station address. Small independent compressed blocks can cost more than the encoded stream. Whole-stream raw DEFLATE at level 6 measured 19.51 MiB detailed and 2.77 MiB generalised. The figures exclude indexes, integrity metadata, package alignment and code. The available debug APK already measures 85,577,015 bytes (81.61 MiB) with multiple ABIs. The trial does not predict final release size or guarantee the 80 MB goal.

**Simplification limits.** The 5 m trial applied Douglas–Peucker to each closed ring, retaining the original ring if fewer than four vertices survived. The trial agreed with the detailed layer for the two target towns in the regional sample. Nationally it left 14 points without a polygon and placed three points in two polygons each. Independently simplifying neighbouring rings can introduce gaps and overlaps. Do not ship this trial. A smaller alternative worth measuring is to simplify shared boundaries once, preserve their topology and validate against the detailed reference. Even a detailed polygon cannot correct an erroneous station coordinate.

#### Shared municipal boundaries

**Step 3C.1b, 13 December 2026. Compression study only.** The owner approved checking both MIMIT town membership and the municipal polygon. This review tests how to package the latter offline. It leaves network requests, application code, assets, permissions and the build unchanged.

**Reference.** Reuse the [detailed ISTAT layer](#municipal-geometry-and-size-trial) and [12 December MIMIT registry](#public-comparison-in-friuli-venezia-giulia) after checking both SHA-256 values. Compare each of the same 23,882 public points against all candidate polygons. Use the same projection, crossing test and 10 km grid with candidate bounds padded by 25 m. Map January predecessors to their February codes before comparing sets. Keep separate components for the two members of each union and combine membership by logical OR. All 7,894 catalogue codes are covered. In the reference, 23,867 points belong to one current code and 15 to none. These are geometry comparisons, independent of price, station assignment and eligibility in the app.

**Share a boundary once.** The experiment uses [TopoJSON's shared arc principle](https://github.com/topojson/topojson-specification/blob/master/README.md) with a binary trial format. No TopoJSON library or JSON geometry is required.

1. Traverse all 8,872 closed rings of the 7,896 detailed records using the original projected coordinates. For each distinct point compare its unordered pair of neighbours at every occurrence. Changes identify 16,295 junctions among 3,711,801 distinct positions.
2. In ascending January code order, split each ring at junctions. Start a junction-free cycle at its lexicographically smallest point. Keep ring order and encode the direction of each arc with the sign of a one-based reference. Retain all rings for holes and disconnected parts. Reconstruction matched all original vertex sequences up to the change of starting point.
3. This produced 25,040 arcs. Of these, 23,794 occurred twice in opposite directions and 1,246 occurred once. Storing both endpoints of every arc requires 3,745,075 coordinate pairs, down from 6,968,899 including repeated ring closures. Neighbours now consume identical boundary geometry even when an arc is simplified.

**Encoding and access.** Reset integer coordinates to zero at each arc. Encode its point count as an unsigned variable-length integer and successive x and y differences as ZigZag variable-length integers. Round to the stated grid in metres. Only the exact trial also retains the signed difference in binary64 bit patterns between each original ordinate and its reconstruction from a 0.1 mm grid. Decoding the exact trial recovered every source arc. Coordinate rounding alone can change membership.

Compress the concatenated sequence in independent 32 KiB uncompressed blocks using zlib level 6. The estimates include 63,152 bytes for current code and reference offsets, 154,841 bytes for component, ring and signed arc references, four-byte offsets for each arc and compressed block with end sentinels, and a 64-byte header allowance. The experiment decoded the reference lists and arc data and verified block decompression. It measured the compressed streams and accounted for the tables without creating an Android asset. The [first trial](#municipal-geometry-and-size-trial) used different blocks and excluded indexes.

**Geometry checks.** Apply Douglas–Peucker once to each shared arc, fixing its endpoints. Preserve a closed arc if it would collapse below four points. On rounded integer coordinates, group segments into 100 m horizontal strips and scan overlapping bounding boxes. Use integer orientation tests for proper crossings, collinear overlap and endpoint-to-interior contact. Allow common endpoints. Restore the original vertices of every conflicting arc at the same grid precision and rerun the scan. Verify connected arcs, closed rings, minimum length and signed area orientation. This is a screen for specific faults. It does not prove that every hole or island remains correctly nested.

**National results.** Counts compare complete sets of current municipal codes per station against the original detailed coordinates. Values for simplified arcs include restoration of conflicting arcs. The grid denotes encoding precision. It says nothing about the surveying accuracy of the boundary or the reported station position.

| Simplification tolerance | Grid | Stored coordinate pairs | Total bytes with index | MiB | Changed points |
| --- | --- | ---: | ---: | ---: | ---: |
| All vertices | Exact | 3,745,075 | 25,185,536 | 24.02 | 0 |
| All vertices | 1 mm | 3,745,075 | 17,847,948 | 17.02 | 0 |
| All vertices | 1 cm | 3,745,075 | 14,610,002 | 13.93 | 1 |
| All vertices | 10 cm | 3,745,075 | 11,391,840 | 10.86 | 1 |
| 0.1 m | 1 mm | 2,672,173 | 12,810,043 | 12.22 | 1 |
| 0.5 m | 1 mm | 2,294,508 | 11,157,164 | 10.64 | 2 |
| 1 m | 1 mm | 2,075,796 | 10,251,879 | 9.78 | 1 |
| 0.5 m | 1 cm | 2,294,508 | 9,412,509 | 8.98 | 1 |
| 1 m | 10 cm | 2,075,796 | 7,002,940 | 6.68 | 1 |
| 5 m | 10 cm | 1,300,304 | 4,812,764 | 4.59 | 10 |

At 5 m the first scan found 14 crossings and one overlap. Restoring 14 arcs increased the estimate from 4,793,672 to 4,812,764 bytes and cleared these conflicts. At each smaller tested tolerance one overlap required restoring two arcs. No further segment conflict was detected after restoration. Five rings with repeated interior or starting vertices already existed in the original data. The count stayed at five. The unsimplified 1 mm and 1 cm scans also found no segment conflict. The 10 cm grid without simplification was tested for membership only.

No measured variant assigned a sample point to two current codes. The 5 m trial left 14 points outside all codes, compared with 15 in the reference. The other variants retained the total of 15, yet several moved points between municipalities. None changed the five public examples from the [Friuli comparison](#public-comparison-in-friuli-venezia-giulia). A finer tolerance does not guarantee fewer changed points when the retained segments and rounding differ.

**Prototype recommendation, subsequently approved.** Keep every vertex on a 1 mm grid and share the arcs. This is the smallest tested representation with no membership change in this sample. Its 17,847,948 bytes include 17,527,299 compressed bytes and 320,649 bytes of index and header. It saves 7,337,588 bytes relative to the exact trial. Only the exact case preserves every original coordinate. Even the 1 mm result needs independent tests at borders, on other snapshots and against a separate geometry implementation. No threshold was tuned to individual stations.

The 606 independently compressed blocks allow a lookup by code. Across 7,894 lookups the median required three distinct blocks, the 95th percentile six and the maximum twelve. These imply 96, 192 and 384 KiB of uncompressed block data at most for those counts. The counts exclude index reads, object overhead and repeated reads. They assume direct access to the payload with no additional whole-file compression. Android packaging, latency and peak memory remain untested.

**Size budget.** Keeping all entries in the available 85,577,015-byte debug APK and adding the proposed payload gives 103,424,963 bytes before other changes. Subtracting only the three non-ARM64 MapLibre binaries in that APK leaves 54,824,795 bytes before the payload or 72,672,743 bytes with it. This illustrates the difference between multi-ABI and single-ABI packaging. No ABI change was approved. A release below 80,000,000 bytes remains unverified.

**Validation plan.** Reproduce the input hashes and counts offline. Check all arc directions and ring nesting independently, especially islands, holes, shared edges and mergers. Use checked 64-bit arithmetic for accumulated millimetres because absolute northings exceed signed 32-bit range. Guard intermediate products separately. Validate versions, offsets, references, block lengths, decompression bounds and checksums before use. Reject malformed geometry without overwriting the saved search. Keep generation independent of MIMIT price changes and avoid runtime geometry downloads. Retain the [ISTAT attribution and change notices](#municipal-geometry-and-size-trial). No new runtime library was tested or selected.

#### Packaged municipal boundaries

**Step 3C.2, asset and checks only.** The owner approved the [shared arcs and 1 mm grid](#shared-municipal-boundaries). The [asset](../app/src/main/assets/municipalities/boundaries.mcb) belongs to the main source set so it is available for future offline searches in both variants. That asset step did not change search or saved results. The [Kotlin reader](#kotlin-municipal-boundary-reader) was added separately. The [notice](../app/src/main/assets/municipalities/NOTICE.txt) credits ISTAT under CC BY 4.0, identifies the January edition and describes the conversion and both February catalogue mappings. The asset contains boundary geometry and codes only.

The [offline generator](../tools/generate_municipality_boundaries.py) checks the detailed [1 January 2026 ZIP](https://www.istat.it/storage/cartografia/confini_amministrativi/non_generalizzati/2026/Limiti01012026.zip) against SHA-256 `a9075f8d839dcb2b409099703da7bdd37cc214f8967fa7372b32305875ad046f` before reading the municipal layer. It checks the [catalogue](#packaged-offline-municipality-catalogue) digest, matches all current codes, splits the original vertices at junctions and rounds projected metres to integer millimetres using nearest-even rounding. No simplification is applied. Castegnero and Nanto form separate components under 024129. Lirio and Montalto Pavese form separate components under 018094. The generator needs no station file or network access.

**Reproduction.** Use Python 3.11 or later with the standard library. The reference run used CPython 3.14.11 and zlib 1.3.2. Different compressor versions may produce different bytes. The generator checks the entire result against the reviewed digest before writing and refuses to replace an existing file. With no output argument it regenerates in memory and compares with the committed copy. Keep the upstream archive outside the checkout.

```sh
python3 -B tools/generate_municipality_boundaries.py /path/to/Limiti01012026.zip
python3 -B tools/check_municipality_boundaries.py --archive /path/to/Limiti01012026.zip
python3 -B tools/generate_municipality_boundaries.py /path/to/Limiti01012026.zip /path/to/new-boundaries.mcb
```

The reviewed file is **17,847,948 bytes (17.02 MiB)** with SHA-256 `ebede1f3ba54fa99307cdd8a6b6a3e901491cf0199de1f44f1564a16e4614bf7`. Review the source edition, code changes, topology, attribution and output before updating any pin. The [Gradle check](../app/build.gradle.kts) compares the file with a separate digest pin and runs as part of `:app:check`. The [Android resource setting](https://developer.android.com/reference/tools/gradle-api/9.5/com/android/build/api/dsl/AndroidResources) excludes only the new `mcb` extension from outer APK compression. This preserves the ability to seek into the asset without expanding it first. Verify the actual APK after assembly.

**MCB1 layout in file order.** Fixed-width integers are little-endian unsigned 32-bit values. Counts in the reference and vertex streams use unsigned base-128 varints, lowest group first. Signed values use ZigZag before varint encoding.

| Section | Bytes | Contents |
| --- | ---: | --- |
| Header | 64 | ASCII `MCB1`, EPSG 32632, scale 1,000, block size 32,768, 7,894 codes, 154,841 reference bytes, 25,040 arcs, 19,829,298 decoded bytes, then the 32-byte SHA-256 of all following bytes |
| Directory | 63,152 | Ascending code and byte offset into references. End the last record at the reference length |
| References | 154,841 | Component count, then ring count per component, then arc count and signed one-based IDs per ring. Negative means traverse in reverse |
| Arc offsets | 100,164 | 25,041 offsets in the decoded coordinate stream, including its end |
| Block offsets | 2,428 | 607 offsets in the compressed payload, including its end |
| Payload | 17,527,299 | 606 independent zlib streams at level 6. Only the last decoded block is short |

An arc can span blocks. Start each arc with a vertex count followed by signed easting and northing deltas from an initial pair of zeros. Use at least 64-bit accumulators. Join adjacent arcs only at identical endpoints and include their shared vertex once. Keep the closing vertex. Use even-odd containment within each component and union components. A future reader must bound all counts, arithmetic, offsets and decoded lengths and handle corrupt or missing data explicitly. The embedded digest checks internal consistency. The external pin identifies the reviewed edition.

The [desktop verifier](../tools/check_municipality_boundaries.py) validates both digests, the directory, block boundaries, decompression lengths, canonical integers, connected rings and shared arc directions. It compares signed area orientation with ring nesting using edge-midpoint probes. With `--archive` it reconstructs all source records, groups them by the two explicit unions and compares ordered millimetre vertex sequences by ring digest, allowing a rotated start. It uses the generator's pinned source reader and an independent binary decoder. Neither the probes nor the [regression tests](../tools/test_municipality_boundaries.py) establish physical station accuracy or general polygon validity. See [results and pending checks](NOTES.md#municipal-asset-handoff).

#### Kotlin municipal boundary reader

**Approved scope after step 3C.2.** The [Kotlin reader](../app/src/main/java/com/dado/prezzicarburante/data/municipality/MunicipalityBoundaryReader.kt) decodes a single current six-digit ISTAT code from the [reviewed MCB1 edition](#packaged-municipal-boundaries). The [municipal result filter](#municipal-result-filter) invokes it for nonempty candidate sets. Loading is synchronous and must run off the main thread. The Android entry point scopes the uncompressed asset descriptor to one load. It adds [the descriptor's start offset](https://developer.android.com/reference/android/content/res/AssetFileDescriptor#getStartOffset()) to each [positional read](https://developer.android.com/reference/android/system/Os#pread(java.io.FileDescriptor,byte%5B%5D,int,int,long)), handles short reads and closes the descriptor even on failure. The returned polygons retain no descriptor or compressed data.

The reader checks the declared length and pins the first 320,649 bytes with SHA-256 `79c72c94ba82b8d12c9ab86e19493f3f8f5fb4643bc38b4f46dbd6a78cb801b8`. This covers the complete header, directory, references and offsets. Binary search resolves the code. Each requested block is inflated once per lookup with a bounded output size and checks for stream completion, checksum errors and trailing data. The full-file pin remains a build check. Runtime validation does not read untouched blocks or independently authenticate each compressed block. Do not reuse this reader for arbitrary downloads.

Each lookup retains the inflater output directly. The extra byte used to detect overflow stays outside every arc view. The reader decodes 24,436 of the 25,040 arcs from bounded views of a single block and assembles the other 604 across block boundaries. For 636 of the 8,872 rings, a single decoded arc already provides the complete coordinate array. All rings must pass the size and closure checks. The index is verified on each asset load and no block cache survives the lookup.

The pinned edition limits a lookup to twelve distinct blocks. The maximum measured arc length is 35,427 encoded bytes or 7,405 vertices. A component has at most 69 rings and a ring at most 31 references. The reader rejects overlong integers, invalid references, unreasonable coordinates, collapsed segments, disconnected arcs and open rings. It reverses coordinate pairs for negative references. An invalid code format is an argument error. An absent code, failed read or invalid file raises an I/O error. Such errors must remain distinct from an outside point or a valid empty result. Update the format limits, index pin and test digest together if the edition changes.

**Point classification.** The [geometry code](../app/src/main/java/com/dado/prezzicarburante/data/municipality/MunicipalityBoundary.kt) takes a reported station position. Missing values and an exact zero pair give `Unavailable`. Other valid points outside the broad Italian test window of 35–48° N and 6–19° E give `Outside`. Project remaining points with the fourth-order [transverse Mercator series](https://proj.org/en/stable/operations/projections/tmerc.html) on WGS84. Use the layer's fixed zone 32N, central meridian 9° E, scale 0.9996 and false easting 500,000 m across Italy. Round to the nearest millimetre with ties to even.

Test for an edge or vertex on that integer grid first. Compare the two signed cross products directly. With eastings between 0 and 1.5 billion mm and northings between 3 and 6 billion mm, each product is strictly below 4.5 × 10¹⁸ in magnitude. The even-odd ray test uses half-open vertical intervals to avoid counting a vertex twice. Toggle across rings of one component, then union the components. A strict interior match wins. Otherwise a point on any component edge is `Boundary`, including a shared predecessor seam. This classification has no distance buffer. The municipal filter includes these exact edge matches for the requested town.

**Offline verification.** The [standalone JVM check](../app/src/test/java/com/dado/prezzicarburante/data/municipality/MunicipalityBoundaryReaderCheck.kt) supplies file-relative reads to the same decoder. Its expected digest is `f2e9d19e1b5235f17af41327e18aacdafe942071d5c0a9a9ac7fa95afb672865`. To reproduce the digest, traverse the Python decoder's reconstructed geometries in ascending current code order. Hash little-endian 32-bit code and component count, then each component's 32-bit ring count, then each ring's 32-bit point count and interleaved little-endian 64-bit easting and northing pairs in millimetres. Include closing vertices. Keep the start and orientation from the encoded references.

The test checks all 606 block offsets through observed reads, no repeated block per code, the 3/6/12 block distribution and the complete geometry digest. Public position probes use [MIMIT station data](#public-comparison-in-friuli-venezia-giulia) and the [Arese reference](#offline-nearby-station-filter). Each predecessor probe is the midpoint of the widest interior chord at the centre northing of its source extent. Synthetic checks cover holes, an island, disjoint components, edges and vertices. Failure checks cover invalid and unknown codes, wrong size, index and block corruption and truncated reads. See [verification status and device limits](NOTES.md#municipal-reader-handoff).

#### Candidate policies for municipality searches

| Candidate source | Effect in this sample | Trade-off |
| --- | --- | --- |
| Current town keys plus detailed containment | Udine 34, Cervignano 3 | Removes both external Udine points. Cannot recover 55979 for Cervignano or an omitted local station. Preserves request scope and predecessor handling. |
| Province plus detailed containment | Udine 36, Cervignano 4 | Recovers candidates filed under other towns. Can import bad coordinates and misses cross-province assignments. MIMIT and ISTAT province mappings diverge in Sardinia. |
| Region plus detailed containment | Udine 37, Cervignano 4 | Reveals a broader administrative scope to MIMIT and retrieves more records. Includes the disputed Pordenone point. This one regional response fits the current 4 MiB limit. Other regions and fuels need checks. |

**Owner decision after step 3C.1.** Keep the existing municipality requests and require a local ISTAT containment check. Only include points supported by both sources. The owner approved this rule and the [compression study](#shared-municipal-boundaries). The [approved representation](#packaged-municipal-boundaries) is bundled. The [reader](#kotlin-municipal-boundary-reader) supplies the selected territory. Explain that this favours excluding unrelated results over complete discovery. Keep disputed stations out of the selected list, markers and price comparison. Never silently relocate them or key production logic to a station ID. A wider source would change the approved request policy and requires a separate coverage and data-quality decision.

#### Municipal result filter

**Step 3C.2a, 13 December 2026.** The [ViewModel](../app/src/main/java/com/dado/prezzicarburante/feature/search/MunicipalitySearchViewModel.kt) waits for every required town response. The existing two-key path merges repeated station IDs and complementary offers first. Filter by fuel and service and retain ascending price order. Pass only those candidates to the [shared filter](../app/src/main/java/com/dado/prezzicarburante/feature/search/MunicipalityFilter.kt). It loads the current municipality once for a nonempty set on the I/O dispatcher, checks cancellation between points and retains the original station records in order. The app supplies the [packaged reader](#kotlin-municipal-boundary-reader) through constructor injection. It adds no network call, location permission, dependency, persistent index, log or device position.

| Result after offer selection | List and debug map | Room v3 on a new search |
| --- | --- | --- |
| No matching offers | Ordinary empty state, no geometry read | Save an empty snapshot |
| At least one point inside or exactly on an edge or vertex | Eligible results and any missing or invalid coordinate warning | Save eligible stations and their matching offers |
| Every point outside or unavailable | Distinct unverified state, no map load | Keep the prior snapshot, even for the same filters |
| Cannot read or classify the selected territory | Boundary error without candidate rows, retry from the list | Keep the prior snapshot |
| Incomplete pair, network or response error | Explain the error and recheck a matching saved result if available | Keep the prior snapshot |

Use no buffer around the millimetre grid. The reported point and ISTAT edition determine inclusion. A valid coordinate outside the territory counts as outside. Missing coordinates, an invalid pair and exact (0, 0) count as unavailable. The owner requested that the outside count remain internal. Only the unavailable count can produce a municipal exclusion warning. List and the unavailable map screen show it when positive. The live map summary omits it. Both counts describe excluded stations after offer selection. They do not measure all possible omissions in MIMIT. Only the resulting list feeds the map, price labels and comparison. The map consent, network limits and area disclosure still apply.

**Restoration.** The [repository](../app/src/main/java/com/dado/prezzicarburante/data/cache/LastSearchRepository.kt) reconstructs the saved offers. Invalid municipal coordinates become unavailable. Resolve a stored ISTAT code strictly against the current catalogue. Only an absent code permits the existing unambiguous single-town lookup by region, province and submitted town. Never infer a municipality from a name alone, a point, or one member of a predecessor pair. An unresolved snapshot supplies no rows and prompts a new selection. An identified snapshot passes through the same filter before display. No automatic request, new timestamp, rewrite or deletion occurs. This applies to launch and fallback after a failed request. Editing filters can reuse a previously checked in-memory snapshot only for identical criteria. Nearby snapshots bypass this filter. A failed transaction keeps the previous snapshot and the UI presents the checked result without a new saved time. See [verification and limitations](NOTES.md#municipal-filter-handoff).

## Persistence and Updates

The last search cache uses Room 2.8.5 (runtime and build-time compiler) and KSP 2.3.15 (build plugin), both Apache-2.0. Schemas v1 through v3 are versioned in `app/schemas/`. The automatic v1-to-v2 migration adds a nullable ISTAT code to the existing search row. New municipality snapshots store that code and the current display name and province. Existing snapshots retain their original MIMIT criteria. Only an unambiguous single-town match can restore a catalogue selection for a legacy snapshot. The search screen reads the last saved snapshot through a repository at startup, including when offline. The database is stored in the application’s private no-backup directory.

The Room processor requests Guava 33.2.1-jre. A KSP-only dependency constraint selects 33.7.2-jre for CVE-2026-102554. The debug and release runtime dependency trees matched before and after the constraint. [OSV advisory](https://osv.dev/vulnerability/GHSA-xxph-c9ww-hj94) · [Guava release notes](https://github.com/google/guava/releases/tag/v33.7.2)

- `last_search` stores one set of submitted criteria and the acquisition timestamp in UTC epoch milliseconds. A missing row means there is no saved search. A row with no stations represents a successful empty search.
- `last_search_station` stores the MIMIT station ID, display order, optional station coordinates and optional communication timestamp in epoch milliseconds. `last_search_offer` stores each matching offer in display order, including nullable service mode and price in integer thousandths of a euro.
- The station detail sheet opens with the selected result’s offers, communication time and coordinates in both search modes. Per-offer validity dates come from the explicitly requested full response. The ready state retains both the selected search result and the response in memory. Collapsing and expanding only changes the display flag for the active selection. Closing drops the response. Neither action updates Room.
- The [ViewModel](../app/src/main/java/com/dado/prezzicarburante/feature/search/MunicipalitySearchViewModel.kt) accepts a load or retry only from the current local or failed state. It enters loading before starting the request. Repeated taps and rotation cannot start another request. Closing the sheet, switching to the map or resetting the search cancels the pending job. A late response cannot replace a new selection.
- The DAO reads and replaces a complete snapshot in a transaction. Foreign keys cascade from search to stations and offers. A failed replacement rolls back all three tables. Only validated responses from the active request are eligible for saving. A network error or invalid response must preserve the previous acquisition time and results.

- Each device operates independently. Room stores data for offline browsing. The [preferences repository](#settings-storage) uses DataStore independently of Room.
- On first launch with no saved search, show the blank form. On subsequent launches restore the saved criteria and list. Only an explicit submission refreshes the municipality results.
- **Safe replacement**: download data to a temporary area, validate it, and then replace the existing data within a transaction. Partial responses, errors, or timeouts must not delete or replace local data. Remove or deactivate stations only after a complete and verifiable update.
- Retry with backoff, handling of rate limits and incomplete responses, duplicate or invalid data, compatible and incompatible schema changes (if the format is unexpected, retain previous data and notify the user).
- The first version excludes WorkManager. Manual refresh must always be available.

### Approved extension to nearby searches

The owner approved keeping only the last complete search across both modes. A complete search with zero matches replaces the snapshot. Partial results and their warnings stay in memory. Failed or cancelled searches preserve the snapshot. A separate [search reset](#search-reset) removes it. The [nearby outcome](#nearby-area-requests) now identifies which searches qualify for saving.

Room v3 keeps the single search row and all primary keys. A null `radiusKm` identifies a municipality search with region, province and town. A supported radius identifies a nearby search with all municipality fields null. Only nearby stations carry `distanceKm`, the unrounded distance at search time. Public station coordinates remain available for directions. The device coordinates used to calculate distances must never be written to storage. Station identities and distances can still reveal the area of interest.

Both ViewModels share a repository. For complete nearby results, it writes the filters, radius, acquisition time, ordered stations, distances and matching offers in the same transaction used by municipality searches. Partial and failed results skip the write. A successful nearby write clears the saved label from the previous municipality list.

Startup reads one snapshot after DataStore confirms that no [search reset](#search-reset) is pending. A saved radius selects the nearby screen, including when there are no stations. The repository associates offers and unrounded distances with station IDs. Restoration preserves the stored order and timestamp without writing to Room, loading the area selector, requesting location or contacting MIMIT. The original fix age is transient. A later municipality request failure may recover only a matching municipality snapshot.

The nearby ViewModel keeps the price-ordered list as the source for both display orders. Distance sorting uses the original kilometre values before display rounding. Switching order requires no location lookup, MIMIT request or cache update. Room retains price order even when the current display uses distance.

The explicit v2-to-v3 migration rebuilds the parent table with nullable municipality fields. Within the migration transaction it copies stations and offers to temporary tables before replacing the parent, then restores them in dependency order. Existing rows get null radius and distance. A desktop SQLite replay of the migration SQL passed 12 combinations of v1 or v2, absent, empty or populated snapshots, and foreign keys enabled or disabled. It checked rollback, data, schema, integrity and cascades. The owner reported that `LastSearchCacheCheck` passed on Android at `cf02ca5` using disposable v1 and v2 databases.

### Lifecycle and SavedState review

The owner approved [Lifecycle 2.11.1](https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1) to recover two checks skipped by AGP 9.5.3 with Lifecycle 2.9.4. Both detectors are present in the new runtime AAR without the incompatible Kotlin reference. The app uses a [Gradle constraint](https://docs.gradle.org/current/userguide/dependency_constraints.html) on the existing transitive `androidx.lifecycle:lifecycle-runtime` module. This participates in version selection without forcing a version across unrelated configurations. The [runtime metadata](https://dl.google.com/dl/android/maven2/androidx/lifecycle/lifecycle-runtime-android/2.11.1/lifecycle-runtime-android-2.11.1.module) aligns the Lifecycle group. [ViewModel SavedState](https://dl.google.com/dl/android/maven2/androidx/lifecycle/lifecycle-viewmodel-savedstate-android/2.11.1/lifecycle-viewmodel-savedstate-android-2.11.1.module) requests [SavedState 1.4.0](https://developer.android.com/jetpack/androidx/releases/savedstate#1.4.0), up from the previously resolved 1.3.2.

The 16 Lifecycle and five SavedState components are AndroidX releases. All 21 POMs declared Apache-2.0. A targeted public advisory search identified no advisory specific to the two requested runtime versions. The reviewed AARs require at most compile SDK 37.0 and AGP 9.1.0, within the project's existing configuration. No change to the Compose BOM, Gradle wrapper, Android permissions or Room schema is required by these checks.

SHA-256 digests of 21 module files, 11 AARs and two JARs matched the published Google Maven checksums. The binary files also matched their Gradle module sizes and hashes. The files and checksums came from the same publisher. Existing pins remain available for transitive metadata resolution. At `d57a52c` the [strict build and device checks](NOTES.md#lifecycle-verification) passed. The debug dependency model and APK confirmed Lifecycle 2.11.1 and SavedState 1.4.0. All 34 files matched the pinned SHA-256 values in the local Gradle cache.

### Preferences DataStore review

The owner approved `androidx.datastore:datastore-preferences:1.3.0` for the original four [settings](SPEC.md#settings). The activity creates the settings ViewModel with a repository backed by this dependency. [AndroidX release notes](https://developer.android.com/jetpack/androidx/releases/datastore#1.3.0) list the stable release dated 21 October 2026. Its [Google Maven POM](https://dl.google.com/dl/android/maven2/androidx/datastore/datastore-preferences/1.3.0/datastore-preferences-1.3.0.pom) declares Apache-2.0, [compatible with GPLv3](https://apache.org/licenses/GPL-compatibility.html). The [Android guide](https://developer.android.com/topic/libraries/architecture/datastore) describes asynchronous, transactional key-value storage using coroutines and Flow. This fits the small set of preferences without changing Room v3.

**Approved storage boundaries.** Use one DataStore instance for the preferences file in the application’s private `noBackupFilesDir`. The [default preferences directory](https://developer.android.com/reference/kotlin/androidx/datastore/preferences/package-summary) is under `filesDir`. Android [excludes the no-backup directory from Auto Backup](https://developer.android.com/identity/data/autobackup). Limit stored values to the [settings keys](#settings-storage), including the map notice choice in debug and a temporary reset flag. Keep the last complete search in Room and device coordinates in memory. Add no permissions, sensitive data or optional Tink encryption module. Handle preference read and write errors separately from search and cache errors.

**Dependency checks on 12 December 2026.** The review covered Google Maven and Maven Central. [OSV](https://osv.dev/) batch queries returned no matching advisories for the following 23 Maven coordinates at the versions checked.

| Group | Artifacts | Version |
| --- | --- | --- |
| `androidx.datastore` | `datastore`, `datastore-android`, `datastore-core`, `datastore-core-android`, `datastore-core-okio`, `datastore-core-okio-jvm`, `datastore-preferences`, `datastore-preferences-android`, `datastore-preferences-core`, `datastore-preferences-core-android`, `datastore-preferences-proto`, `datastore-preferences-external-protobuf` | 1.3.0 |
| `com.squareup.okio` | `okio`, `okio-jvm` | 3.17.0 |
| `org.jetbrains.kotlinx` | `atomicfu`, `atomicfu-jvm` | 0.28.0 |
| `androidx.tracing` | `tracing`, `tracing-android` | 2.0.1 |
| `androidx.annotation` | `annotation`, `annotation-jvm` | 1.10.0 |
| `androidx.collection` | `collection`, `collection-jvm`, `collection-ktx` | 1.6.0 |

This check covers the named versions only. The [DataStore Android core metadata](https://dl.google.com/dl/android/maven2/androidx/datastore/datastore-core-android/1.3.0/datastore-core-android-1.3.0.module) requests AndroidX Tracing 2.0.1. The [Tracing Android metadata](https://dl.google.com/dl/android/maven2/androidx/tracing/tracing-android/2.0.1/tracing-android-2.0.1.module) requests Annotation 1.10.0 and Collection 1.6.0. The [Tracing release notes](https://developer.android.com/jetpack/androidx/releases/tracing) describe packet flushing fixes in 2.0.4 and 2.0.5. In the 1.3.0 sources, `PreferenceDataStoreFactory` leaves the builder's tracer null and `DataStoreTracer.android.kt` runs the block directly in that case. The app configures no trace driver. Reassess the fixes before enabling in-process tracing.

The reviewed POMs declare Apache-2.0 except for [datastore-preferences-external-protobuf](https://dl.google.com/dl/android/maven2/androidx/datastore/datastore-preferences-external-protobuf/1.3.0/datastore-preferences-external-protobuf-1.3.0.pom), which declares BSD-3-Clause. The five reviewed AAR manifests requested no permissions. The verification metadata adds SHA-256 values calculated independently of Gradle for 23 module files and 13 Android/JVM binaries. Binary hashes matched their module metadata. For 21 module files the hashes matched published SHA-256 files. For the two AtomicFU modules, the bytes matched across both Maven Central endpoints (`repo.maven.apache.org` and `repo1.maven.org`).

**Runtime comparison at `1ca359b`.** The owner generated the debug and release reports. Both resolved identical dependency trees with 153 distinct group and artifact pairs, up from 136 at `f6961ba`. Counts include Material 3, whose version comes from the Compose BOM, and exclude constraint-only entries. The 17 additions were the 12 DataStore modules, two Okio modules, two AtomicFU modules and `tracing-android`. Six existing modules changed versions across Tracing (1.2.0 to 2.0.1), Annotation (1.9.1 to 1.10.0) and Collection (1.5.0 to 1.6.0). No module disappeared. Neither graph contained Tink or unresolved dependencies.

The 23 new or updated coordinates matched the verification metadata additions at `1ca359b`. All 23 cached module files and three cached JARs matched their SHA-256 values. The five AARs downloaded during the first build attempt also matched. Five JARs were still absent from the local Gradle cache.

**Strict verification at `49c9b47`.** The owner's build stopped at `:app:processDebugNavigationResources` on a missing checksum for `collection-ktx-1.4.2.module`. Both runtime reports show `ui-unit-android:1.12.1` requesting 1.4.2 and Gradle selecting 1.6.0. The cached [Google Maven metadata](https://dl.google.com/dl/android/maven2/androidx/collection/collection-ktx/1.4.2/collection-ktx-1.4.2.module) matched a fresh download byte for byte and its [published SHA-256](https://dl.google.com/dl/android/maven2/androidx/collection/collection-ktx/1.4.2/collection-ktx-1.4.2.module.sha256). Only this metadata file was added to verification for 1.4.2. The selected version remains 1.6.0.

**Cache check at `a5e9c7e`.** After the retry, all 24 module files, eight JARs and five AARs added to verification since `f6961ba` were available in Gradle's local cache. Their SHA-256 values matched the committed metadata. The [build retry](NOTES.md#datastore-dependency-checks) succeeded with a 2 GiB heap.

**Debug APK comparison.** The APK grew from 38,372,294 to 39,987,006 bytes (+1,614,712 bytes, 4.21%). These figures cover the entire debug APK. Gradle reported that it could not strip `libandroidx.graphics.path.so` and `libdatastore_shared_counter.so`. Both files were present for arm64-v8a, armeabi-v7a, x86 and x86_64. All eight entries matched the merged debug native libraries byte for byte. ELF inspection found no `.symtab` or `.debug_*` sections.

### Settings storage

`SettingsDataStore.open(context)` lazily creates one [Preferences DataStore](https://developer.android.com/reference/kotlin/androidx/datastore/preferences/core/PreferenceDataStoreFactory) for `settings.preferences_pb` directly in the application's `noBackupFilesDir`. The repository receives the store as a constructor argument. It has no dependency on the search UI or Room. Each setter writes its preference and any required reset flag in one edit.

| Key | Type | Stored values | Default |
| --- | --- | --- | --- |
| `theme` | String | `system`, `light`, `dark` | `system` |
| `use_device_colors` | Boolean | Use the system palette for the active theme | `false` |
| `fuel_id` | Long | Petrol 1, diesel 2, LPG 4, methane 3 | 1 |
| `radius_km` | Int | 5, 10, 15, 20, 50 | 10 |
| `service_mode` | String | Petrol, diesel and methane. Both `x`, self-service `1`, attended `0` | `x` |
| `lpg_service_mode` | String | LPG only. Both `x`, self-service `1`, attended `0` | `0` |
| `search_reset_pending` | Boolean | True until the [search reset](#search-reset) completes | Absent |
| `openfreemap_notice_v1` (debug) | Boolean | Explicit [remembered map choice](#map-notice-preference) | Absent |

The [theme](../app/src/main/java/com/dado/prezzicarburante/ui/theme/Theme.kt) reads light or dark Material 3 colors from Android resources for the current configuration. Missing resources select the green fallback without overwriting the preference. Only the opt-in flag is stored. The app does not read wallpaper images or persist palette values. Neither appearance key participates in search defaults.

The [LPG preset](#lpg-and-methane-service-modes) defaults to attended service, including on older installations. Selecting a preferred fuel leaves both saved modes intact. The Settings service sheet edits the mode for the selected fuel group. The search sheet only updates the current form. Both modes are part of `SearchDefaults`, so switching to LPG in List uses its own saved choice.

Missing, unknown or incorrectly typed values use the corresponding default in memory. Other fields are preserved. Reads never write defaults back. The radius setter rejects unsupported input before writing. A read I/O failure, including a corrupt file, emits `SettingsRead.ReadError` and ends that collection. Collect again to retry. A write I/O failure returns `SettingsWrite.WriteError`. Neither path resets the file. Coroutine cancellation propagates.

The [device check](NOTES.md#settings-repository-checks) uses a separate temporary file in the application cache. Each test store's coroutine job is cancelled and joined before the next instance opens the same file. At `2fe4ce9` the owner reported that both the isolated settings check and the Room check passed. The saved search remained available offline. At `f6329fc` the owner reported that the [settings screen checks](NOTES.md#settings-navigation) passed. The app maps confirmed preferred fuel IDs and service codes to search filters in memory. An explicit search still determines which criteria can be saved to Room. At `2d9e751` the owner confirmed that the [search defaults checks](NOTES.md#search-defaults) passed and preferences persisted.

### Search reset

[Startup coordination](../app/src/main/java/com/dado/prezzicarburante/MainActivity.kt) waits for the initial settings read. Only `Ready` enables [history access](../app/src/main/java/com/dado/prezzicarburante/feature/search/MunicipalitySearchViewModel.kt). On an initial read error the offline catalogue remains usable. Neither form restores a snapshot, the map has no previous rows and a failed municipality request cannot fall back to Room. The error itself leaves the saved search intact. New explicit searches follow the normal saving rules.

A successful settings retry without a pending reset can restore the snapshot once, provided the initial form remains untouched and nearby search is closed. Check access again before publishing a delayed read. A pending reset skips restoration and clears the saved slot, including any search completed before the retry.

Both search models remember the recovered defaults. When history becomes available again, the municipality draft uses its independent fuel and service edit flags. An unedited service field follows the resulting fuel's general or LPG preference. The nearby model keeps an open form intact and uses the recovered defaults for the next form. Recovering a draft leaves Room and DataStore unchanged.

1. `SettingsRepository` compares the decoded preferences before and after the edit. A change to fuel, either service mode or radius sets `search_reset_pending`. Theme, device colors, map notice and same-value edits preserve the search and any pending reset. A failed preference write commits neither change.
2. Once observed, the flag keeps navigation in Settings through subsequent read errors and retries until DataStore confirms it is clear. `SettingsViewModel` serializes the reset with queued writes and reads the latest confirmed preferences. The search models wait for initial restoration, close station details and cancel and join active searches before clearing both forms, the nearby origin and the in-memory snapshot.
3. `LastSearchRepository.clear()` deletes the single Room v3 parent row. Foreign keys cascade to stations and offers. The repository clears its saved criteria. No schema migration is required.
4. Only then does DataStore remove the flag. The two stores have separate transactions. Repeating the deletion is safe if the app stops between them. A failure during clearing or acknowledgement offers “Riprova”. See the [device checks](NOTES.md#search-defaults).

### In-app credits

In the offline [information section](SPEC.md#settings), expand “Prezzi e impianti” for MIMIT or “Comuni e confini” for ISTAT. The MIMIT description distinguishes the [MIMIT open dataset](https://www.mimit.gov.it/it/open-data/elenco-dataset/carburanti-prezzi-praticati-e-anagrafica-degli-impianti) and its IODL 2.0 link from the administrative registries. The ISTAT description summarizes the adaptations listed in the [catalogue](../app/src/main/assets/municipalities/NOTICE.txt) and [boundary](../app/src/main/assets/nearby/NOTICE.txt) notices and links to the [Italian CC BY 4.0 deed](https://creativecommons.org/licenses/by/4.0/deed.it). Each link passes a fixed HTTPS address to an external app only on request. The address contains no search criteria or device location.

## Mapping

The [national basemap experiments](MAP_TRIALS.md) used external OpenStreetMap extracts, PCM1 and vector tiles. The owner ended that work after 2D.6 and selected the online debug map as the first-release target. No national basemap is packaged in this project. The bundled ISTAT selector remains independent.

**Phase 3A provider review, 25 December 2026.** The [OpenFreeMap terms of 19 December](https://openfreemap.org/tos/) allow embedded maps without an availability guarantee. The separate offline download limits do not apply to the current interactive viewer. The [privacy policy of 17 December](https://openfreemap.org/privacy/) identifies OpenFreeMap as an independent controller and Cloudflare as its delivery provider. Access logs omit IP addresses and URLs. Error logs may contain both. Access and error logs are deleted after seven days. Security incident logs may retain IP addresses for up to 30 days.

**Phase 3B.2a, debug disclosure.** The [first-use notice](SPEC.md#map) and expanded Settings row name OpenFreeMap and Cloudflare and explain the IP address and area disclosure when opening or moving the map. Only Settings includes the local summary of the retention periods above. Recheck that wording when the provider changes its policy.

Both views use the same [policy button](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapInformation.kt). Only an explicit tap passes the fixed HTTPS policy URL to the external handler. The browser may contact the provider before map acceptance. The app adds no search parameters or coordinates and the button neither changes consent nor starts a map session. The [native security review](#native-security-review) and release decision remain separate from consent to load a map.

**Consent and recovery at `7d8d5c4`.** Static inspection confirmed that usable results and session or remembered acceptance precede map setup. A failed revocation blocks the preview and offers retry. The SDK guard checks private no-backup storage, sets the ambient cache limit to zero and disables the action journal and SDK logging. Closing the preview cancels tracked requests. These checks do not establish device behaviour or the timing of native calls.

After setup, the 30-second startup check waits for a validated vector tile and a full render event. Startup failure offers retry and return to List. Once the check succeeds, missing tiles after panning may go undetected. Verify loss of connectivity, panning into an unloaded area, reconnection, retry and preservation of the search on a device before release.

### Debug map connectivity

**Phase 3B.3a.** After acceptance, successful session setup and preparation of the local style, [MapPreview](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapPreview.kt) installs the restricted request factory and registers a [default network observer](../app/src/debug/java/com/dado/prezzicarburante/data/map/MapConnectivity.kt) for that foreground interval. Initial metadata failure still uses the startup error screen. Closing the preview on stop, disposal or failure retires the observer, cancels pending warnings, unregisters the callback and clears the displayed state. A registration failure leaves the normal preview path available without this warning.

The existing debug `ACCESS_NETWORK_STATE` permission suffices. The observer checks for an absent default network at registration, then uses [Android network callbacks](https://developer.android.com/develop/connectivity/network-ops/reading-network-state) on the main thread. It retains only the current network handle in memory to ignore events for a replaced network. It requests no location information and sends no probes. Repeated notifications of the same state do not restart the 1.5-second grace period. Both `NET_CAPABILITY_INTERNET` and `NET_CAPABILITY_VALIDATED` are required to clear the [warning](SPEC.md#map).

The observer never reloads the style or issues retries. MapLibre 13.8.0 has its own [network recovery logic](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/default/src/mln/storage/online_file_source.cpp) for outstanding requests classified as connection failures. Network validation alone cannot establish tile recovery. The [offline session checks](../app/src/testDebug/java/com/dado/prezzicarburante/data/map/MapSessionCheck.kt) simulate network identities and control the delay without Android callbacks or sockets.

**Phase 3B.3b.1a, automatic recovery.** The active [request owner](../app/src/debug/java/com/dado/prezzicarburante/data/map/MapLibrePrivacy.kt) controls the SDK-wide [MapLibre.setConnected](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/MapLibre.java#L212-L222) override on the main thread. Absence or loss of the default network sets it to `false` immediately, independently of the warning delay. An unvalidated network alone does not start an override. After a loss, the override stays in place until the current network has both Internet and validation capabilities. Passing `null` restores [system detection](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/net/ConnectivityReceiver.java#L93-L119). Duplicate events and callbacks for a retired owner cannot restart recovery.

On exit or preview failure, the owner blocks new HTTP calls before restoring automatic detection. If the SDK throws during restoration, cleanup can try again at release or the next idle setup. No forced online state, simulated camera gesture, style reload or application retry loop is used. The native [offline-to-online transition](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/src/mln/storage/network_status.cpp#L24-L31) can wake [pending connection failures](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/default/src/mln/storage/online_file_source.cpp#L587-L593). It cannot guarantee that every tile is requested again. The existing tile observer still decides whether the incomplete map warning applies.

### Debug map tile recovery

**Phase 3B.3b.** The [observer](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapTileObserver.kt) subscribes to tile actions, camera changes and idle events before applying the bundled style. It removes its listeners, queued work and tile state when the preview closes. No new HTTP calls, connection probes, cache writes or retry loop are introduced. The [native loader](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/src/mln/tile/tile_loader_impl.hpp) can report a tile error independently of startup failure. A [geometry tile](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/src/mln/tile/geometry_tile.cpp) can mark itself loaded on error. Neither an idle event alone nor Android network validation proves recovery.

The [session tracker](../app/src/debug/java/com/dado/prezzicarburante/data/map/MapRecovery.kt) keeps at most 512 unresolved entries in memory, evicting the oldest insertion first. Identity includes source, canonical tile, world wrap and overscaled zoom. No tile identifiers are logged or saved. A network request starts a 10-second grace period. A reported error shortens it to at most 1.5 seconds from the error. Repeated events cannot postpone the deadline. Cancellation withdraws the entry. A matching network or cache load followed by a completed parse retires a prompt success. For an overdue tile the next idle event must also arrive. Independent tiles cannot clear one another.

Reviews are coalesced over 100 ms and scheduled at the earliest relevant deadline using monotonic uptime. The observer approximates visibility from the projected viewport bounds and the [source zoom rules](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/src/mln/util/tile_cover.cpp). It checks the vector source against the validated metadata and the 256 px relief source below style zoom 7. Lower zoom prefetches are excluded. Camera movement can hide an unresolved warning without marking the tile recovered. Recheck these assumptions if styles or SDK versions change.

This is a best-effort indicator. Rotated or tilted views, world wrapping, missed events, eviction and slow transfers can affect accuracy. It cannot certify pixel coverage or detect missing glyphs and sprites. Recovery depends on the SDK delivering new data. The [session checks](../app/src/testDebug/java/com/dado/prezzicarburante/data/map/MapSessionCheck.kt) simulate events and deadlines, while the [results checks](../app/src/testDebug/java/com/dado/prezzicarburante/feature/map/MapSearchResultsCheck.kt) cover warning priority. Actual event delivery and recovery require device checks.

### Manual debug map reload

**Phase 3B.3c.1.** The [preview](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapPreview.kt) keeps the foreground session, approved style JSON, validated source metadata, network monitor and Compose content identity. The monitor reports initial validation immediately, independently of the delayed network banner. A manual reload requires a loaded preview, reported incomplete tiles, validated Internet and no other reload in progress. A missing network callback leaves this control unavailable.

The current native camera is held in memory for replacement and retry. The preview retires the old tile observer, detaches overlay listeners, blocks and cancels render calls, then stops and destroys the old MapView before mounting its replacement below the same [price overlay](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapPriceOverlay.kt). A fresh restricted call factory uses the same resource policy. The replacement can request map resources again. It skips the initial fit and List focus, retaining the original recentring point and zoom, selection, sheet and measured margins. Closing the preview discards the temporary camera. No new location fix, metadata fetch, station lookup or cache reset is requested.

Each [render attempt](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapRenderAttempt.kt) requires its own validated vector response and full render signal. Retired callbacks cannot complete a replacement. Tile warnings still depend on the new observer. A 30-second timeout ends the busy state and permits another explicit attempt while a partial map can still recover. A native setup failure retires that renderer and retains the camera for retry. The initial startup failure screen remains separate. Actual camera retention and SDK lifecycle timing require device verification.

### Map attribution

Reviewed on 13 December 2026. [OpenFreeMap](https://openfreemap.org/) makes its own credit optional. The [OpenMapTiles design licence](https://github.com/openmaptiles/openmaptiles/blob/master/LICENSE.md) calls for visible credit with a link when using the short project name and recommends a corner for interactive maps. The [OSMF interactive map guidance](https://osmfoundation.org/wiki/Licence/Attribution_Guidelines) accepts adjacent attribution and the short form “© OpenStreetMap” linked to [copyright and ODbL information](https://www.openstreetmap.org/copyright).

The debug app disables the SDK attribution control and provides its own links. The [map](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapScreen.kt) keeps © OpenMapTiles and © OpenStreetMap in a surface at the upper right below the search summary, outside the price label and sheet areas. The [information section](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapInformation.kt) lists all three sources under “Attribuzioni della mappa”. The separate “Mappa online” row observes the [notice decision](#map-notice-preference) and offers revocation. Expanding either row does not start a map session. The links use fixed HTTPS targets on explicit taps. The “Licenze” button in that same Settings entry opens the [offline index](#offline-map-library-notices).

The [offline notice formatter](../app/src/debug/java/com/dado/prezzicarburante/data/map/MapNotices.kt) handles only the plain text and Markdown constructs present in the four original notices. It resolves local reference definitions and retains the attribution lines. The [dialog](../app/src/debug/java/com/dado/prezzicarburante/feature/map/StyleNotices.kt) renders native Compose text without a web view or network fetch. The historical HTTP address in the Liberty wording stays plain text. Review formatting and run `:app:checkMapResourcePolicy` and `python3 tools/check_map_assets.py` when these files change.

#### Offline map library notices

Phase 3B.1a adds eight UTF-8 files to the [debug licence directory](../app/src/debug/assets/map/licenses/). The [asset checker](../tools/check_map_assets.py) pins each final SHA-256 and checks the exact set on disk and optionally in the APK. Phase 3B.1b registers all twelve documents in the debug dialog. The additional files are distribution notices, not an inventory of code reachable on Android. Upstream lists include other platforms and historical dependency versions.

| Asset | Source and handling |
| --- | --- |
| `maplibre-android.txt` | Unchanged [Android 13.8.1 licence](https://github.com/maplibre/maplibre-native/blob/android-v13.8.1/platform/android/LICENSE.md). The first 28 sections of the [core list](https://github.com/maplibre/maplibre-native/blob/android-v13.8.1/LICENSES.core.md) appear together in this document. The last section covers HarfBuzz separately. |
| `harfbuzz.txt` | Unchanged [HarfBuzz 8.2.0 COPYING](https://github.com/harfbuzz/harfbuzz/blob/c1eb66d4159fec311334aee5c0a59384491d3989/COPYING), also found in the core list. |
| `freetype-credit.txt` | Credit using the year in the [2.13.3 README](https://github.com/freetype/freetype/blob/42608f77f20749dd6ddc9e0536788eaad70ea4b5/README), followed by the original [FTL](https://github.com/freetype/freetype/blob/42608f77f20749dd6ddc9e0536788eaad70ea4b5/docs/FTL.TXT). The Android copy uses different FreeType URLs and retains the year placeholder. |
| `native-additional.txt` | Headings and pinned source URLs followed by the notices for Native Base, PMTiles, unordered_dense and jni.hpp. For [MapLibre Tile Specification](https://github.com/maplibre/maplibre-tile-spec/blob/751ebb1837e4fd03c9074b91fce24727013c1868/cpp/CMakeLists.txt), retain the 2024 copyright and refer to the shared Apache text. Its [LICENSE-APACHE](https://github.com/maplibre/maplibre-tile-spec/blob/751ebb1837e4fd03c9074b91fce24727013c1868/LICENSE-APACHE) differs from that text only in whitespace and the filled copyright template. |
| `gestures.txt` | Unchanged [Android Gestures 0.0.4 licence](https://github.com/maplibre/maplibre-gestures-android/blob/0.0.4/LICENSE.md), including the notices for derived code. |
| `maplibre-java.txt` | Project explanation, links to both 6.0.1 POMs and the original [MIT notice](https://github.com/maplibre/maplibre-java/blob/6.0.1/LICENSE). The POMs identify Apache 2.0. Retain both texts without assuming dual licensing. |
| `apache-2.0.txt` | Unchanged [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0.txt) shared by the listed components. |
| `android-components.txt` | Selected Android dependencies from the existing debug lint model, plus the [OkHttp notice](https://github.com/square/okhttp/blob/parent-5.5.1/okhttp/src/jvmTest/resources/okhttp3/internal/publicsuffix/NOTICE) and [MPL 2.0](https://www.mozilla.org/media/MPL/2.0/index.815ca599c9df.txt) for the Public Suffix List. Trailing whitespace was removed. |

**Index and reader (3B.1b).** The [catalogue](../app/src/debug/java/com/dado/prezzicarburante/data/map/MapNotices.kt) groups fixed asset paths. The [dialog](../app/src/debug/java/com/dado/prezzicarburante/feature/map/StyleNotices.kt) keeps the selection and index scroll state separate. Only a selected entry starts a local read on the IO dispatcher. A read failure affects that entry alone. The eight library documents use a lazy list of selectable paragraphs. Their HTTPS annotations preserve visible URLs, including repeated addresses in Markdown. The [offline resource check](../app/src/testDebug/java/com/dado/prezzicarburante/data/map/MapResourcePolicyCheck.kt) compares the index to the text assets, checks the groups and entry order, reconstructs the legal texts with normalized line endings and compares HTTPS occurrences in order. The original formatting checks still apply to the four style and data notices.

**Package verification (3B.1c, `6aebc55`).** All 14 debug map assets matched the recorded SHA-256 values and the source files byte for byte. The eight new licence files added 126,516 bytes before compression and 36,436 bytes of compressed ZIP payload. The six original entries retained their combined compressed size.

| Measurement in bytes | Previous debug APK | Debug APK after 3B.1b | Change |
| --- | ---: | ---: | ---: |
| Entire APK | 104,836,256 | 103,806,793 | −1,029,463 |
| Compressed map assets | 16,298 | 52,734 | +36,436 |

The previous measurement used the local debug APK available before the rebuild. The comparison does not isolate the cause of the overall size decrease. Both current APKs passed ZIP integrity checks. The debug APK contained the notice group and reader in DEX and `libmaplibre.so` for four ABIs. The unsigned release measured 23,755,918 bytes and contained neither `assets/map/` entries nor `libmaplibre.so`.

The existing debug APK and OkHttp Android 5.5.1 AAR contained the same [compiled suffix list](https://github.com/square/okhttp/blob/parent-5.5.1/okhttp/src/androidMain/assets/PublicSuffixDatabase.list) as the upstream tag (SHA-256 `c75ab827afd7ffff59a51b14729c25dbfc3b45237eb40ccf02bec7b7d44304a4`). This comparison does not identify the original list revision. Before distribution, verify corresponding source availability under [MPL 2.0 section 3.2](https://www.mozilla.org/en-US/MPL/2.0/), reconcile the Java metadata with the source headers and check notices against the actual release dependency graph and packaged files.

### Current station directions

The shared detail prefers coordinates from the matching MIMIT detail response and falls back to the selected search result for the same station ID. Both sources must pass the coordinate range checks. An exact zero pair is unavailable for directions, including on the debug map card. Tapping “Indicazioni” passes only the station latitude and longitude to an external maps app through an Android `geo:` intent. The receiving app handles routing under its own permissions and privacy policy. Commit `3475d29` switched URI construction to Core KTX's `toUri()`. The owner [verified the destination](NOTES.md#lifecycle-verification) on the phone at `d57a52c`.

### Planned in-app map

**Review of 12 December 2026.** The initial evaluation covered MapLibre Native, OpenStreetMap data, OpenFreeMap as a replaceable provider, local styles and security. The owner subsequently approved the debug experiment below. External directions remain the only map feature in release builds.

#### Debug map dependency

**Phase 3B.4b, current debug dependency.** The [catalogue](../gradle/libs.versions.toml) selects [MapLibre Android OpenGL 13.8.1](https://github.com/maplibre/maplibre-native/releases/tag/android-v13.8.1). The [MapView change](https://github.com/maplibre/maplibre-native/blob/android-v13.8.1/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/maps/MapView.java#L594-L601) requests a redraw when a TextureView window becomes visible. The AAR manifest matches 13.8.0 byte for byte. All four ABIs remain present. A class signature comparison found removed `featureInfoEnabled` members and a `getFeatureInfoEnabled` getter. The app references none of them. No runtime code, permission or release dependency changed.

**Artifact verification.** Each [Maven Central file](https://repo.maven.apache.org/maven2/org/maplibre/gl/android-sdk-opengl/13.8.1/) matched its SHA-256 sidecar and a second download from [repo1](https://repo1.maven.org/maven2/org/maplibre/gl/android-sdk-opengl/13.8.1/). The 15,975,688-byte AAR also matched its Gradle module metadata. The [strict verification file](../gradle/verification-metadata.xml) replaces the two previous pins for the AAR and module. The POM was checked separately.

| 13.8.1 artifact | SHA-256 |
| --- | --- |
| AAR | `10a85a5b74aa7341820f54dbab870955698374a4165e8e6eeefa7ef5ebc680ea` |
| Gradle module | `49d1c8cc72cd197367dc25f00f3d183058479e5ffc71bf1fc7bf41ab7b007433` |
| POM | `0fdc1e7651b4ef397fbde6169be93c3ad6d228ae9863d4d1dd14d6142dc66d3f` |

**Dependencies.** The POM differs only in the SDK version. Gradle variant metadata matches after excluding artifact file records and normalizing that version. The three API and ten runtime dependency declarations are unchanged. The SDK still requests OkHttp 4.12.0 and the app still selects 5.5.1 explicitly. Using the previous debug lint package model, 36 cached files for 18 related dependencies matched the existing verification pins. OSV returned no matches for those 18 coordinates, the new SDK and the OkHttp 5.5.1 root module. The 3B.4c checks below cover the rebuilt debug package.

**Licences and native components.** The [Android notices](https://github.com/maplibre/maplibre-native/blob/android-v13.8.1/platform/android/LICENSE.md), [core list](https://github.com/maplibre/maplibre-native/blob/android-v13.8.1/LICENSES.core.md) and [Native Base licence](https://github.com/maplibre/maplibre-native/blob/android-v13.8.1/vendor/maplibre-native-base/LICENSE) match 13.8.0 byte for byte. Only the version heading and source URL in `native-additional.txt` changed. Keep both GeoJSON and Turf notices as described in the [offline licence review](#offline-map-library-notices). The changed tinygltf submodule belongs to the glTF plugin. The [standard OpenGL variant](https://github.com/maplibre/maplibre-native/blob/android-v13.8.1/platform/android/MapLibreAndroid/build.gradle.kts#L121-L134) does not enable the separate plugin API. The FreeType, HarfBuzz and RapidJSON revisions and OSV results remain as recorded in the [native security review](#native-security-review).

**Phase 3B.4d, final runtime review at `2955ce4`.** Offline Gradle dependency reports with strict verification resolved both runtime classpaths without failed entries. Debug selects MapLibre OpenGL 13.8.1, GeoJSON and Turf 6.0.1, Gestures 0.0.4, OkHttp Android 5.5.1 and Okio JVM 3.18.1. The SDK request for OkHttp 4.12.0 resolves to 5.5.1. Release uses Okio JVM 3.17.0 and includes neither MapLibre nor OkHttp. This confirms the current release graph independently of the older lint model. A separate SHA-256 check matched 17 cached files for the reviewed MapLibre, OkHttp and Okio versions against the verification metadata. No dependency or distribution changes were made.

**Phase 3B.4c, rebuilt artifacts at `2c48d60`.** The debug lint compile and package models both select OpenGL 13.8.1, OkHttp Android 5.5.1 and Okio JVM 3.18.1. No Vulkan SDK appeared. All 18 dependencies checked in 3B.4b were present at the expected versions. Across 106 debug package coordinates, 212 cached files matched the verification pins, including an archive for every coordinate. The SDK AAR, module and POM matched the three hashes above. The available release lint model predates this upgrade, so the release checks below refer directly to the APK.

| APK | Bytes | ZIP integrity |
| --- | ---: | --- |
| Debug | 115,334,877 | Passed |
| Unsigned release | 23,755,918 | Passed |
| Debug instrumentation (existing artifact) | 586,191 | Passed |

All 14 debug map assets matched the expected hashes in source and APK. The boundary checker verified 7,894 municipalities, the catalogue, notice and uncompressed boundary asset. Debug contains `ACCESS_NETWORK_STATE` and excludes `ACCESS_WIFI_STATE`. The unsigned release contains neither permission, no map assets or MapLibre native libraries, and no MapLibre DEX package references.

The four uncompressed debug copies of `libmaplibre.so` (arm64-v8a, armeabi-v7a, x86 and x86_64) matched the verified 13.8.1 AAR byte for byte. They total 42,050,020 bytes, up 224,992 bytes from 13.8.0. The debug APK is 11,528,084 bytes larger than the [3B.1c measurement](#offline-map-library-notices). Its ZIP contains 12,210,912 bytes between indexed local entries, including 12,208,797 zero bytes. The earlier measurement does not isolate packaging overhead. The full size difference cannot be attributed to the SDK upgrade.

At `2c48d60`, the owner observed a working redraw but lost zoom and open details after backgrounding. [MapPreview](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapPreview.kt) closed on stop and discarded the camera and content. [MapScreen](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapScreen.kt) scoped selection to the content and cleared it on disposal. [MapTab](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapTab.kt) closed a detail when the selection no longer matched. The 13.8.1 redraw fix applies to a surviving TextureView. The phone result alone cannot distinguish that path from creation of a new view.

**Step 2A, 12 December 2026.** Use the existing app on `feature/map`. The [version catalogue](../gradle/libs.versions.toml) selects `org.maplibre.gl:android-sdk-opengl:13.8.0` via [debugImplementation](../app/build.gradle.kts). OpenGL ES avoids requiring Vulkan. The proposed `AndroidView` integration fits the current compile SDK and keeps the existing Compose BOM. OkHttp 4.12.0 enters the expected runtime graph through MapLibre. No direct HTTP dependency, SDK initialization, map assets, UI or provider traffic are part of this step. Keep the release variant free of MapLibre.

**Verification inputs.** At `8c4c824` the [strict verification file](../gradle/verification-metadata.xml) retained the previous 756 SHA-256 values and added 27 for the 13 expected components below and the Gson parent POM. Nine published Gradle module files matched their SHA-256 sidecars. Each of the nine corresponding archives matched its module metadata. For Gson and its parent, Loader, ViewPager and CustomView, the nine remaining files matched the repository SHA-1 sidecars and produced identical SHA-256 values on a second download via the Google-hosted Central mirror or an alternate Google Maven path. These comparisons check consistency across downloads, not independent publisher identity. Gradle uses SHA-256 throughout.

**First strict build.** Gradle also needed ten module files, six POMs and the `lifecycle-viewmodel:2.11.1` AAR. The original pins covered only the module file for that coordinate. All 17 cached files matched fresh downloads from Google Maven or Maven Central by SHA-256. Eleven also matched published SHA-256 sidecars. For the other six, the repository SHA-1 sidecar matched and a second download from an alternate path or mirror yielded the same SHA-256. The 17 additional SHA-256 pins preserve all 783 existing values and the verification policy. Metadata can cover versions considered during resolution. Confirm the selected runtime versions in the [owner checks](NOTES.md#map-review).

**Kotlin JAR verification.** At `397eed8` Gradle also requested the JARs for [kotlin-stdlib-jdk7](https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/kotlin-stdlib-jdk7/1.8.21/) and [kotlin-stdlib-jdk8](https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/kotlin-stdlib-jdk8/1.8.21/). Only their 1.8.21 POMs were pinned. Both JARs matched Maven Central, its SHA-1 sidecars and the Google-hosted Central mirror. Each contains only a manifest and a Java 9 module descriptor. The two new SHA-256 pins bring the step 2A total to 46. All 46 match the local cache.

**Permissions.** The [debug manifest](../app/src/debug/AndroidManifest.xml) explicitly retains `ACCESS_NETWORK_STATE` for connectivity changes and uses [manifest merging](https://developer.android.com/build/manage-manifests) to remove `ACCESS_WIFI_STATE`. Of the nine new AAR manifests examined, only MapLibre OpenGL declares permissions. It lists Wi-Fi hardware as optional. None of the nine manifests declares application components. Existing location permissions and their usage remain unchanged.

A static search across 549 MapLibre classes in `classes.jar` and four copies of `libmaplibre.so` found no direct Wi-Fi API references. [ConnectivityReceiver](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/net/ConnectivityReceiver.java) uses `ConnectivityManager`. Test reconnection on device once the map exists.

**Debug package at `c846f9a`.** The debug lint package model contained all 13 reviewed coordinates below, including OpenGL 13.8.0 and both LiveData artifacts at 2.11.1. AAPT2 confirmed `ACCESS_NETWORK_STATE`, `INTERNET` and both existing location permissions in the APK. `ACCESS_WIFI_STATE` was absent. The owner confirmed that the [release runtime graph](NOTES.md#map-review) contains no MapLibre entries.

The debug APK measured 84,730,149 bytes (80.80 MiB). Its four uncompressed copies of `libmaplibre.so` occupied 41,825,028 bytes (39.89 MiB) across arm64-v8a, armeabi-v7a, x86 and x86_64. Each matched the corresponding file in the verified AAR byte for byte. Gradle reported that it packaged this library, `libandroidx.graphics.path.so` and `libdatastore_shared_counter.so` without stripping them. Inspection of all twelve ELF files found no `.debug*`, `.zdebug*` or `.symtab` sections. These sizes describe this debug APK only.

**Size estimate.** The ARM64 copy of MapLibre occupies 11,072,808 bytes. Subtracting the other three MapLibre binaries from the measured debug APK leaves 53,977,929 bytes (53.98 MB), holding all other entries and packaging overhead constant. This is an illustration of the cost of supporting multiple architectures. No ABI filter or [per-ABI split](https://developer.android.com/build/configure-apk-splits) is configured. The project still plans a single APK. Measure a release build with the intended map features and evaluate [R8 and resource shrinking](https://developer.android.com/topic/performance/app-optimization/enable-app-optimization) before predicting its download size.

#### Renderer and dependency comparison

The review used release sources and inspected published Android archives in memory. The project uses min SDK 35, compile SDK 37.0, AGP 9.5.3, Gradle 9.8.1 and Compose BOM 2026.09.00.

| Candidate | Published Android requirements | Trade-off |
| --- | --- | --- |
| [MapLibre Compose 0.21.0](https://github.com/maplibre/maplibre-compose/releases/tag/v0.21.0) | min SDK 24, minimum compile SDK 37.2, BSD-3-Clause | Declarative camera, layers and clustering. Android support is [beta](https://maplibre.org/maplibre-compose/). This release uses Native FFI, brings additional Compose dependencies and would reopen the deferred SDK upgrade. |
| [MapLibre Native 13.8.0](https://github.com/maplibre/maplibre-native/releases/tag/android-v13.8.0) via [AndroidView](https://developer.android.com/develop/ui/compose/migrate/interoperability-apis/views-in-compose) | min SDK 23, minimum compile SDK 34, BSD-2-Clause | Fits the current SDK levels. The app would manage `MapView` lifecycle, cleanup on tab changes, camera state, rotation and style reloads. Keep controls and station cards in Compose. |

The default Vulkan AAR requires Vulkan 1.0 and measured 18,755,312 bytes. The [OpenGL ES variant](https://maplibre.org/maplibre-native/android/examples/artifacts/) measured 15,891,139 bytes, includes four ABIs and avoids that hardware requirement. These are archive sizes. APK growth and performance are unmeasured. Prefer OpenGL ES for the initial evaluation. Use the existing search ViewModels, a local GeoJSON source keyed by MIMIT station ID, price labels and [native clustering](https://maplibre.org/maplibre-native/android/examples/styling/circle-layer/). Keep the provider configuration separate from searches, Room v3 and DataStore.

**Dependency estimate.** Comparing published POMs and Gradle module files with the existing debug lint model identified these 13 candidate additions. The [OpenGL AAR](https://repo.maven.apache.org/maven2/org/maplibre/gl/android-sdk-opengl/13.8.0/) SHA-256 was `847e0bc7149254965064440f617c5a9c317dbd899870c8a77fb628ef3190d041`. Nine archives matched SHA-256 values in their publisher's module metadata. Four lacked module metadata. No Play Services, Firebase, advertising or analytics dependency was identified in this review.

| Group | Artifacts | Version | Licence |
| --- | --- | --- | --- |
| org.maplibre.gl | android-sdk-opengl | 13.8.0 | BSD-2-Clause |
| org.maplibre.gl | android-sdk-geojson, android-sdk-turf | 6.0.1 | [Apache-2.0 in POMs, MIT in source tag](#offline-map-library-notices) |
| org.maplibre.gl | maplibre-android-gestures | 0.0.4 | BSD-2-Clause |
| com.google.code.gson | gson | 2.10.1 | Apache-2.0 |
| com.squareup.okhttp3 | okhttp | 4.12.0 via MapLibre in step 2A, [5.5.1 resolved in step 2C.1](#debug-okhttp-dependency) | Apache-2.0 |
| com.jakewharton.timber | timber | 5.0.1 | Apache-2.0 |
| androidx.fragment | fragment | 1.8.9 | Apache-2.0 |
| androidx.loader, androidx.viewpager, androidx.customview | loader, viewpager, customview respectively | 1.0.0 | Apache-2.0 |
| androidx.lifecycle | lifecycle-livedata, lifecycle-livedata-core-ktx | 2.11.1 expected through alignment | Apache-2.0 |

The reviewed licences allow GPLv3 distribution with their notices retained. Check the [Android notices](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/LICENSE.md) alongside the [core notices](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/LICENSES.core.md). The Android list omits the HarfBuzz entry present in the core list. Include [HarfBuzz's copyright and permission notice](https://github.com/harfbuzz/harfbuzz/blob/c1eb66d4159fec311334aee5c0a59384491d3989/COPYING) and the [FreeType acknowledgement](https://github.com/freetype/freetype/blob/42608f77f20749dd6ddc9e0536788eaad70ea4b5/docs/FTL.TXT). The JSON licence mentioned in the RapidJSON notice concerns its test directory. [MapLibre uses the include directory](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/vendor/rapidjson.cmake).

#### Native security review

**Phase 3B.4a, 25 December 2026, option C.** At `840acac` the owner explicitly accepted the residual FreeType risk identified below for the planned public release with the current mitigations. This extends the earlier debug-only acceptance. Retain the verified local styles without external font faces, restricted HTTPS requests for approved PBF glyph ranges, response limits and redirect rejection. The reviewed path reduces exposure to complete fonts. The vulnerable code remains present and its unreachability has not been established. Reassess any new findings or changes to these controls. Repeat the review before distribution and obtain separate owner approval to publish.

**Artifact and advisory checks.** The cached 13.8.0 OpenGL AAR matched the pinned SHA-256. All four copies of `libmaplibre.so` in the existing debug APK matched their AAR counterparts byte for byte. All 14 map assets matched in source and APK. The [13.8.0](https://github.com/maplibre/maplibre-native/tree/android-v13.8.0/vendor), [13.8.1](https://github.com/maplibre/maplibre-native/tree/android-v13.8.1/vendor) and [upstream main](https://github.com/maplibre/maplibre-native/tree/3541dcac6e031d277d4e0deda83be46946873d4c/vendor) source trees pinned the same native revisions. The targeted OSV check found no matches for 17 Maven coordinates including both SDK versions. Commit queries reproduced the three FreeType and four HarfBuzz matches in the table below and none for RapidJSON. The HarfBuzz findings remain unlikely to apply under the reviewed build flags. Separate queries for [FreeType 2.15.0](https://github.com/freetype/freetype/tree/VER-2-15-0) and [HarfBuzz 15.2.0](https://github.com/harfbuzz/harfbuzz/releases/tag/15.2.0) returned no matches. Neither revision is bundled in the selected SDK. These checks used existing artifacts and public metadata without a new Gradle resolution.

**SDK decision.** The owner selected [Android OpenGL 13.8.1](https://github.com/maplibre/maplibre-native/releases/tag/android-v13.8.1) for the TextureView redraw fix when a window becomes visible again. FreeType and HarfBuzz are linked statically and this update leaves the reviewed risks unchanged. The [3B.4b update](#debug-map-dependency) records the artifact checks and new pins. Keep the map debug-only through 3B. See the [handoff](NOTES.md#current-handoff) for the release branch plan.

**Phase 3A, 25 December 2026.** The owner accepted residual FreeType risk on 12 December solely for the debug experiment. At `7d8d5c4`, the [OpenGL 13.8.0 AAR](https://repo.maven.apache.org/maven2/org/maplibre/gl/android-sdk-opengl/13.8.0/) matched the SHA-256 above. The latest stable Android version found in [Maven Central](https://repo.maven.apache.org/maven2/org/maplibre/gl/android-sdk-opengl/maven-metadata.xml) was [13.8.1](https://github.com/maplibre/maplibre-native/releases/tag/android-v13.8.1). Its [vendor tree](https://github.com/maplibre/maplibre-native/tree/android-v13.8.1/vendor), 13.8.0 and upstream main all pinned the same FreeType, HarfBuzz and RapidJSON revisions listed below. Updating to 13.8.1 alone would leave all seven OSV matches unchanged. The Maven queries for the map dependencies and selected additional coordinates returned no matches. This was a targeted check without a fresh Gradle dependency resolution.

**Exposure in debug.** Both local style digests matched. The active Liberty style specifies PBF glyph ranges and declares no external font faces. The [native glyph manager](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/src/mln/text/glyph_manager.cpp) handles glyph ranges and complete font faces separately. The restricted HTTPS client only allows reviewed OpenFreeMap paths, including specific Noto Sans PBF ranges. It rejects full font downloads and redirects. These implemented controls reduce exposure. Structural response checks cannot establish that vulnerable native code is unreachable.

**Licence gap at `7d8d5c4`.** The four original offline notices cover map data and styles. Inspection found no complete native notice set in the app assets, the OpenGL AAR or its classes archive. Reconcile the Android and core notices linked above, including the HarfBuzz permission notice and FreeType acknowledgement, before distribution.

Before distributing any build containing MapLibre publicly, check the latest stable SDK, identify the native revisions in the selected build, rerun advisory checks for both Maven and native components, and reassess reachability and available fixes. Record the evidence, remaining risks, results of network and storage tests, licence notices and provider terms. Keep distribution blocked until the owner reviews the findings and explicitly approves the decision. Debug approval does not carry over to release.

[OSV batch queries](https://google.github.io/osv.dev/post-v1-querybatch/) returned no matches for the 13 Maven coordinates. A separate query by the [pinned source commits](https://github.com/maplibre/maplibre-native/tree/android-v13.8.0/vendor) returned three advisories for FreeType 2.13.3 (`42608f77`), four for HarfBuzz 8.2.0 (`c1eb66d4`) and none for RapidJSON (`27c3a8dc`). Maven results alone miss libraries linked into `libmaplibre.so`. The table assesses build configuration and published advisories. It cannot establish runtime exposure on a device.

| Advisories | Assessment for the reviewed Android configuration |
| --- | --- |
| [CVE-2026-23865](https://osv.dev/vulnerability/CVE-2026-23865), [CVE-2026-50811](https://osv.dev/vulnerability/CVE-2026-50811) | FreeType variable font handling. TrueType support is included and variable font support enabled. Potentially applicable when processing complete fonts. |
| [CVE-2026-95512](https://osv.dev/vulnerability/CVE-2026-95512) | FreeType CID font loading. The [FreeType build](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/vendor/freetype.cmake) includes the CID driver. Keep this risk open. |
| [CVE-2026-113679](https://osv.dev/vulnerability/CVE-2026-113679), [CVE-2026-113680](https://osv.dev/vulnerability/CVE-2026-113680) | HarfBuzz experimental WebAssembly support. The [build configuration](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/vendor/harfbuzz.cmake) shows no enabling flag or WebAssembly runtime. Unlikely to apply. |
| [CVE-2026-22693](https://github.com/harfbuzz/harfbuzz/security/advisories/GHSA-xvjr-f2r9-c7ww), [OSV-2023-930](https://osv.dev/vulnerability/OSV-2023-930) | HarfBuzz font subsetting. The target compiles `harfbuzz.cc` and omits the separate [subset library](https://github.com/harfbuzz/harfbuzz/blob/c1eb66d4159fec311334aee5c0a59384491d3989/src/harfbuzz-subset.cc). Unlikely to apply. |

The referenced fixes are ancestors of [FreeType 2.15.0](https://github.com/freetype/freetype/tree/VER-2-15-0) and [HarfBuzz 15.2.0](https://github.com/harfbuzz/harfbuzz/releases/tag/15.2.0). MapLibre Android 13.5.5, 13.7.1, 13.8.0 and [main at 0e98316e](https://github.com/maplibre/maplibre-native/tree/0e98316e4da449236147ed563e61593661fe83f7/vendor) still reference the same older revisions. A Gradle constraint cannot replace statically linked code. Waiting for an updated SDK remains an option. Maintaining a custom native build would add toolchain, reproducibility and update work. Local styles reduce exposure to full font downloads while leaving the underlying library versions unchanged. Recheck advisories and available releases before adoption and distribution.

#### Bundled style review

The [OpenFreeMap style repository](https://github.com/hyperknot/openfreemap-styles/tree/006ea5796803ba2df4330888836cb0a8f17473b4) publishes JSON templates. Both parsed locally in memory. Sizes and hashes below cover the original files before any substitution. Neither declares [`font-faces`](https://maplibre.org/maplibre-style-spec/font-faces/). Both specify [PBF glyphs](https://maplibre.org/maplibre-style-spec/glyphs/).

| Template | Bytes | Layers | Noto Sans variants | SHA-256 |
| --- | ---: | ---: | --- | --- |
| [Liberty](https://github.com/hyperknot/openfreemap-styles/blob/006ea5796803ba2df4330888836cb0a8f17473b4/styles/liberty/style.json) | 70,501 | 111 | Regular, Bold, Italic | `e6656627d04035c9c8ac04397d260b9a74ebdb69543dce7578668be246797c00` |
| [Dark](https://github.com/hyperknot/openfreemap-styles/blob/006ea5796803ba2df4330888836cb0a8f17473b4/styles/dark/style.json) | 32,803 | 47 | Regular | `e92aaac9b9fc01f5e94fca1ae726d491efef737874160e90fce796713373c392` |

The two templates total 103,304 bytes before compression. Bundling them allows review of every style change before an app update. The trade-off is that changes to provider paths or design may require a new APK. The [upstream README](https://github.com/hyperknot/openfreemap-styles/blob/006ea5796803ba2df4330888836cb0a8f17473b4/README.md) describes Dark as unfinished. Check label coverage, contrast and marker legibility in both themes before committing to this pairing.

**Redistribution.** The licences permit adaptation and redistribution subject to the following notices. Preserve the provenance of each asset separately from the GPL-3.0-or-later application. Keep full notices available offline in the distribution and record the source revision, modifications and resulting checksums for every update.

- Retain the [repository MIT notice](https://github.com/hyperknot/openfreemap-styles/blob/006ea5796803ba2df4330888836cb0a8f17473b4/LICENSE.md) for Zsolt Ero and both styles' BSD-3-Clause notices, conditions and disclaimers. Avoid any suggestion of endorsement.
- [Liberty](https://github.com/hyperknot/openfreemap-styles/blob/006ea5796803ba2df4330888836cb0a8f17473b4/styles/liberty/LICENSE.md) credits Mapbox Open Styles and OSM Bright under [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) and OpenMapTiles design under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Preserve both credits and the OSM Liberty attribution.
- [Dark](https://github.com/hyperknot/openfreemap-styles/blob/006ea5796803ba2df4330888836cb0a8f17473b4/styles/dark/LICENSE.md) credits MapTiler.com and OpenMapTiles contributors, and CartoDB Basemaps by Stamen and Paul Norman for CartoDB Inc. Preserve the CC BY 4.0 design and CC BY 3.0 predecessor credits. Link the licences and identify changes to each style.
- Keep [map attribution](#map-attribution) visible with local styles and detailed design credits accessible from the map credits in Settings. Keep the MIMIT overlay and its IODL 2.0 credits separate.
- The repository identifies Noto Sans under SIL OFL 1.1, Maki icons under CC0 and the arrow and Natural Earth data as public domain. The inherited Liberty notice mentions Roboto, but the reviewed templates request Noto Sans. Review individual rights again before bundling any fonts, glyphs, sprites or map data.

#### Debug style assets

**Step 2B.** The owner approved bundling local styles and notices for debug only. The five upstream files matched the Git blob IDs in [revision 006ea579](https://github.com/hyperknot/openfreemap-styles/tree/006ea5796803ba2df4330888836cb0a8f17473b4). Both input templates matched the [original SHA-256 values](#bundled-style-review). The project replaces each `__TILEJSON_DOMAIN__` with `tiles.openfreemap.org` before packaging. In Dark only, the project removes the unused `ne2_shaded` raster source so the style declares only resources used by its layers. All 158 layer definitions and their order match upstream.

| Debug asset | Bytes | SHA-256 after adaptation |
| --- | ---: | --- |
| [Liberty](../app/src/debug/assets/map/liberty.json) | 70,509 | `906a856a240ce1d4c5a6398e3870d7a2c3b56d66c7f108c0bbc2284f16915aa5` |
| [Dark](../app/src/debug/assets/map/dark.json) | 32,616 | `b5f9316a0ac354903a0bdb927c56b3fbadd7f6f75f61bc77d4ac45f65a88eb4f` |

Both JSON files parse as style version 8 with unique layer IDs, valid source references and the reviewed Noto Sans stacks. They declare only the HTTPS endpoints for `/planet`, PBF glyphs, the sprite base and Liberty's raster tiles. Neither declares complete fonts or unresolved host placeholders. The styles still require online resources. These static checks cannot enforce the runtime policy, validate future TileJSON responses or establish Android rendering support.

The [credit notice](../app/src/debug/assets/map/NOTICE.txt) records the source revision, modifications, design credits, licence links and data attribution. It accompanies the full [repository](../app/src/debug/assets/map/licenses/openfreemap-styles.txt), [Liberty](../app/src/debug/assets/map/licenses/liberty.txt) and [Dark](../app/src/debug/assets/map/licenses/dark.txt) notices. Only trailing spaces in the Dark notice were removed. The six files total 115,338 bytes before compression. No tiles, glyphs, fonts or sprites are included. Visible credits and access to the notices are [requirements for the map UI](SPEC.md#map).

**APK verification at `5806686`.** All six entries matched the reviewed SHA-256 values and the source files byte for byte. Their compressed payload totalled 16,298 bytes. The debug APK measured 84,747,233 bytes, an increase of 17,084 bytes over the [step 2A APK](#debug-map-dependency).

Run `python3 -B tools/check_map_assets.py` offline to verify the exact file set and SHA-256 values. The [checker](../tools/check_map_assets.py) also supports [APK verification](NOTES.md#debug-style-checks). For updates, review the upstream revision, licences, resource URLs, sources, fonts and layer changes before refreshing the recorded hashes. The checker verifies reviewed bytes independently of Gradle dependency verification.

#### Debug OkHttp dependency

**Step 2C.1, 12 December 2026.** The owner approved [OkHttp 5.5.1](https://github.com/square/okhttp/tree/parent-5.5.1) for debug after the initial 4.12.1 attempt at `bf06f4b`. The [version catalogue](../gradle/libs.versions.toml) keeps the multiplatform coordinate `com.squareup.okhttp3:okhttp`. Gradle selects its Android variant via module metadata. The [MapLibre module](https://repo.maven.apache.org/maven2/org/maplibre/gl/android-sdk-opengl/13.8.0/android-sdk-opengl-13.8.0.module) requests OkHttp 4.12.0 at runtime. The step 2B model included it in the packaged dependencies only. Declaring it directly with `debugImplementation` makes `Call.Factory` available for the future [MapLibre HTTP factory](https://maplibre.org/maplibre-native/android/api/-map-libre%20-native%20-android/org.maplibre.android.module.http/-http-request-util/set-ok-http-client.html). MIMIT continues to use Ktor's Android engine.

The [OkHttp 4.x changelog](https://github.com/square/okhttp/blob/master/docs/changelogs/changelog_4x.md) records the 22 October 2026 patch blocking eight [compromised eMudhra intermediates](https://groups.google.com/a/mozilla.org/g/dev-security-policy/c/0R3XLJL6FuE/m/0XofdebrAAAJ). This matters on AOSP devices where the project cannot assume that Google Play Services delivered the block. The patch keeps the SDK's 4.x API series. OSV returned no Maven matches for either OkHttp version during this review. The certificate issue was identified through the upstream release notes.

The [4.12.0](https://repo.maven.apache.org/maven2/com/squareup/okhttp3/okhttp/4.12.0/) and [4.12.1](https://repo.maven.apache.org/maven2/com/squareup/okhttp3/okhttp/4.12.1/) POMs declare Apache-2.0. Both module files request Okio 3.6.0 and Kotlin stdlib JDK8 1.8.21 for API and runtime. The previous debug model selected Okio JVM 3.17.0. Both JARs and module files matched their published SHA-256 sidecars. JAR sizes and hashes also matched the API and runtime metadata from the same publisher.

**Migration rationale.** The [5.5.1 release](https://github.com/square/okhttp/blob/parent-5.5.1/CHANGELOG.md) retains the eMudhra fix. Migrating before writing the map client avoids a later API migration. The app does not opt into ECH or change TLS settings. Static comparison found all 26 directly referenced OkHttp member signatures across nine classes used by MapLibre 13.8.0 in the 5.5.1 Android archive. Runtime compatibility still needs a rendering test.

**Android integration.** The [Android AAR](https://repo.maven.apache.org/maven2/com/squareup/okhttp3/okhttp-android/5.5.1/) requires min SDK 21 and compile SDK 37. It declares the existing Internet permission and adds [PlatformInitializer](https://github.com/square/okhttp/blob/parent-5.5.1/okhttp/src/androidMain/kotlin/okhttp3/internal/platform/PlatformInitializer.kt) to the existing non-exported AndroidX Startup provider. Keep the default initializer. It registers the application context and does not request map data. Map loading must still wait for the user's action and the first-use notice.

The Android variant requests [Okio 3.18.1](https://repo.maven.apache.org/maven2/com/squareup/okio/okio/3.18.1/) and [AndroidX Startup 1.2.0](https://developer.android.com/jetpack/androidx/releases/startup#1.2.0). The previous debug model selected 3.17.0 and 1.1.1 respectively. Check the shared Okio change with DataStore on device. The reviewed modules declare Apache-2.0. OSV returned no Maven matches for the eight coordinates reviewed for this update. The MapLibre native security review remains mandatory.

**Strict verification.** The local report at `bf06f4b` identified a missing [Kotlin JDK7 1.9.10 POM](https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/kotlin-stdlib-jdk7/1.9.10/). Its cached SHA-256 matched Maven Central and the Google-hosted Central mirror. The [verification file](../gradle/verification-metadata.xml) adds 11 SHA-256 values including this POM, seven module files, two AARs and one JAR. The nine Central files matched the repository SHA-1 sidecars and produced identical SHA-256 values from the mirror. Both Google Maven files matched published SHA-256 sidecars. All three archives matched the sizes and hashes in the module metadata. The Android module names the downloaded `okhttp-android-5.5.1.aar` file `okhttp.aar` for verification.

**Resolution at `2684bc1`.** The [owner's dependency reports](NOTES.md#debug-okhttp-checks) confirmed OkHttp 5.5.1 on both debug classpaths. The local debug lint model confirmed `okhttp-android:5.5.1`, Okio JVM 3.18.1 and Kotlin stdlib 2.5.0 on both, plus Startup 1.2.0 at runtime. Ten of the eleven new verification entries matched files in the local Gradle cache, including the Kotlin JDK7 POM. The remaining entry covers Kotlin stdlib 2.1.21 module metadata, which was absent from this cache.

The debug APK measured 85,000,264 bytes, up 253,031 bytes from step 2B. Its manifest contains one non-exported AndroidX Startup provider with one OkHttp initializer entry. The initializer class is present in DEX. AAPT2 confirmed the same Android permissions as in step 2A, including network state and excluding Wi-Fi state. All six map assets matched the reviewed bytes. The [clean-install device checks](NOTES.md#debug-okhttp-checks) covered both instrumentation suites and settings persistence across reopening. Retention across an update and offline restoration remain unverified for this revision.

#### Debug map resource policy

**Step 2C.2, 13 December 2026.** The [debug policy](../app/src/debug/java/com/dado/prezzicarburante/data/map/MapResourcePolicy.kt) checks method and URL offline. It accepts only `GET` and the literal origin `https://tiles.openfreemap.org` with implicit or explicit port 443. Exact path matching rejects credentials, queries, fragments, dot segments, unexpected escapes and remote styles. The 128-character limit covers all reviewed URLs. The policy never resolves a host or opens a connection.

Only the metadata loader may request `/planet`. A separate policy for each style and tile version accepts the [observed template](#openfreemap-desktop-check) with a variable version of eight digits, an underscore, six digits and `_pt`. This is a format check. It makes no claim about the date or freshness of the data. A changed format or zoom bounds outside 0–14 require review. The policy rejects everything except the following resources.

| Resource | Accepted paths and limits |
| --- | --- |
| Vector tiles | `/planet/{version}/{z}/{x}/{y}.pbf` for the selected version and validated zoom interval only |
| Liberty relief | `/natural_earth/ne2sr/{z}/{x}/{y}.png` at zoom 0–6, never for Dark |
| Sprites | `/sprites/ofm_f384/ofm` with optional `@2x` followed by `.json` or `.png` |
| Glyphs | `/fonts/{fontstack}/{range}.pbf` for Noto Sans Regular in both styles, plus Bold and Italic in Liberty. Spaces must be encoded as `%20`. |

Both tile types require unsigned decimal coordinates without leading zeros and with each axis below 2 raised to the zoom level. [MapLibre Native 13.8.0](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/src/mln/storage/resource.cpp) encodes the font stack and uses 16-bit range endpoints. The policy permits only aligned [blocks of 256 code points](https://maplibre.org/maplibre-style-spec/glyphs/). It denies full font URLs even though MapLibre uses the same resource kind for both. URL checks cannot establish what bytes a server will return or resolve the [native security risks](#native-security-review).

The [offline policy check](NOTES.md#debug-map-resource-checks) passed at `13b125a` according to the owner. Check original strings before URL normalization wherever available. A normalized URL cannot reveal all earlier spellings. The [first-use notice](SPEC.md#map) must precede even the metadata request.

#### Debug map HTTP client

**Step 2C.3, 13 December 2026.** The [client](../app/src/debug/java/com/dado/prezzicarburante/data/map/MapHttpClient.kt) uses the existing debug OkHttp dependency separately from MIMIT. No request to OpenFreeMap was made during this step. The [debug preview](#debug-map-preview) now calls it only after the notice and privacy checks.

The metadata call is cancellable and accepts only `GET /planet`. The [parser](../app/src/debug/java/com/dado/prezzicarburante/data/map/MapPayload.kt) reads UTF-8 JSON with a nesting limit of 32. It requires TileJSON 3.0.0, an absent or `xyz` scheme, one string template and integer zoom bounds. The [URL policy](#debug-map-resource-policy) checks the original template before normalization. Only the template and zoom bounds are retained for the local vector source. Provider attribution HTML and unrelated fields are ignored. Rendering must use the reviewed credits and this validated source instead of requesting the metadata again.

[MapLibre's Android adapter](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/module/http/HttpRequestImpl.java) already parses URLs before invoking the factory and buffers entire response bodies. The rendering client checks the serialized URL and method against the session policy before transport. It rejects request bodies and headers other than the SDK's User-Agent and conditional validators. It discards all three, rebuilds a GET with the fixed User-Agent `PrezziCarburante-MapPreview` and does not forward tags, cookies, credentials or partial requests. No HTTP cache or logging interceptor is configured. The provider can still see the public IP address and viewed area.

Both clients share a dispatcher limited to four asynchronous requests. The timeouts are 10 seconds for connection, 15 for reads and 30 for a call. Standard TLS verification stays in place. Redirects and retries on connection failure are disabled. The network interceptor rejects non-200 responses before [OkHttp follow-ups](https://github.com/square/okhttp/blob/parent-5.5.1/okhttp/src/commonJvmAndroid/kotlin/okhttp3/internal/http/RetryAndFollowUpInterceptor.kt). The application interceptor checks for a complete 200 response at the requested URL. It checks the media type, rejects residual encodings and reads at most the limit plus one byte to detect overflow after [transparent gzip decoding](https://github.com/square/okhttp/blob/parent-5.5.1/okhttp/src/commonJvmAndroid/kotlin/okhttp3/internal/http/BridgeInterceptor.kt). An available decoded Content-Length must match. Only a bounded body and its media type pass to the SDK.

| Response | Required media type | Decoded limit | Additional checks |
| --- | --- | ---: | --- |
| TileJSON | `application/json` | 128 KiB | Session fields described above |
| [Sprite index](https://maplibre.org/maplibre-style-spec/sprite/) | `application/json` | 512 KiB | Nonempty index, coordinates and dimensions within 2048 pixels, scale 1 or 2 |
| Sprite or relief | `image/png` | 1 MiB | [PNG](https://www.w3.org/TR/png-3/) signature, chunk boundaries, CRCs, image data and end marker. Maximum side 2048 pixels for sprites and 1024 for relief |
| [Vector tile](https://github.com/mapbox/vector-tile-spec/blob/master/2.1/vector_tile.proto) | `application/vnd.mapbox-vector-tile` | 2 MiB | Length-delimited layer records |
| [Glyphs](https://github.com/mapbox/glyph-pbf-composite/blob/master/proto/glyphs.proto) | `application/x-protobuf` | 1 MiB | Length-delimited font stack records |

These are provisional client limits based on the [desktop sample](#openfreemap-desktop-check). Several sample lengths were unknown. The [offline checks](NOTES.md#debug-map-http-checks) use synthetic responses. Verify real formats and limits during an approved trial. Empty tiles and unsupported responses currently fail closed. PNG and protobuf checks cover outer structure only. They neither decode compressed pixels nor validate nested protobuf fields. The [native security review](#native-security-review) remains mandatory before public distribution.

#### Debug map storage and logging review

**Step 2C.4, 13 December 2026.** The cached MapLibre 13.8.0 Android archive matched the pinned SHA-256. All four native libraries reference `mbgl-offline.db`. The following findings concern the pinned implementation. No SDK initialization or device storage inspection was performed during this review.

- [MapLibre.getInstance](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/MapLibre.java) initializes the file source. [FileSource](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/storage/FileSource.java) caches the first selected directory in the process. A writable path saved by the SDK takes precedence over the default. The [native constructor](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/cpp/file_source.cpp) uses that directory for SQLite temporary files and the database. A later successful path change cannot prove that the original directory stayed untouched. Android [excludes the no-backup directory](https://developer.android.com/identity/data/autobackup) from Auto Backup.
- [OfflineManager](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/offline/OfflineManager.kt) asks the SDK to remove the legacy `mbgl-cache.db` in the internal cache directory during initialization. Protect any existing file before obtaining the manager. A zero ambient cache limit requires an empty offline region list to [disable caching](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/default/src/mln/storage/offline_database.cpp). SQLite may still create a database and sidecars.
- [Logger.NONE](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/log/Logger.java) controls the SDK logger. [HTTP logging and URL printing](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/module/http/HttpRequestUtil.java) and the [action journal](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/maps/MapLibreMapOptions.java) have separate switches. The HTTP adapter initializes its [identifier](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/http/HttpIdentifier.java) from the MapLibre application context. Configure it after SDK initialization and before any map operation. Native and system logging still require a device check.

#### Debug map privacy controls

The owner approved the safeguards following the [13.8.0 review](#debug-map-storage-and-logging-review). The [session entry point](../app/src/debug/java/com/dado/prezzicarburante/data/map/MapHttpClient.kt) requires the [first-use decision](SPEC.md#map) and runs the [privacy guard](../app/src/debug/java/com/dado/prezzicarburante/data/map/MapPrivacy.kt) before constructing the TileJSON request. The decision is an explicit argument with no default.

1. Without acceptance, stop before invoking the SDK. Serialize setup with a process-wide mutex. Reject an instance initialized outside this guard. On each accepted entry, silence the SDK logger and recheck the controls. The 10-second setup timeout covers waiting for the lock and asynchronous work. Cancellation propagates to the caller. A late callback cannot authorize an expired session. The timeout cannot interrupt a blocking native call or undo work the SDK already started.
2. The [Android adapter](../app/src/debug/java/com/dado/prezzicarburante/data/map/MapLibrePrivacy.kt) checks storage on the I/O dispatcher. It creates a dedicated `maplibre` directory under `noBackupFilesDir`. Check the files, cache and no-backup roots for misplaced `mbgl-offline.db`, legacy `mbgl-cache.db` and their journal, WAL and shared-memory files. Reject ambiguous presence, symbolic links at the checked entries and a non-writable target. Within the target, only regular files are accepted for the current database and its sidecars. Do not remove or migrate conflicting files.
3. Before `MapLibre.getInstance`, provide a [ContextWrapper](https://developer.android.com/reference/android/content/ContextWrapper) overriding only `getFilesDir` for the first `FileSource.getResourcesCachePath` lookup. The SDK singleton receives the real application context. Require the exact resource path from both contexts and the expected internal cache path. Repeat the checks after initialization before obtaining `OfflineManager`, then after applying the cache limit. A saved SDK preference pointing elsewhere blocks the session. This relies on the pinned version caching its first lookup. Recheck the implementation on upgrades.
4. On the main thread, disable HTTP logs and failure URL printing as soon as the SDK context exists. Install a rejecting HTTP factory to prevent the SDK falling back to its default client. Accept only an explicitly empty offline region array and a successful zero-byte ambient cache callback. The SDK may still initialize SQLite. A zero limit does not establish that storage is empty.
5. Disable the action journal explicitly and verify the flag and private journal directory on the options returned with the session. Only after all controls succeed may the metadata client run. Keep the rejecting factory in place until the preview mounts its MapView.

Errors leave the session unavailable without copying SDK messages, paths or URLs into application logs. These checks do not protect against concurrent filesystem changes between inspection and native access. The [offline check](NOTES.md#debug-map-storage-review) cannot establish actual native file placement, cache writes, system logging or SDK behaviour on a device. No network request, SDK startup or device check took place during implementation.

#### Debug map session check

**Step 2C.5, 13 December 2026.** The [session code](../app/src/debug/java/com/dado/prezzicarburante/data/map/MapHttpClient.kt) accepts the privacy preparation function and the HTTP factory builder separately. The Android entry point binds the real privacy controls and restricted OkHttp clients. The [offline check](NOTES.md#debug-map-session-checks) substitutes the SDK and transport while running the same privacy guard, session sequence, request and response checks, TileJSON parser and resource policy. No runtime switch enables the test transport.

- A declined notice or failed setup must stop the sequence before a metadata client exists. Cancellation during setup must have the same effect.
- Only a valid metadata response can produce the rendering factory. The fixtures cover a redirect, malformed or oversized data, a foreign host, an invalid path and a successful retry. Cancelling during metadata delivery cancels the call. A late response is closed without reading its body.
- The check opens Liberty and Dark with different synthetic session metadata, exercises both styles' resource paths and rejects mismatched tile versions, out-of-range zooms, full fonts, repeat metadata access and Liberty-only resources in Dark. It counts calls reaching the in-memory transport so rejection after dispatch cannot pass as a blocked request.

These checks do not start Android, initialize MapLibre, establish TLS, render the map or validate a live provider response. Version isolation alone does not revoke a previously issued client. Verify that no requests survive leaving the screen.

#### Debug map preview

**Step 2D, 13 December 2026.** Manual navigation links a [debug map tab](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapTab.kt) and an empty [release entry point](../app/src/release/java/com/dado/prezzicarburante/feature/map/MapTab.kt). Only debug includes the map label, icon, screen, data layer, SDK and map assets. The existing factory supplies an activity-scoped ViewModel for the notice. The original choice lasted one activity session. The [new optional preference](#map-notice-preference) extends it only by explicit request.

The [Compose screen](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapScreen.kt) uses [AndroidView](https://developer.android.com/develop/ui/compose/migrate/interoperability-apis/views-in-compose) to host the [native MapView](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/maps/MapView.java). This keeps the existing SDK and allows explicit control over initialization, options and teardown. No additional Compose integration dependency is required. The original trial used the [public Arese reference point](#openfreemap-desktop-check) at zoom 14. [Step 3B](#station-camera) replaces that fixed point with the active station area. Moving it discloses the newly viewed area. Re-entering the foreground, rotating or switching tabs can trigger a fresh metadata request and tile downloads after acceptance.

**Style selection after step 2E.** The preview uses Liberty regardless of the app theme. This permits the existing Liberty relief requests at zoom levels 0–6 even in dark mode. The provider, request policy and consent checks are unchanged. Dark remains bundled and covered by the offline checks.

**Asset and source checks.** Before requesting metadata the [style loader](../app/src/debug/java/com/dado/prezzicarburante/data/map/MapStyleDocument.kt) verifies the selected asset against its reviewed SHA-256. Keep both digests aligned with [the offline checker](../tools/check_map_assets.py). Replace the entire vector source with the validated tile template and zoom bounds. Preserve the local layers, glyphs, sprites and Liberty relief. Pass the resulting string to `Style.Builder.fromJson`. Fixed linked credits replace SDK decorations. The local notices remain accessible before loading the map.

**Request lifetime.** The [preview controller](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapPreview.kt) uses a foreground session and the guarded MapView options. The SDK HTTP factory is global. Install a [restricted asynchronous factory](../app/src/debug/java/com/dado/prezzicarburante/data/map/MapRenderCalls.kt) only for the active view. On failure, stop or disposal, cancel pending setup, restore the rejecting factory, retire outstanding resource calls and destroy the view. Closed factories reject new calls and previously created calls cannot start. A late resource response is closed. Manual checks cannot establish the exact timing of native calls during rapid transitions.

**Readiness and limits.** The preview waits for a checked vector tile and a fully rendered map event. A failure to reach both within 30 seconds after setup offers retry. This is a startup check. It cannot certify coverage or detect every missing tile after panning. The [visit camera](#station-camera) is held in RAM only. The [offline session check](NOTES.md#debug-map-preview) also covers modified style bytes, the exact replacement source, unchanged layers and non-vector sources, and queued, in-flight and late calls on teardown. See the [device observations](#debug-map-package-verification). The [security review](#native-security-review) remains mandatory before public distribution.

#### Debug map package verification

**Step 2E preparation, 13 December 2026.** The owner reported a successful build, expanded session check and six matching source and APK assets at `63d7b12`. Local inspection confirmed the six hashes. The debug APK measured 85,563,467 bytes. DEX contains the preview, scoped rendering factory and MapView. All four expected ABIs contain the MapLibre native library. AAPT2 confirmed the debuggable flag, OkHttp initializer, Internet, network state and both location permissions, with no Wi-Fi state permission. The test APK declares the existing instrumentation entry point and contains the Settings and Room checks. The local debug lint XML showed zero errors and the three deferred warnings. The available unsigned release artifact predates this preview and cannot verify this revision.

The [owner-run device procedure](NOTES.md#debug-map-device-checks) uses the [helper](../tools/check_map_device.py) without adding permissions or changing either APK. The suites mode invokes the existing [instrumentation](https://developer.android.com/studio/test/command-line) and checks the success messages and result code on the phone. The before and after modes are read-only observations. They neither grant permissions nor change connectivity, launch a map, clear logs or remove data.

- Storage checks use the debug app's identity via `run-as`. They look for the reviewed database names, SQLite sidecars and action journal markers in app-private locations, and reject unexpected entries in the dedicated map directory. The expected [no-backup directory](https://developer.android.com/identity/data/autobackup) is `no_backup/maplibre`. Before first acceptance it should be absent. Afterwards an empty SQLite database is compatible with a zero ambient cache limit.
- With the map closed, no sidecars and an available SQLite shell, a [read-only immutable connection](https://www.sqlite.org/uri.html) checks only whether any row exists in `tiles`, `resources` or `regions`. The table names were verified in the pinned native library. If the shell is missing, the query fails or sidecars are present, row contents remain unverified. A snapshot does not establish that no writes ever occurred.
- A [Logcat](https://developer.android.com/tools/logcat) sample checks only the main buffer for the running app process. The device filters for known provider, resource path, database and journal markers. Only fixed result categories are printed. No logs, databases or identifiers are exported by the checks. The sample can miss other processes, older messages and other formats. Missing access or no sampled lines is inconclusive. A match requires review and does not by itself establish disclosure.

Synthetic local checks covered missing and private databases, empty and populated tables, unavailable SQLite, sidecars, misplaced files, unexpected entries, selected log markers, instrumentation summaries and suppression of unexpected output. These checks used no device. They cannot prove absence of network traffic before consent or after exit. The offline checks cover request ordering and cancellation.

**Owner-reported device results.** Both the Settings and Room suites passed. The owner also confirmed retention of the saved search and preferences across the update. The owner reported passing manual map checks on the original preview and poor readability with Dark. Before first acceptance the helper detected no map directory or database. Afterwards it found a private database with no rows in `tiles`, `resources` or `regions`. Neither log sample contained the selected markers. These observations apply only to the sampled moments and markers.

#### Map notice preference

The owner approved retaining `openfreemap_notice_v1` for 3B.2a because the provider, requested resources and data shared are unchanged. Existing remembered choices remain valid. The Settings instrumentation suite checks the exact policy URL without opening it and verifies the original key after session acceptance, explicit saving and revocation in the isolated store.

At `ae553df` the owner confirmed [notice persistence on device](NOTES.md#map-usability-handoff). The [debug repository](../app/src/debug/java/com/dado/prezzicarburante/data/map/MapNoticeRepository.kt) uses the existing private [settings store](#settings-storage). Only an explicit “Apri e non mostrare più” stores a boolean. Change the key version if the provider or scope of disclosure changes. The session action never saves acceptance. Every explicit reset ends session access and removes the notice key through DataStore, including when a failed read may have hidden a previous acceptance. No other preference or search data changes. The preference contains no coordinates, camera, search, price or device identifier. App updates that retain data keep the preference. Android excludes this directory from [Auto Backup](https://developer.android.com/identity/data/autobackup) and [removes app-specific files on uninstall](https://developer.android.com/training/data-storage/app-specific). A clean installation requires a fresh decision.

The [notice ViewModel](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapNoticeViewModel.kt) waits for the read or explicit write to finish. Only a true boolean or a session choice authorizes a preview. Missing and mistyped keys default to asking. A failed read or a failed attempt to remember acceptance leaves the notice visible and allows session access by explicit choice. A reset enters `Saving` before the edit and returns to `Ask` only after it succeeds. In `ResetError`, the preview stays blocked and the ViewModel rejects both acceptance actions until the user retries successfully. The old disk value may remain across a restart if removal fails. The offline [map results check](../app/src/testDebug/java/com/dado/prezzicarburante/feature/map/MapSearchResultsCheck.kt) verifies the Settings status, error and action labels, preview access, pending operations and available acceptance choices for all eight notice states. The [Settings check](../app/src/androidTest/java/com/dado/prezzicarburante/data/settings/SettingsRepositoryCheck.kt) simulates read and write failures against an isolated store and reopens it after revocation. No automatic provider request occurs during the preference read or in Settings. Existing consent checks still guard SDK initialization and network access. The release entry point ignores the application context and registers no map model.

#### Map reference points

**Nearby.** The [nearby model](../app/src/main/java/com/dado/prezzicarburante/feature/search/NearbySearchViewModel.kt) keeps the search fix in memory only for nonempty debug results, including partial coverage. Sorting and rotation preserve it. Editing criteria, starting again, leaving nearby mode or restoring from Room drops it. The map never requests a fix or reconstructs one from distances.

**Municipality.** The [centre calculation](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MunicipalityCentre.kt) uses the loaded MCB1 polygons off the UI thread. It computes a signed area centroid in translated UTM millimetres, subtracting holes. If needed, it tries midpoints of interior spans across the largest ring, widest first. Inverting the projection requires convergence within 1 mm per axis in at most 18 iterations and an exact `Inside` classification. The [desktop replay](NOTES.md#map-usability-handoff) covers this edition.

**Step 3C.2b.** The owner chose to preserve the [camera bounds](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapArea.kt) while removing the purple diamond and legend. The full view includes the municipal centre when available. Only a nearby search can supply a visible reference to the [overlay](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapPriceOverlay.kt) and reserve label space. This leaves [station eligibility](#municipal-result-filter) and prices unchanged. The provider can infer area and zoom from tile requests. No raw search coordinates enter those requests.

#### Active list results for the map

**Step 3A, debug only.** The [pure Kotlin function](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapSearchResults.kt) follows [the list screen](../app/src/main/java/com/dado/prezzicarburante/feature/search/MunicipalitySearchScreen.kt). Any nearby status other than `Hidden` selects `NearbyForm.stations`, which already applies the chosen order. Otherwise use `SearchForm.stations` once municipality restoration finishes. An active nearby form without rows never exposes an earlier municipality search. A refresh or error can leave previously visible rows available.

| Active list | Map result |
| --- | --- |
| No result available | `null` |
| Municipality boundary failure, unresolved snapshot or total exclusion | No map area. Explain the specific condition and show the unavailable count if positive. |
| Eligible municipality rows after exclusions | The live summary omits the [municipal filter](#municipal-result-filter) count. It still reports eligible list rows that cannot be plotted. |
| Empty result | Empty station list and zero missing locations. Preserve any coverage warning even when empty. |
| Some or all locations missing | Keep only located stations in list order and count the omissions. An entirely unlocated result has a positive omission count. |

The result retains the selected fuel, service mode, nearby radius when applicable, and existing station records with their filtered offers. Location validity follows the existing [MIMIT decoder](../app/src/main/java/com/dado/prezzicarburante/data/mimit/OspzJsonReader.kt) and [station model](../app/src/main/java/com/dado/prezzicarburante/data/mimit/OspzStation.kt). The function drops the distance wrapper and keeps the [nearby origin or municipal centre](#map-reference-points) separate from the stations. It keeps no independent cache. It reads no storage and initiates no location or network operation.

The [offline check](NOTES.md#debug-map-search-results) uses public station fixtures. The [debug tab](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapTab.kt) now connects this function to the preview. Requests covering nearby results can reveal the search area to the provider and its CDN even without sending device coordinates.

#### Station camera

**Step 3C.2c.** The [map selection](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapSearchResults.kt) omits missing positions, exact zero pairs and latitudes outside MapLibre’s Web Mercator limits. The [bounds calculation](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapArea.kt) takes the latitude and longitude extrema of all remaining stations and the optional [reference](#map-reference-points). Sorting cannot change the extent. It assumes an ordinary longitude interval for Italian searches. An inaccurate position within the supported range can still widen the view.

The map waits during active searches, including a municipality refresh with older results still visible. No area means no preview session, no SDK setup and no provider requests from this tab. The [first-use notice](SPEC.md#map) and [map decision](#map-notice-preference) apply before the metadata request. The camera uses the local bounds and an optional target. Station IDs, offers, distances and the device position are not included in map requests. The local style has no camera fields.

The [preview](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapPreview.kt) initializes the camera at the bounds centre or requested station at zoom 14. Single or coincident points keep that zoom. For distinct points, wait for layout and use [MapLibre 13.8.0 camera fitting](https://maplibre.org/maplibre-native/android/api/-map-libre%20-native%20-android/org.maplibre.android.maps/-map-libre-map/get-camera-for-lat-lng-bounds.html) with a margin of one tenth of the shorter usable dimension. Measure the summary, credits and lower controls before mounting the native view. Fit with symmetric vertical insets totalling the reserved height, then use the measured top and bottom padding to centre the camera in the exposed area. Cap the initial zoom at 14 and move without animation before applying the style. This limit leaves manual zoom unchanged. Label placement reserves space for the floating controls. Invalid view dimensions or a failed fit use the existing error and retry path. Ignore layout callbacks after disposal.

For ordinary tab entry, expand each axis symmetrically around the municipality centre or nearby origin in Web Mercator space. Both extremes remain visible. If there is no reference or the expanded bounds would cross the projection limits, retain the original bounds. A [requested station](#list-to-map-selection) overrides the camera target before the style loads.

The lower-right target button restores the initial fitted zoom and sets the camera bearing to 0° (north up) in the same update. A validated List entry marker takes precedence over the fitted municipal centre or the existing precise or approximate nearby origin. Later taps and sheet dismissal leave this entry point unchanged. The original fit and zoom last until the map visit ends. A station sheet contributes its measured height as bottom padding. A chooser closes on movement. A restored nearby result has no location reference. A station opened from List still provides a target without reconstructing the origin. Recentring can cause normal tile requests revealing the area to the provider.

On resize, Compose passes the latest measured control heights to the mounted overlay. Price placement uses those heights and the open station sheet height. After a List focus or explicit recentring with a sheet, camera padding includes the latest measured sheet height as well. A normal marker tap leaves the camera free. Combine pending measurements once per frame, skip unchanged or unusable padding and use MapLibre `paddingTo` without setting a new target or zoom. Release cancels the queued update. The original fitted zoom stays available for explicit recentring.

**Phase 3B.4c.1a, foreground return.** [MapScreen](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapScreen.kt) remembers a [MapVisitState](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapVisitState.kt) within the accepted results branch, outside the startup retry key. On stop, the preview reads the native target, zoom, bearing and tilt before closing the renderer, HTTP calls and network observer. An interrupted startup or failed camera read leaves the last valid snapshot intact. Manual reload continues to use its own temporary camera and overlay.

On return the preview applies the retained camera with fresh control padding before loading the style. The initial zoom cap applies only to the original fit. The lower-right target still uses that fit and the original entry or search reference. A restored view can request tiles for that area after consent. It never supplies a search origin or triggers a location fix. No camera data goes into saved instance state, storage or logs. Disposing the visit clears both the snapshot and the original fit. The [station card](#map-station-card) shares the same visit lifetime. [Offline checks](../app/src/testDebug/java/com/dado/prezzicarburante/feature/map/MapSearchResultsCheck.kt) exercise the visit state independently of the SDK.

Camera changes during interaction do not alter the search. The pinned SDK archive exposes the required bounds, camera and update methods. See the [verification plan and limits](NOTES.md#debug-map-camera).

#### Municipality framing investigation

At `8bff18a` the [device report](NOTES.md#debug-map-camera) showed incorrect municipality framing. [Nearby filtering](#offline-nearby-station-filter) already excludes stations outside the selected radius. The original municipality fit used every projectable station position. A single remote point can change the whole extent. The [MapLibre fit](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/src/mln/map/map.cpp) uses the centre of the projected bounds with symmetric padding. A desktop calculation combining the public Arese reference and a synthetic zero latitude and longitude placed that centre in Africa. This illustrates one failure mode. At this stage there was no device evidence of a zero pair. The [subsequent check](#municipality-framing-observations) confirmed one in the active results.

On 13 December 2026 a local comparison used the national MIMIT [registry](https://www.mimit.gov.it/images/exportCSV/anagrafica_impianti_attivi.csv) and [prices](https://www.mimit.gov.it/images/exportCSV/prezzo_alle_8.csv) dated 12 December. Both were processed in memory. Among ten-field registry rows with both coordinates, no zero pair was found. Joining well-formed rows by station ID to positive standard fuel prices showed that stations assigned to one municipality could span tens of kilometres. The comparison did not reproduce a cross-continent extent. Irregular rows were excluded. The daily snapshots cannot establish the exact `ospzApi` results, filters or camera state on the phone. No device data was collected.

#### Temporary camera observations

**Historical, removed in step 3C.2c.** The temporary debug panel classified station coordinates, angular extent, requested and displayed centres, and coverage of the first rendered view. The comparison used the Web Mercator midpoint with equal padding. The categories helped distinguish unusual input from a failed fit. They could not verify municipal membership. See the [device observations](#municipality-framing-observations). No additional location or network request was needed.

The preview no longer samples screen coordinates or retains diagnostic state. It still waits for both a tile and a fully rendered map before showing prices.

#### Municipality framing observations

**Step 3B.1 device results at `8a1e4e5`.** The requested and displayed centres both aligned with the projected bounds in all three cases. The initial views contained the bounds. These checks do not compare the centre to a municipality boundary or town centre.

| Case | Active station input | Extent | Interpretation |
| --- | --- | --- | --- |
| A | At least one exact zero pair | Very wide | The zero pair expanded the bounds to the equator and prime meridian, explaining the view over Africa. Its origin in the data flow is unknown. |
| B | Within the broad rectangle | Local | The town appeared off centre. An isolated station can still affect a local extent. |
| C | Within the broad rectangle | Wide | The town appeared off centre. The broad rectangle cannot establish municipality membership. |

**Independent sensitivity check.** The same [national files](#municipality-framing-investigation) dated 12 December were analysed in memory, without sending search terms. For each of standard petrol and diesel, match a positive price in either service mode by station ID, require a ten-field registry row with both coordinates and group by province and normalized town name. Measure the larger Web Mercator span of the two axes. Recompute after omitting each unique extreme station in turn, retaining the largest relative reduction. This compares projected extents independently of view dimensions.

For B and C the maximum reductions were approximately 67% and 82% respectively for both fuels. A had no zero pair in this separate sample. The daily records do not reproduce the exact app responses or filters. A reduction above 60% was possible in 102 of 1,028 petrol groups and 105 of 1,029 diesel groups with at least five stations. These are sensitivity counts. They do not measure error rates.

#### Initial municipality fit

**Historical workaround.** In step 3B.2 a municipality search with at least five usable stations could omit one extreme point from the initial bounds when its removal alone reduced the projected span by more than 60%. “Mostra tutti” expanded the view. See the [original checks](NOTES.md#municipality-framing-checks).

**Step 3C.2c.** The [MIMIT and ISTAT check](#municipal-result-filter) now decides which stations qualify. The previous heuristic could hide a valid isolated station. The [full fit](#station-camera) includes it immediately. This can reveal a wider area to the provider on first load after acceptance. No extra fuel request, permission, location lookup or preference is needed. A zero pair remains unavailable in both modes. A single zero axis alone does not trigger the pair check.

#### Local station prices

The [Settings guide](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapGuide.kt) illustrates the same marker colours with a fixed example range from the offline test fixtures. It uses the local IP tile and draws both reference symbols without reading a search, accessing location or creating a map. Its sample amounts never enter the active price scale.

**Step 3C, debug only.** The [marker calculation](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapPriceMarkers.kt) reads all usable stations from the [active list](#active-list-results-for-the-map), including isolated stations. It uses the same fuel ID and service predicate as [the list](../app/src/main/java/com/dado/prezzicarburante/feature/search/SearchFuel.kt). Unknown service qualifies only for “Entrambi”. Skip rows with no matching offer. Take the minimum non-null price in integer thousandths per station. When all matching offers lack a price, keep the point with an unavailable label. Format with an Italian decimal comma and the existing fuel unit resource. Sort a separate marker list by price, missing prices last, then station ID to break ties. Changing list order does not change label priority.

**Step 3C.3, relative price colours.** Compute the range over the known marker amounts before projection or collision checks. Mark each exact minimum with a dark green fill (`#00643E`), a larger dot and a star in the formatted label. With one price level every known price is a minimum. Unknown prices use grey (`#454C52`). An empty or entirely unknown set has no minimum.

For each higher amount, subtract the minimum in integer thousandths, then divide by the range as a floating-point ratio. This compares price differences directly and keeps equal prices identical regardless of station count. Linearly interpolate the RGB channels from light green (`#84D68A`) through yellow at the midpoint (`#FFDC52`) to orange at the maximum (`#FF923D`). Use white text and outlines for dark green and grey, and dark ink (`#17231E`) for the lighter fills. A narrow range can give small differences strong visual emphasis. The exact amounts remain visible on the labels.

The overlay prepares the colours and measures the star with the price on submission. Camera movement reuses those styles. No additional requests, assets or stored data are needed. See [checks and limitations](NOTES.md#current-handoff).

The [Android overlay](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapPriceOverlay.kt) draws dots and labels on a Canvas above the texture-backed MapView. Android supplies the font. This avoids changing the reviewed styles, adding a marker library or requesting glyphs for station text. No station IDs, offers or marker graphics go into the provider requests. Basemap requests still disclose the viewed area and zoom. The overlay adds no network, location, persistence or logging path. The app keeps the existing acceptance, failure and retry paths. The accepted native security risk and mandatory review before public distribution still apply.

The [preview](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapPreview.kt) shows the overlay after initial map readiness. The AndroidView update replaces prices even if the bounds stay the same. The overlay measures the bold amount and smaller unit separately on result changes and reuses two equal buffers with two doubles per station and one extra pair for a visible nearby reference when available. MapLibre Android 13.8.0 [Projection](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/maps/Projection.java#L273-L283) and its [native implementation](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/cpp/native_map_view.cpp#L653-L675) project latitude and longitude pairs into screen x and y pairs in one call per draw. Camera movement and idle callbacks schedule redraws. Closing the preview removes the movement, idle and tap listeners before destroying the view.

The price marker retains the optional brand from the same search row. A single selection resolves the [local logo](#station-brand-logos) and sizes the drawable once, outside the draw loop. Clearing the selection, opening a chooser or replacing the marker set clears it. Only the selected label can reserve an extra 24 dp, provided the width fits between both viewport margins. Layout, collision checks and tap bounds use the same extended rectangle. Shift the amount and star together and keep the unit aligned to the right. The larger rectangle can displace neighbouring labels. Individual dots retain their positions.

Draw visible dots first. Reuse one path for the pointer and clamp its base inside the rounded label when near a screen edge. Place the selected label first, then the remaining labels in price order above their anchors or below near the top edge. Keep labels inside the view and skip those that would overlap a reserved rectangle. This costs one projection per station and up to one rectangle comparison per previously accepted label for each visible candidate. Large searches may affect frame rate. The [device checks](NOTES.md#debug-map-price-markers) cover movement and dense results. The [tap chooser](#map-station-clusters) adds no per-frame grouping or label reservations.

#### Station clustering study

**Initial 3F study.** The existing overlay provided projected screen positions and markers ordered by minimum price and station ID. This made local grouping possible without changing map styles, provider requests, dependencies or the saved search. Keep the search-wide price scale, missing-price rules and minimum ties. Exclude the nearby reference and the invisible municipal centre from grouping.

An offline Python model used the [public Arese fixtures](../app/src/test/fixtures/nearby/arese) for standard petrol in both modes. It found 39 distinct IDs within an approximate 5 km of the public reference using Web Mercator distances scaled by the cosine of the reference latitude. This approximation only selects the simulation sample. The app keeps its existing distance filter. Fit the projected points into two synthetic viewports with a margin of 10% of the shorter side on each edge. In ascending price and ID order, join the nearest existing anchor within the chosen screen distance or create a new anchor at the station. Anchors stay fixed for that pass, so each represents its cheapest member. This avoids merging a long chain of points through intermediate neighbours.

| Distance | Anchors at 360 × 540 dp | Anchors at 640 × 300 dp | Largest group in either view |
| --- | ---: | ---: | ---: |
| 32 dp | 21 | 19 | 5 |
| 40 dp | 18 | 15 | 6 |
| 48 dp | 13 | 12 | 9 |

All six simulations retained each station exactly once and preserved price order and the minimum in each group. Counts include single stations. They precede label placement and do not measure Android rendering, gesture handling or performance. The proposed 40 dp distance reduced the number of anchors while keeping the largest group smaller than at 48 dp. Zoom can separate distinct positions, but coincident stations need another way to reach each individual card.

#### Map station clusters

**Original step 3F.** At `f10126a` the debug map used the [40 dp grouping study](#station-clustering-study) to draw numbered circles at the cheapest stations. The owner confirmed the interaction worked but found the circles distracting. Commit `0a6ad48` restored the individual dots and price placement from `63f5306`. The owner confirmed the dots and chooser on the phone. The map shows no group counts. The existing price-ordered sheet remains available for ambiguous taps.

[MarkerClusters](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MarkerClusters.kt) retains only projected dot centres for the current frame. The overlay records each visible station separately. It skips the municipal centre and keeps the nearby reference separate. On a confirmed tap outside labels and the reference, use the existing circular hit radius of 24 dp around the tap. Include only exposed centres inside or on that circle. A neighbouring station cannot extend the range. Identical exposed positions remain individually selectable through the chooser. Dots covered by the blue halo or a price require zoom, a visible label or the list.

The [sheet](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapStationSheet.kt) receives indices in marker order, which sorts the lowest matching offer per station first, missing values last, then station ID. It uses the same validated row lookup and price scale as the card, regardless of list sorting. Only a member of the open chooser can be selected. A single hit opens the card directly. Repeating the same set dismisses the chooser. If the selected station is nearest, including a tie, tapping it again closes the card. Camera movement and viewport resizing dismiss a chooser. A stop dismisses the chooser. New results or ending the visit clear the selection.

The tap scans the station indices and checks covering labels for candidates in reach. No new SDK, style, request, permission, persistent data or release feature. See the [verification handoff](NOTES.md#current-handoff).

#### Map station selection

**Step 3D, debug only.** The [overlay](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapPriceOverlay.kt) registers a MapLibre `OnMapClickListener`. Inspection of the pinned 13.8.0 OpenGL AAR confirmed that the gesture detector dispatches map clicks from `onSingleTapConfirmed`. The app adds no touch interceptor. It projects the callback point back to view pixels using `toScreenLocation` and ignores callbacks before a visible frame, during a pending camera redraw or after release. A failed tap projection leaves the preview running.

The [selection model](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MarkerSelection.kt) reuses label targets up to the largest visible count for the current marker list. Each frame resets the active count. A tap checks only active rectangles and resolves shared edges by lowest marker index, even when the selected label was placed first. Each frame records visible dot centres and only the rectangles of labels actually placed, including their outlines. At tap time the [panel mask](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapPanels.kt) transforms map pixels into the current local coordinates of the summary, credits, legend, target and open bottom sheet. Ignore taps inside those surfaces and exclude covered dot centres from the candidate set. Rounded corners, gaps and the sides of narrower sheets remain available. This check uses the current sheet translation without changing camera padding or requesting a new frame. The blue reference blocks station hits within its 15 dp halo. A label hit wins first. Otherwise resolve the [exposed dots within reach](#map-station-clusters).

Selection holds one or more indices scoped to one price-ordered marker list. Only an individual selection changes draw priority. The search order and prices stay unchanged. A new overlay starts unselected until the visit restores a validated station. Changed marker inputs reset the overlay selection. An ordinary map tap redraws locally without moving the camera, requesting station details, looking up location or persisting or sending the tap or station ID. Normal basemap requests during camera movement still disclose the viewed area. See the [verification notes](NOTES.md#current-handoff).

#### Map station card

**Phase 3B.4c.1b.** The visit retains a single station ID independently of the native view. Once the new overlay is ready, the app resolves the ID against the current markers and validates the matching search row. A missing, ambiguous or inconsistent match clears the selection. Restoration rebuilds the highlight and card without repeating List entry focus. If the camera previously accounted for the card, the overlay applies the newly measured height. The original recentring target is independent of the selected station.

The shared search ViewModel keeps the open detail and its expansion state in RAM. The map shows it only with consent and a matching selected ID. On stop, an unfinished detail request returns to local data through the existing cancellation path. Completed offers and failure states remain available. Restoration makes no MIMIT request and writes nothing to saved instance state or storage.

**Phase 3B.4c.1c, verification at `d7ae712`.** The owner confirmed successful background returns on the phone. The debug APK contained the visit state and station restoration symbols. The debug lint XML reported zero errors and eight warnings covering Gradle and dependency updates (four), vector complexity, density folders, the overlay constructor and canvas translation. Both overlay warnings predate this change. The map asset checker verified all 14 SHA-256 digests in source and APK. The boundary checker verified 7,894 municipalities, both unions, the catalogue and notice, and confirmed that the APK stores the boundary asset without recompression.

Each debug search result set lazily derives its markers and price scale. The compact card and the detail opened from it share that scale. The map tab supplies the shared dialog with chip colours and minimum status for each original search price in thousandths. Loading all fuels leaves those inputs intact. Additional offers and details opened from List receive no map styling.

**Step 3E, debug only.** A confirmed individual selection identifies the marker on the [map screen](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapScreen.kt). The marker index cannot identify a list row because the list can use distance order. The [lookup](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapPriceMarkers.kt) requires one station with the same ID and coordinates. It applies the marker fuel and service filter, sorts a copy of the offers by price with missing values last and checks the first price against the marker. An ambiguous ID, missing station, changed coordinates, empty offer set or price mismatch yields no card.

The [bottom sheet](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapStationSheet.kt) replaces the original top-or-bottom card. Its height is limited to 62% of the space left by the floating controls. It scrolls independently and leaves the compact attribution visible. A downward drag of at least 48 dp on the handle clears selection. The [list action](#list-to-map-selection) and “Ricentra” use the sheet height to keep the target visible.

The sheet shares the [marker scale](#local-station-prices). The lowest matching offer must have the same style as its marker. A second offer can exceed the highest station minimum, including when there is only one marker. In that case the badge uses the orange endpoint. Extra offers never change the scale or the map. Only an explicit true and false pair in the filtered `isSelf` values qualifies for “Entrambi”.

The card uses the active results, including restored and partial rows. It reuses the list’s title, price formatting and station `insertDate` in Europe/Rome. The retrieval time and individual offer validity dates are separate. The card requires no extra MIMIT request, Room read or location lookup. Compose keeps the selection only for this visit and result set. The overlay releases the callback when closed.

**Step 9C.** “Dettagli” passes the verified card station to the existing search ViewModel. The [map tab](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapTab.kt) displays the shared modal sheet above the mounted preview. It leaves the measured card and camera padding unchanged. Only “Carica dettaglio completo” and “Riprova” send the station ID to MIMIT. The response never updates the marker, price scale or Room. Dismissing the detail cancels pending work. Losing the selection or ending the visit also clears the detail.

On the compact card, only a tap on “Indicazioni” invokes the [shared directions action](../app/src/main/java/com/dado/prezzicarburante/feature/search/StationDetailDialog.kt) with the selected search result’s coordinates. The expanded sheet uses the same coordinate fallback as List. The [external app](#current-station-directions) receives no search origin, station ID or prices. Returning after a lifecycle stop recreates the map under the existing session rules.

#### List to Map selection

The [debug action](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapTab.kt) checks the active search when displaying the button and again on tap. Require a settled search, a single matching station ID, a usable map location and an offer matching the current fuel and service mode. A missing amount may still have a marker. The full detail response can contain other offers and coordinates. Only the ID links the sheet to the search.

The action closes the sheet, cancels any pending detail request and passes the ID in memory through manual navigation. The [screen](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapScreen.kt) keeps the request through the notice and startup retries. It discards it on a change of results or departure. After consent, resolve the unique marker index by ID and validate the card through `stationFor`. Use its point as the initial target at the normal search zoom. Once the preview is ready, select that marker. The first positive sheet measurement for this selection centres the station above the sheet using MapLibre bottom padding in pixels. Changing or clearing the selection removes that padding. Later layouts do not repeat the focus. Only the automatic opening is consumed. The original marker remains available for explicit recentring until departure or replacement of the results. This bypasses touch hit testing and keeps the search price scale and [return path](#map-to-list-selection).

No additional MIMIT call, Room read, location lookup or external intent is needed. The usual [provider disclosure and consent](#map-notice-preference) apply. The selected ID stays out of provider requests and persistent state. Release supplies no map action.

#### Map to List selection

The debug [map tab](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapTab.kt) exposes one temporary selection for a card validated by `stationFor`. Clearing the selection, opening a chooser or ending the visit clears it. [Navigation](../app/src/main/java/com/dado/prezzicarburante/AppNavigation.kt) takes the station ID, search mode and label resource only on a direct return to List. The selection stays out of saved instance state, Room and DataStore.

The [row lookup](../app/src/main/java/com/dado/prezzicarburante/feature/search/MapListSelection.kt) requires one matching ID in the active, ordered rows of the same search mode. Marker indices are local to the overlay. Distance sorting, ties or an omitted location can put the station at a different list index. A matching selection switches List from editing to results. Both lists end with station rows, so the scroll target includes the measured number of preceding items. No lookup of device location, Room read, MIMIT request or external intent is needed. A separate list tap opens the [detail sheet](SPEC.md#station-detail) locally.

#### Map network and storage proposal

**Provider.** [OpenFreeMap](https://openfreemap.org/) offers worldwide OSM coverage and free online display without registration, API keys, published view quotas or an SLA. The [terms](https://openfreemap.org/tos/) require an adult integrator, allow service changes or termination, and restrict automated collection. Offline area downloads are outside this proposal. The published limits per download are 3,000 tiles, 50 MB and four parallel requests with an app-specific User-Agent. The [mobile and custom style guide](https://openfreemap.org/quick_start/) places custom style hosting with the integrator. Packaging the JSON would keep it under app control.

**Privacy.** Loading online tiles discloses the viewed area and zoom. The provider or CDN can see the IP address. MapLibre's [default User-Agent](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/module/http/HttpRequestImpl.java) includes app identity and version, SDK details, Android API level and ABI. The [11 December privacy policy](https://openfreemap.org/privacy/) describes no tracking cookies, routine logs without IPs, possible IP and URL logging on errors for seven days, and temporary IP logging during security incidents for up to 30 days. It lists hosting in Germany and Finland and possible Cloudflare use. Explain this before loading and in Settings. Keep the map location component off. Never include a phone fix, prices, filters or station records in provider requests.

The owner approved a [first-use notice](SPEC.md#map) covering the IP address and visible area before the first provider request. Step 2A configured the debug permissions. Steps 2C.2–2C.4 define [resource rules](#debug-map-resource-policy), a [debug HTTP client](#debug-map-http-client) and [privacy controls](#debug-map-privacy-controls). The [step 2D trial](#debug-map-preview) integrates these controls. [Step 2E results](NOTES.md#debug-map-device-checks) cover the original preview.

1. Load a [reviewed JSON asset](#debug-style-assets) through [`Style.Builder.fromJson`](https://maplibre.org/maplibre-native/android/api/-map-libre%20-native%20-android/org.maplibre.android.maps/-style/-builder/from-json.html) only after explicit map selection. Reject unknown sources, unresolved placeholders, full font declarations and remote style replacement. The [glyph manager](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/src/mln/text/glyph_manager.cpp) parses PBF glyphs separately from full fonts. [Both requests use the same resource kind](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/src/mln/storage/resource.cpp). Checking `Glyphs` alone cannot distinguish them.
2. Before network activity, configure the [MapLibre-wide OkHttp factory](#debug-okhttp-dependency) independently of the MIMIT Ktor client. Allow only HTTPS GETs to the exact host `tiles.openfreemap.org` on port 443 with approved paths, standard TLS verification, no redirects, credentials or arbitrary query strings. Reject unexpected resources before sending. Bound timeouts and decompressed response sizes before MapLibre buffers them. Disable HTTP logging and keep the action journal off.
3. Validate the [TileJSON](https://maplibre.org/maplibre-style-spec/sources/) from `/planet` before using its tile URLs. The provider's [generator](https://github.com/hyperknot/openfreemap/blob/c6d19d8e4a0c2f9ef34dece3400464f8b5a39701/linux_host/linux_host_lib/metadata_to_tilejson.py) and [routing configuration](https://github.com/hyperknot/openfreemap/blob/c6d19d8e4a0c2f9ef34dece3400464f8b5a39701/linux_host/linux_host_lib/nginx_config_gen.py) indicate a changing version in `/planet/{version}/{z}/{x}/{y}.pbf`. Check the origin, path structure and zoom range. Prefer supplying validated tile templates to the local source and fixed attribution links to the UI. Recheck every outgoing URL, including those derived from metadata.
4. Limit other requests to the reviewed Noto Sans stacks and numeric ranges under `/fonts/{fontstack}/{range}.pbf`, the [sprite JSON and PNG pairs](https://maplibre.org/maplibre-style-spec/sprite/) at `/sprites/ofm_f384/ofm` including high-density variants, and Liberty's `/natural_earth/ne2sr/{z}/{x}/{y}.png` relief. Reject raster requests for Dark.
5. Test [MapView](https://github.com/maplibre/maplibre-native/blob/android-v13.8.0/platform/android/MapLibreAndroid/src/main/java/org/maplibre/android/maps/MapView.java) during network loss and reconnection with the [approved debug permissions](#debug-map-dependency). Keep the map location component disabled.
6. [Ambient caching](https://maplibre.org/maplibre-native/android/api/-map-libre%20-native%20-android/org.maplibre.android.offline/-offline-manager/set-maximum-ambient-cache-size.html) defaults to 50 MB. Verify the [private directory and zero limit](#debug-map-privacy-controls) on a device. Check for an initial `mbgl-offline.db` in the default path. If privacy controls fail, leave the map unloaded and preserve the list.

#### OpenFreeMap desktop check

On 12 December 2026 the owner approved a live check from the project terminal. Python's default `urllib` client received HTTP 403 with [Cloudflare error 1010](https://developers.cloudflare.com/support/troubleshooting/http-status-codes/cloudflare-1xxx-errors/error-1010/) for the site, TileJSON and both styles. Cloudflare identifies this as a client signature rejection. Repeating the metadata requests with `User-Agent: PrezziCarburante-ProviderCheck/1.0 (+https://github.com/PicciHud/prezzicarburante)` returned HTTP 200. This identifies the desktop test only. The Android SDK's actual User-Agent remains untested.

**Metadata.** Two HTTPS GETs per JSON resource, with normal TLS checks, no redirects and a 1 MiB read limit, produced matching hashes across the two reads. All three responses used `application/json`. These sizes and hashes describe the observed responses and must not be used to pin future provider data.

| Resource | Body bytes | SHA-256 |
| --- | ---: | --- |
| [TileJSON](https://tiles.openfreemap.org/planet) | 19,254 | `d60d9c01175e10d95173a3cd379aa57e580daf95f089afe84014979d63233788` |
| [Liberty](https://tiles.openfreemap.org/styles/liberty) | 43,311 | `408245464e76791801a64393c403433d09e8110eb9516040f8dc2b62584eee2a` |
| [Dark](https://tiles.openfreemap.org/styles/dark) | 20,960 | `c90dbfd0e428f7ea40740c29e789167c24f79e91327761960e08c44ca8f7795e` |

After replacing `__TILEJSON_DOMAIN__` with `tiles.openfreemap.org` in the [pinned templates](#bundled-style-review), both parsed JSON objects equalled their live counterparts. Neither declared `font-faces`. TileJSON 3.0.0 advertised zoom levels 0–14 and 16 vector layers covering every source layer referenced by either style. The attribution linked OpenFreeMap, OpenMapTiles and OpenStreetMap. The single observed template was `https://tiles.openfreemap.org/planet/20261122_124456_pt/{z}/{x}/{y}.pbf`. Its version segment can change.

**Resource headers.** The public [Arese station 30892](#nearby-search-check-on-9-december-2026) fell within the advertised bounds. Local XYZ conversion gave `14/8604/5857` and `6/33/22`. Nine individual HTTPS HEAD requests to `tiles.openfreemap.org` with the same test identifier returned HTTP 200 without redirects. The tile paths disclosed the public reference area. No device position was used. No resource bodies were downloaded for these checks.

| Sample | Requests | Content-Type | Content-Length in bytes |
| --- | ---: | --- | --- |
| Vector tile at zoom 14 under the observed version | 1 | `application/vnd.mapbox-vector-tile` | Absent |
| `/natural_earth/ne2sr/6/33/22.png` | 1 | `image/png` | 325,105 |
| `/fonts/{fontstack}/0-255.pbf` for Noto Sans Regular, Bold and Italic | 3 | `application/x-protobuf` | Absent |
| `/sprites/ofm_f384/ofm.json` and `ofm@2x.json` | 2 | `application/json` | Absent |
| `/sprites/ofm_f384/ofm.png` and `ofm@2x.png` | 2 | `image/png` | 49,454 and 118,872 respectively |

Do not rely on Content-Length alone for size limits. HEAD cannot establish that a tile is populated, valid or usable by MapLibre. These checks cover one public area and one network environment. They do not establish national coverage or service availability on the owner's phone.

#### Map verification plan

- In an approved Android trial, check the actual client identification, resource requests, decoded sizes, normal and high-density sprites and visible attribution at the Arese reference point. Avoid bulk downloads. Reconfirm licences and provider terms at adoption.
- In step 2A, verify both runtime graphs, native revisions, strict checksums, merged manifest, ABI packaging and APK size. Once network controls exist, test rejection of unknown hosts, redirects, invalid metadata, complete fonts, malformed responses and excessive sizes with local fixtures. Confirm no requests from the list, at startup, before the first-use notice or after leaving the map.
- On device, verify both themes, credits, rotation, Back, state across tabs, price markers, ambiguous taps, empty and partial results, missing coordinates, offline behaviour and reconnection without Wi-Fi permission. Preserve the installed app, preferences and last search across updates. Use the [device checks](NOTES.md#debug-map-device-checks) to check for retained tile URLs and areas. Share only fixed summaries. The owner reported successful phone checks for search framing, price markers and the ambiguous-tap chooser. See the [merged revision and verification scope](NOTES.md#current-handoff).
