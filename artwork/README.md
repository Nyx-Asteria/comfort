# Comfort icon

Owner-approved three-blade fan, orange ring, transparent source. Source is 99×99 RGBA. The stock HMG-API 1.1.0 tools/mkicon.sh recolors the silhouette and creates four 99×99 variants using its default 58-pixel glyph size. To reproduce from repository root using the pinned SDK's upstream source checkout:

```sh
sh /path/to/HMG-API/tools/mkicon.sh artwork/comfort-source.png hmgapi-comfort/icons 58
cp hmgapi-comfort/icons/icon.png hmgapi-comfort/app/res/drawable-xhdpi/ic_app.png
cp hmgapi-comfort/icons/icon_night.png hmgapi-comfort/app/res/drawable-night-xhdpi/ic_app.png
```

Original colors remain in the source; the launcher follows OEM gradient/disabled palettes. Do not regenerate the fan shape without owner approval.

SPARK tile: owner-approved sandstone airflow background, #CBB79C with #DDCCB4, #B6A087 and #A9937B contours kept clear of the original fan; dark brown lettering. Reproduce with artwork/render_tile.py. Icon and native launcher assets are unchanged.
