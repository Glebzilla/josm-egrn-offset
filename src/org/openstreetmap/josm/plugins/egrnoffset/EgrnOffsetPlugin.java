package org.openstreetmap.josm.plugins.egrnoffset;

import org.openstreetmap.josm.gui.MainApplication;
import org.openstreetmap.josm.gui.MainMenu;
import org.openstreetmap.josm.gui.MapFrame;
import org.openstreetmap.josm.gui.layer.AbstractTileSourceLayer;
import org.openstreetmap.josm.plugins.Plugin;
import org.openstreetmap.josm.plugins.PluginInformation;
import org.openstreetmap.josm.tools.Logging;

/**
 * Общее смещение для всех слоёв ПКК/ЕГРН.
 */
public class EgrnOffsetPlugin extends Plugin {

    private boolean added;

    public EgrnOffsetPlugin(PluginInformation info) {
        super(info);
        MainApplication.addAndFireMapFrameListener(this::mapFrameInitialized);
        // Пункт меню не зависит от карты: ждём только готовое главное меню.
        Thread waiter = new Thread(() -> {
            for (int i = 0; i < 240; i++) {
                if (MainApplication.getMenu() != null) {
                    javax.swing.SwingUtilities.invokeLater(this::installAction);
                    return;
                }
                try {
                    Thread.sleep(500);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }, "egrn-offset-wait");
        waiter.setDaemon(true);
        waiter.start();
    }

    @Override
    public void mapFrameInitialized(MapFrame oldFrame, MapFrame newFrame) {
        if (newFrame != null) {
            installAction();
        }
    }

    private synchronized void installAction() {
        if (added) {
            return;
        }
        added = true;
        try {
            EgrnOffsetAction action = new EgrnOffsetAction();
            if (MainApplication.getMenu() != null) {
                MainMenu.add(MainApplication.getMenu().dataMenu, action);
            }
            AbstractTileSourceLayer.registerMenuAddition(action);
            Logging.info("egrn-offset: пункт меню установлен");
        } catch (Throwable t) {
            Logging.error("egrn-offset: не удалось установить пункт меню: " + t);
            Logging.error(t);
        }
    }
}
