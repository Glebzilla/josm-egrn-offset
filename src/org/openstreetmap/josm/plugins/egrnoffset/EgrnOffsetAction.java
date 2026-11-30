package org.openstreetmap.josm.plugins.egrnoffset;

import java.awt.event.ActionEvent;

import org.openstreetmap.josm.actions.JosmAction;
import org.openstreetmap.josm.gui.MainApplication;

/**
 * Пункт меню «Данные → Общее смещение слоёв ПКК…».
 */
public class EgrnOffsetAction extends JosmAction {

    public EgrnOffsetAction() {
        super();
        putValue(NAME, "Общее смещение слоёв ПКК…");
        putValue(SHORT_DESCRIPTION,
                "Задать одинаковое смещение всем слоям ПКК/ЕГРН");
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (MainApplication.getMap() == null) {
            return;
        }
        EgrnOffsetDialog dialog = new EgrnOffsetDialog(MainApplication.getMainFrame());
        if (dialog.hasLayers()) {
            dialog.setVisible(true);
        } else {
            dialog.dispose();
            javax.swing.JOptionPane.showMessageDialog(MainApplication.getMainFrame(),
                    "В списке слоёв нет слоёв с «ПКК», «ЕГРН» или «Росреестр» в названии.",
                    "Общее смещение ПКК", javax.swing.JOptionPane.INFORMATION_MESSAGE);
        }
    }
}
