package jadx.plugins.jaredit.ui;

import jadx.plugins.jaredit.utils.PluginCacheManager;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

public class JDKsPanel extends JPanel {
    private final List<JDKsRow> rows = new ArrayList<>();
    private final String iconExtension;

    public JDKsPanel(String iconExtension) {
        this.iconExtension = iconExtension;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));
    }

    public void updateRows() {
        for (var row : rows)
            this.remove(row);
        rows.clear();

        var paths = PluginCacheManager.getJdkPaths();
        var selected = PluginCacheManager.getSelectedJdk();
        for (int i = 0; i < paths.size(); i++) {
            var row = new JDKsRow(this, i, iconExtension, paths.get(i), i == selected);
            rows.add(row);
            this.add(row);
        }

        updateUI();
    }

    public void selectJdk(int index) {
        PluginCacheManager.setSelectedJdk(index);
        PluginCacheManager.saveJdkPaths();
        updateRows();
    }

    public void removeJdk(int index) {
        PluginCacheManager.removeJdk(index);
        updateRows();
    }
}
