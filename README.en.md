# egrn-offset — one imagery offset for all EGRN/PKK layers in JOSM

A JOSM plugin that applies the **same imagery offset** to all WMS
EGRN/PKK layers (cadastral parcels, buildings, structures, boundaries)
at once instead of editing each layer separately.

![Demo](docs/demo.gif)

## Why

Russian Rosreestr (PKK) layers often share the same georeferencing error.
Setting the offset for every layer by hand is tedious; this plugin applies
one offset to all selected layers and can move them together like a single
layer.

## Install

1. Download `egrn-offset.jar` from [Releases](../../releases).
2. Close JOSM.
3. Copy the jar to `%APPDATA%\JOSM\plugins\`.
4. Start JOSM. If the plugin is not enabled: `F12` → **Plugins** →
   tick **egrn-offset** → restart JOSM.

## Usage

1. **Data → Common offset for PKK layers…**
   or right-click any “WMS PKK …” layer → the same item.
2. Tick the layers. Layers with “PKK”, “EGRN” or “Rosreestr” in the name
   are ticked by default.
3. Choose a layer whose offset is already correct; `dx`/`dy` are
   filled from it.
4. Then either:
   - **Apply** — set these `dx`/`dy` on all ticked layers;
   - **Move with mouse** — open JOSM's normal “Adjust imagery offset”
     dialog. Drag the map or use the arrow keys: all ticked layers move
     together with the reference layer. **OK** keeps the offset for all,
     **Cancel** restores every layer.

## How it works

The plugin does not modify OSM data. It creates a normal JOSM
`OffsetBookmark` for each layer with the same `dx`/`dy` in metres and
the current projection code; JOSM then applies it to the tiles as usual.

The offset lives in the layer state. To keep it across a JOSM restart,
save the session (`.jos`) after adjusting; otherwise run the action again.

## Limitations

- Works with JOSM imagery layers (`AbstractTileSourceLayer`: WMS, TMS,
  Bing, Esri, etc.), not with vector layers.
- A common offset is correct only when all layers share the same
  georeferencing error. If one layer is already correct, it will be
  shifted too — untick it.
- The plugin does not validate or fix OSM object coordinates.

## Build

JDK 17 and `josm-latest.jar` are required:

```powershell
.\build.ps1 -JosmJar "C:\Users\gleb\Downloads\josm-latest.jar"
.\install.ps1
```

`install.ps1` refuses to run while JOSM is open: replacing a jar under a
running JOSM causes `NoClassDefFoundError`.

## AI usage

The code, README and release texts were prepared with an AI assistant
(OpenCode, DeepSeek). The idea, requirements, in-JOSM verification and
testing are the author's. AI was not used to obtain OSM data; the plugin
does not modify OSM data at all, only the imagery offset.

## License

GPL-3.0. See [LICENSE](LICENSE).
