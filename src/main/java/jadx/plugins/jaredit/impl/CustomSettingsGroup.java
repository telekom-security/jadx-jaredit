package jadx.plugins.jaredit.impl;

import jadx.plugins.jaredit.ui.JDKsPanel;
import jadx.plugins.jaredit.utils.PluginCacheManager;
import jadx.api.plugins.gui.ISettingsGroup;
import jadx.gui.settings.ui.SettingsGroup;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ItemEvent;

public class CustomSettingsGroup implements ISettingsGroup {
    private final String iconExtension;

    public CustomSettingsGroup(String iconExtension) {
        this.iconExtension = iconExtension;
    }

    @Override
    public String getTitle() {
        return "Jar Edit";
    }

    @Override
    public void close(boolean save) {
        if (!save) return;

        PluginCacheManager.saveJdkPaths();
    }

    @Override
    public JComponent buildComponent() {
        JPanel options = new JPanel();
        options.setLayout(new BoxLayout(options, BoxLayout.PAGE_AXIS));
        options.add(this.buildBaseOptions());
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout());
        mainPanel.add(options, "First");
        mainPanel.add(this.buildJdksView(), "Center");
        return mainPanel;
    }

    private JPanel buildJdksView() {
        var list = new JDKsPanel(iconExtension);
        list.updateRows();
        var scrollPane = new JScrollPane(list);

        var footer = new JPanel(new FlowLayout(FlowLayout.LEFT));
        footer.setLayout(new BoxLayout(footer, BoxLayout.X_AXIS));

        var panel = new JPanel();
        panel.setLayout(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("JDKs"));
        panel.add(scrollPane, "Center");
        panel.add(footer, "Last");
        return panel;
    }

    private JComponent buildBaseOptions() {
        var removeIntercept = new JCheckBox();
        removeIntercept.setSelected(PluginCacheManager.isTabInterceptDisabled());
        removeIntercept.addItemListener(e -> {
            var isSelected = e.getStateChange() == ItemEvent.SELECTED;
            PluginCacheManager.setTabInterceptDisabled(isSelected);
            if (!isSelected)
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, "You have to restart jadx for the changes to take effect."));
            else
                KeyboardFocusManager.setCurrentKeyboardFocusManager(new DefaultKeyboardFocusManager());
        });

        var options = new SettingsGroup("Jar Edit");
        options.addRow("Remove tab-key interception", "Enabled: tab-key can be used to indent; Disabled: tab-key is intercepted by jadx", removeIntercept);
        return options.buildComponent();
    }
}
