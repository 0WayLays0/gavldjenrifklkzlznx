# Earth masks for the incursion's world

Rasterised from [Natural Earth](https://www.naturalearthdata.com/) 1:50m vector data, which is in the public domain
("Everything here is public domain", natural-earth-vector's LICENSE.md). Equirectangular, 2048 x 1024, column 0 at
longitude -180, row 0 at the north pole:

- `land.png`, `lakes.png`, `glaciers.png`: ne_50m_land, ne_50m_lakes, ne_50m_glaciated_areas;
- `ranges.png`, `deserts.png`, `plateaus.png`, `tundra.png`: ne_50m_geography_regions_polys (Range/mtn, Desert,
  Plateau, Tundra);
- `cities.json`: ne_50m_populated_places_simple as [latitude, longitude, pop_max].

Made by `tools/natural_earth_masks.py <folder of the geojson files> tools/data/earth` (the geojson files from the
natural-earth-vector repository). `tools/incursion_assets.py` paints the world's maps from them.
