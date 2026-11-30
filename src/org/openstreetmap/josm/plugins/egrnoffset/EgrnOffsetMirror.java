package org.openstreetmap.josm.plugins.egrnoffset;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.Timer;

import org.openstreetmap.josm.actions.ImageryAdjustAction;
import org.openstreetmap.josm.data.coor.EastNorth;
import org.openstreetmap.josm.data.imagery.ImageryInfo;
import org.openstreetmap.josm.data.imagery.OffsetBookmark;
import org.openstreetmap.josm.data.projection.ProjectionRegistry;
import org.openstreetmap.josm.gui.MainApplication;
import org.openstreetmap.josm.gui.MapFrame;
import org.openstreetmap.josm.gui.layer.AbstractTileSourceLayer;
import org.openstreetmap.josm.gui.layer.ImageryLayer;
import org.openstreetmap.josm.gui.layer.imagery.TileSourceDisplaySettings;
import org.openstreetmap.josm.tools.Logging;

/**
 * Открывает обычное «Смещение снимка» для одного слоя и повторяет его
 * изменение на остальные слои ПКК. Так работают и мышь, и стрелки,
 * и стандартный диалог JOSM.
 */
final class EgrnOffsetMirror {

    private final AbstractTileSourceLayer<?> source;
    private final List<ImageryLayer> targets = new ArrayList<>();
    private final Map<ImageryLayer, OffsetBookmark> before = new LinkedHashMap<>();
    private final ImageryAdjustAction adjust;
    private final EastNorth initial;
    private EastNorth last;
    private final Timer timer;

    private EgrnOffsetMirror(AbstractTileSourceLayer<?> source, List<ImageryLayer> layers) {
        this.source = source;
        this.adjust = new ImageryAdjustAction(source);
        this.initial = displacement(source);
        this.last = initial;
        for (ImageryLayer layer : layers) {
            if (layer != source && layer instanceof AbstractTileSourceLayer) {
                targets.add(layer);
                before.put(layer, ((AbstractTileSourceLayer<?>) layer)
                        .getDisplaySettings().getOffsetBookmark());
            }
        }
        this.timer = new Timer(100, e -> tick());
        timer.setRepeats(true);
    }

    static void start(AbstractTileSourceLayer<?> source, List<ImageryLayer> layers) {
        EgrnOffsetMirror mirror = new EgrnOffsetMirror(source, layers);
        mirror.adjust.actionPerformed(null);
        mirror.timer.start();
    }

    private void tick() {
        MapFrame map = MainApplication.getMap();
        if (map == null || map.mapMode != adjust) {
            finish();
            return;
        }
        EastNorth current = displacement(source);
        EastNorth delta = current.subtract(last);
        if (Math.abs(delta.east()) < 1e-6 && Math.abs(delta.north()) < 1e-6) {
            return;
        }
        last = current;
        for (ImageryLayer layer : targets) {
            shift(layer, delta);
        }
        if (map.mapView != null) {
            map.mapView.repaint();
        }
    }

    private void finish() {
        timer.stop();
        EastNorth current = displacement(source);
        boolean changed = Math.abs(current.east() - initial.east()) > 1e-6
                || Math.abs(current.north() - initial.north()) > 1e-6;
        if (!changed) {
            // В обычном диалоге нажали «Отмена» — возвращаем остальные слои.
            for (Map.Entry<ImageryLayer, OffsetBookmark> e : before.entrySet()) {
                TileSourceDisplaySettings settings = settings(e.getKey());
                if (settings != null) {
                    settings.setOffsetBookmark(e.getValue());
                }
            }
            Logging.info("egrn-offset: смещение отменено");
        } else {
            Logging.info("egrn-offset: общее смещение применено");
        }
        if (MainApplication.getMap() != null && MainApplication.getMap().mapView != null) {
            MainApplication.getMap().mapView.repaint();
        }
    }

    private static void shift(ImageryLayer layer, EastNorth delta) {
        TileSourceDisplaySettings settings = settings(layer);
        if (settings == null) {
            return;
        }
        OffsetBookmark old = settings.getOffsetBookmark();
        EastNorth base = old == null ? EastNorth.ZERO : old.getDisplacement();
        EastNorth next = base.add(delta);
        ImageryInfo info = layer.getInfo();
        String id = info == null || info.getId() == null ? "" : info.getId();
        String name = info == null || info.getName() == null ? layer.getName() : info.getName();
        settings.setOffsetBookmark(new OffsetBookmark(
                ProjectionRegistry.getProjection().toCode(), id, name, "ПКК (общее)",
                next.east(), next.north(), 0, 0));
    }

    private static EastNorth displacement(ImageryLayer layer) {
        TileSourceDisplaySettings settings = settings(layer);
        OffsetBookmark bookmark = settings == null ? null : settings.getOffsetBookmark();
        return bookmark == null ? EastNorth.ZERO : bookmark.getDisplacement();
    }

    private static TileSourceDisplaySettings settings(ImageryLayer layer) {
        return layer instanceof AbstractTileSourceLayer
                ? ((AbstractTileSourceLayer<?>) layer).getDisplaySettings() : null;
    }
}
