# OffGridNav

**OffGridNav** is an offline-first Android travel and navigation companion built with **Kotlin**, **Jetpack Compose**, **Room**, and **osmdroid**. Designed for remote areas with unreliable or absent cellular coverage, it combines locally cached raster map tiles (`.mbtiles`), an interactive Point of Interest (POI) guide, and multi-region JSON configuration.

Piloted on **The Burren (County Clare, Ireland)**, the architecture is modular by design and can be adapted to any regions by supplying a new regional asset bundle—without hardcoding coordinates or filenames in the UI layer.

---

## Features

* **100% Offline Mapping:** Renders locally stored raster `.mbtiles` archives using `osmdroid` with `setUseDataConnection(false)`—no API keys or cloud servers required.
* **Multi-Region Configuration (`RegionConfig`):** Loads map bounds, initial center/zoom levels, display titles, and asset paths dynamically from `assets/regions/<regionSlug>/config.json` and caches them in memory.
* **Controlled Data Access:** Isolates UI screens from `AppDatabase`. The repository exposes reactive `Flow` reads and a single permitted state mutation, reducing the risk of unintended modification of reference POI data.
* **Bounds-Gated Offline Geolocation:** Uses Android's `LocationManager` (GPS/Network, no Google Play Services dependency) to track the user's location and display a marker **only** when coordinates fall within the active region's `BoundingBox`.
* **Reactive Search, Filtering & Favorites:** Instant in-memory search (title, description, subcategory) and category filtering over Room `Flow` streams, plus persistent favorites synchronized across the map, list, and detail views.

---

## Architecture & Security Design

The app follows a layered client-side architecture designed around offline reliability and data integrity:

1. **Presentation & Navigation Layer** (`Jetpack Compose`, `Jetpack Navigation`)  
   `MainActivity` passes the active `regionSlug` through `NavGraph` to screens (`MapScreen`, `PoiListScreen`, `FavoriteScreen`, `PoiDetailScreen`) and shared UI components.
2. **Configuration & Domain Access Layer** (`RegionConfig`, `PoiRepository`)  
   `RegionConfig` parses and caches region metadata from `assets`. `PoiRepository` serves as the single entry point for POI data and region configuration.
3. **Map & Visualization Layer** (`osmdroid`, `AppMapView`, `PoiMarkerIconFactory`)  
   Manages offline tile rendering, map scroll limits, category-styled marker caching, and bounds-gated user location tracking.
4. **Data Access Layer** (`Room`, `AppDatabase`, `PoiDao`)  
   Maintains region-isolated database instances cached in a thread-safe `ConcurrentHashMap`. `PoiDao` exposes parameterized, type-safe queries with reactive `Flow` updates.
5. **Local Storage & Assets Layer** (`filesDir`, `assets`)  
   Stores per-region runtime copies under `filesDir/regions/<regionSlug>/`.

### Security & Integrity Measures
* **Atomic Resource Unpacking:** When copying the database or `.mbtiles` archive from `assets` to `filesDir`, files are written to a `*.tmp` file first and renamed only after completion. Existing non-zero files are reused to prevent partial writes or corruption.
* **Private Storage Isolation:** Runtime databases and tile archives live in the app's private internal directory (`filesDir/regions/<regionSlug>/`), inaccessible to other standard apps on non-rooted devices.
* **Least-Privilege Data Layer:** Reference POI records are treated as read-only from the UI layer; only `toggleFavorite` is exposed through `PoiRepository`.
* **Parameterized Queries & Input Normalization:** Search queries are trimmed and matched case-insensitively; all database reads/writes go through typed Room DAO methods to prevent SQL injection.
* **Minimal Location Exposure:** Location permissions (`ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`) are requested at runtime, and off-region coordinates are ignored rather than plotted.

---

## Tech Stack

| Component | Technology |
| :--- | :--- |
| **Language** | Kotlin |
| **UI Toolkit** | Jetpack Compose (Material 3) |
| **Navigation** | Jetpack Navigation Compose |
| **Mapping** | osmdroid `6.1.20` (Offline MBTiles) |
| **Local Database** | Room (SQLite) + Kotlin `Flow` |
| **Geolocation** | Android `LocationManager` (GPS / Network) |

---

## Project Structure

```text
app/src/main/
├── assets/
│   └── regions/
│       └── burren/
│           ├── config.json              # Region bounds, zoom, titles, asset paths
│           ├── burren.db                # Pre-populated POI & town database
│           ├── burrenTiles.mbtiles      # Offline raster tile archive (QGIS)
│           └── photos/                  # Local POI images
├── java/com/example/offgridnav/
│   ├── MainActivity.kt                  # Entry point & regionSlug setup
│   ├── clases/
│   │   ├── PoiEntry.kt                  # Room entity for POIs
│   │   ├── Town.kt                      # Room entity for towns
│   │   ├── RegionConfig.kt              # JSON config loader & cache
│   │   ├── AppDatabase.kt               # ConcurrentHashMap-cached Room DBs
│   │   ├── PoiDao.kt                    # Typed Room DAO
│   │   └── PoiRepository.kt             # Region-scoped repository (read-only + toggleFavorite)
│   └── ui/
│       ├── navigation/                  # NavGraph & NavigationRow
│       ├── screens/                     # MapScreen, PoiListScreen, FavoriteScreen, PoiDetailScreen
│       ├── factories/                   # PoiMarkerIconFactory
│       └── views/                       # AppMapView, PoiDetailContent, PoiPhotoImage
└── res/drawable/
    └── ic_user_location.xml             # Red marker for in-bounds location
```

---

## Adding a New Region

To add another region:

1. Create a folder at `app/src/main/assets/regions/<regionSlug>/`.
2. Add your region's:
   * `<regionSlug>.db` (matching the `PoiEntry` / `Town` schema)
   * `<regionSlug>Tiles.mbtiles` (exported from QGIS)
   * `photos/` directory (optional local images)
   * `config.json` defining `slug`, `displayName`, `exploreTitle`, `storage` paths, and `map` (`initialCenter`, `initialZoom`, `minZoom`, `maxZoom`, `bounds`).
3. Pass the new `regionSlug` into `NavGraph` from `MainActivity`.

---

## License & Credits

* Map data © **OpenStreetMap** contributors.
* Offline tiles generated with **QGIS**.
* Built as a Bachelor's coursework project in Cybersecurity.