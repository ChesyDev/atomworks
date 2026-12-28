# Create: Atomworks wiki

VitePress site for the mod. Recipes, elements, fluids, ore generation, advancements, tooltips and the numbers of the reactor and the accelerator are read from the mod itself, so build the mod's assets again before the wiki when the content changes.

```bash
python tools/build_assets.py   # from the repository root, when mod content changed
cd docs
npm install
npm run dev                    # syncs data, then serves http://localhost:5173
npm run build                  # syncs data, then builds to .vitepress/dist
```

`npm run sync` (run automatically by `dev` and `build`) writes files that git ignores:

| File | Source |
| --- | --- |
| `.vitepress/data/data.json` | `common/src/generated/resources`, the NeoForge recipes, the lists in `common/src/main/resources/atomworks` and constants from the Java source |
| `elements/<id>.md` | One page per element |
| `public/items/` | Textures of flat items |
| `public/pictures/`, `public/logo.png` | `docs/images`, `docs/banner.png` and the mod logo |

The sync stops with an error when a constant or a tag it needs is gone. Fix `scripts/sync-data.mjs` then.

Numbers that are written by hand are the tool and armour stats in `guide/equipment.md` (from `EquipmentContent` and `EquipmentTiers`) and the item doses in `guide/radiation.md` (from `RadiationSources`).

## Icons

- Flat items use the texture from the mod.
- Blocks and 3D items are rendered by `python scripts/render-icons.py` into `public/icons/`, which is in git because the script needs the Create and Minecraft jars from the Gradle cache. Run it after a model or texture changed. It needs numpy and Pillow.
- Vanilla items load from `https://storage.googleapis.com/coolerpromc/textures/minecraft/`.
- Items of Create show their initials. Their textures are not ours to copy.

## Layout

```
docs/
  .vitepress/config.mts      site config, nav and sidebar
  .vitepress/theme/          theme, data helpers and Vue components
  guide/ machines/ power/    pages
  scripts/sync-data.mjs      reads data from the mod
  scripts/render-icons.py    draws icons of 3D models
```

`DESIGN.md`, `JAVA.md` and `images/` are for the repository and not part of the site.

## Publishing

`.github/workflows/docs.yml` builds the site and deploys it to GitHub Pages on every push to the default branch, or when run by hand from the Actions tab. Enable it once under **Settings > Pages > Source: GitHub Actions**. For a custom domain, set `DOCS_BASE: /` in the workflow.
