package org.openstreetmap.josm.plugins.egrnoffset;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

import org.openstreetmap.josm.data.coor.EastNorth;
import org.openstreetmap.josm.data.imagery.ImageryInfo;
import org.openstreetmap.josm.data.imagery.OffsetBookmark;
import org.openstreetmap.josm.data.projection.ProjectionRegistry;
import org.openstreetmap.josm.gui.MainApplication;
import org.openstreetmap.josm.gui.layer.AbstractTileSourceLayer;
import org.openstreetmap.josm.gui.layer.ImageryLayer;
import org.openstreetmap.josm.gui.layer.Layer;

/**
 * Диалог: одно смещение для всех слоёв ПКК/ЕГРН.
 */
public final class EgrnOffsetDialog extends JDialog {

    private final List<ImageryLayer> layers = new ArrayList<>();
    private final List<JCheckBox> checks = new ArrayList<>();
    private final JComboBox<ImageryLayer> source = new JComboBox<>();
    private final JTextField dxField = new JTextField(8);
    private final JTextField dyField = new JTextField(8);

    public EgrnOffsetDialog(Window owner) {
        super(owner, "Общее смещение слоёв ПКК", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        collectLayers();
        if (!layers.isEmpty()) {
            build(owner);
        }
    }

    public boolean hasLayers() {
        return !layers.isEmpty();
    }

    private void collectLayers() {
        for (Layer layer : MainApplication.getLayerManager().getLayers()) {
            if (!(layer instanceof ImageryLayer)) {
                continue;
            }
            String name = layer.getName() == null ? "" : layer.getName().toLowerCase(Locale.ROOT);
            if (name.contains("пкк") || name.contains("егрн") || name.contains("росреестр")) {
                layers.add((ImageryLayer) layer);
                source.addItem((ImageryLayer) layer);
            }
        }
        Layer active = MainApplication.getLayerManager().getActiveLayer();
        if (active instanceof ImageryLayer && layers.contains(active)) {
            source.setSelectedItem(active);
        } else if (source.getItemCount() > 0) {
            source.setSelectedIndex(0);
        }
    }

    private void build(Window owner) {
        source.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof ImageryLayer) {
                    setText(((ImageryLayer) value).getName());
                }
                return this;
            }
        });
        source.addActionListener(e -> loadSource());

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        for (ImageryLayer layer : layers) {
            JCheckBox check = new JCheckBox(layer.getName(), true);
            checks.add(check);
            listPanel.add(check);
        }
        JScrollPane scroll = new JScrollPane(listPanel);
        scroll.setPreferredSize(new Dimension(430, Math.min(180, 26 * Math.max(1, layers.size()))));
        scroll.setBorder(BorderFactory.createTitledBorder("Слои ПКК/ЕГРН"));
        content.add(scroll, BorderLayout.NORTH);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        form.add(new JLabel("Взять смещение из:"));
        form.add(source);
        form.add(new JLabel("dx, м:"));
        form.add(dxField);
        form.add(new JLabel("dy, м:"));
        form.add(dyField);
        content.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JButton move = new JButton("Двигать мышью");
        JButton apply = new JButton("Применить");
        JButton cancel = new JButton("Отмена");
        move.setToolTipText("Обычное смещение: двигайте карту или стрелками, "
                + "отмеченные слои сдвинутся вместе");
        move.addActionListener(e -> moveWithMouse());
        apply.addActionListener(e -> apply());
        cancel.addActionListener(e -> dispose());
        buttons.add(move);
        buttons.add(apply);
        buttons.add(cancel);

        JPanel south = new JPanel(new BorderLayout());
        south.add(buttons, BorderLayout.NORTH);
        JLabel link = githubLink("https://github.com/Glebzilla/josm-egrn-offset",
                "<html>github.com/Glebzilla/<br>josm-egrn-offset</html>");
        link.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        south.add(link, BorderLayout.SOUTH);
        content.add(south, BorderLayout.SOUTH);

        setContentPane(content);
        pack();
        setLocationRelativeTo(owner);
        loadSource();
    }

    /** Маленькая ссылка на проект внизу диалога. */
    private static JLabel githubLink(String url, String text) {
        JLabel link = new JLabel(text);
        link.setFont(link.getFont().deriveFont(10f));
        link.setForeground(new java.awt.Color(0x77, 0x77, 0x77));
        link.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        link.setToolTipText(url);
        link.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                String error = org.openstreetmap.josm.tools.OpenBrowser.displayUrl(url);
                if (error != null) {
                    JOptionPane.showMessageDialog(link,
                            "Не удалось открыть браузер: " + error,
                            "egrn-offset", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        return link;
    }

    private void loadSource() {
        Object item = source.getSelectedItem();
        if (!(item instanceof ImageryLayer)) {
            return;
        }
        org.openstreetmap.josm.gui.layer.imagery.TileSourceDisplaySettings settings =
                settings((ImageryLayer) item);
        OffsetBookmark bookmark = settings == null ? null : settings.getOffsetBookmark();
        if (bookmark == null) {
            dxField.setText("0");
            dyField.setText("0");
            return;
        }
        EastNorth d = bookmark.getDisplacement();
        dxField.setText(format(d.east()));
        dyField.setText(format(d.north()));
    }

    private void moveWithMouse() {
        List<ImageryLayer> selected = new ArrayList<>();
        for (int i = 0; i < layers.size(); i++) {
            if (checks.get(i).isSelected()) {
                selected.add(layers.get(i));
            }
        }
        if (selected.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Отметьте хотя бы один слой.",
                    "Общее смещение ПКК", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Object item = source.getSelectedItem();
        ImageryLayer reference = item instanceof ImageryLayer && selected.contains(item)
                ? (ImageryLayer) item : selected.get(0);
        if (!(reference instanceof AbstractTileSourceLayer)) {
            JOptionPane.showMessageDialog(this,
                    "Этот слой не поддерживает обычное смещение снимка.",
                    "Общее смещение ПКК", JOptionPane.ERROR_MESSAGE);
            return;
        }
        dispose();
        EgrnOffsetMirror.start((AbstractTileSourceLayer<?>) reference, selected);
    }

    private void apply() {
        double dx;
        double dy;
        try {
            dx = parse(dxField.getText());
            dy = parse(dyField.getText());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "dx и dy должны быть числами в метрах.",
                    "Общее смещение ПКК", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String projection = ProjectionRegistry.getProjection().toCode();
        int count = 0;
        for (int i = 0; i < layers.size(); i++) {
            if (!checks.get(i).isSelected()) {
                continue;
            }
            ImageryLayer layer = layers.get(i);
            ImageryInfo info = layer.getInfo();
            String id = info == null || info.getId() == null ? "" : info.getId();
            String name = info == null || info.getName() == null ? layer.getName() : info.getName();
            OffsetBookmark bookmark = new OffsetBookmark(
                    projection, id, name, "ПКК (общее)", dx, dy, 0, 0);
            org.openstreetmap.josm.gui.layer.imagery.TileSourceDisplaySettings settings =
                    settings(layer);
            if (settings == null) {
                continue;
            }
            settings.setOffsetBookmark(bookmark);
            count++;
        }
        if (MainApplication.getMap() != null) {
            MainApplication.getMap().mapView.repaint();
        }
        JOptionPane.showMessageDialog(this,
                "Смещение " + format(dx) + " / " + format(dy) + " м применено к "
                        + count + " слоям.",
                "Общее смещение ПКК", JOptionPane.INFORMATION_MESSAGE);
        dispose();
    }

    private static org.openstreetmap.josm.gui.layer.imagery.TileSourceDisplaySettings settings(
            ImageryLayer layer) {
        return layer instanceof AbstractTileSourceLayer
                ? ((AbstractTileSourceLayer<?>) layer).getDisplaySettings() : null;
    }

    private static double parse(String text) {
        return Double.parseDouble(text.trim().replace(',', '.'));
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.3f", value);
    }
}
