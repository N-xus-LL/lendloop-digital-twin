# lendloop-digital-twin

## Raster tile cache

Set `GEOAPIFY_API_KEY` in your environment or in a local `.env` file in the
project root. This works both with IntelliJ's launcher and Gradle `run` from
`assets/`. The key is only needed for tiles not already cached.

The map preloads a square 11 by 11 area (121 tiles), starting with
the central 5 by 5 tiles, then completing the 7 by 7, 9 by 9 and 11 by 11 squares.
Downloads run in a background worker; textures
are uploaded on the render thread. The initial camera zoom stays unchanged.
Arrow keys/WASD and dragging can explore the wider area after it loads.
The camera is limited to the last fully loaded square, including when zooming
or resizing, so incomplete tiles cannot appear as empty map areas. Until the
first square is ready, a loading message is shown. If a download fails, the
last complete square remains usable and a message explains the failure.

Tiles are stored persistently in `%USERPROFILE%\.lendloop\tile-cache` on Windows
(`~/.lendloop/tile-cache` elsewhere), separated by provider, style, image format,
zoom and tile coordinates. A valid cached tile is used without contacting the
map API, including after restarting the application. Missing or corrupt tiles
are fetched once per launch, without automatic retries. The first preload of
an uncached area therefore makes up to 121 map API requests. Existing cached
tiles are reused when expanding the area.

The cache has no automatic expiry. To refresh the map imagery, close the app
and remove the relevant cached tiles or style directory. Change `TILE_COLUMNS`
and `TILE_ROWS` in `Constants.kt` together to preload another square (use equal,
positive odd numbers at least `INITIAL_TILE_SIZE`). This cache applies to map
imagery, not the live locker API data.
