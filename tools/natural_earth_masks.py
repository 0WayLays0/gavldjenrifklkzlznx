#!/usr/bin/env python3
"""Natural Earth (public domain) to the masks the incursion's world is painted from: equirectangular, column 0 at
longitude -180, row 0 at the north pole; and the cities (lat, lon, population)."""
import json, sys
from PIL import Image, ImageDraw
src, out = sys.argv[1], sys.argv[2]
W, H = 2048, 1024

def xy(lon, lat):
    return ((lon + 180) / 360 * W, (90 - lat) / 180 * H)

def rings(geom):
    t = geom['type']
    polys = geom['coordinates'] if t == 'MultiPolygon' else [geom['coordinates']]
    for poly in polys:
        for k, ring in enumerate(poly):
            yield k, ring

def mask(files, keep=None):
    img = Image.new('L', (W, H), 0)
    d = ImageDraw.Draw(img)
    for f in files:
        data = json.load(open(src + '/' + f + '.geojson'))
        for feat in data['features']:
            p = feat['properties']
            cla = p.get('FEATURECLA') or p.get('featurecla')
            if keep and cla not in keep:
                continue
            for k, ring in rings(feat['geometry']):
                pts = [xy(lon, lat) for lon, lat, *_ in ring]
                if len(pts) > 2:
                    d.polygon(pts, fill=0 if k > 0 else 255)
    return img

mask(['ne_50m_land']).save(out + '/land.png', optimize=True)
mask(['ne_50m_lakes']).save(out + '/lakes.png', optimize=True)
mask(['ne_50m_glaciated_areas']).save(out + '/glaciers.png', optimize=True)
mask(['ne_50m_geography_regions_polys'], {'Range/mtn'}).save(out + '/ranges.png', optimize=True)
mask(['ne_50m_geography_regions_polys'], {'Desert'}).save(out + '/deserts.png', optimize=True)
mask(['ne_50m_geography_regions_polys'], {'Plateau'}).save(out + '/plateaus.png', optimize=True)
mask(['ne_50m_geography_regions_polys'], {'Tundra'}).save(out + '/tundra.png', optimize=True)
cities = []
for f in json.load(open(src + '/ne_50m_populated_places_simple.geojson'))['features']:
    p = f['properties']
    cities.append([round(p['latitude'], 3), round(p['longitude'], 3), int(p.get('pop_max') or 0)])
json.dump(cities, open(out + '/cities.json', 'w'), separators=(',', ':'))
print(len(cities), 'cities')
