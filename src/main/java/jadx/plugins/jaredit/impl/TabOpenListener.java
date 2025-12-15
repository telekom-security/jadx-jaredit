package jadx.plugins.jaredit.impl;

import jadx.plugins.jaredit.JarEdit;
import jadx.plugins.jaredit.utils.FileUtils;
import jadx.gui.ui.MainWindow;
import jadx.gui.ui.codearea.AbstractCodeContentPanel;
import jadx.gui.ui.tab.ITabStatesListener;
import jadx.gui.ui.tab.TabBlueprint;

public class TabOpenListener implements ITabStatesListener {
    private final MainWindow window;

    public TabOpenListener(MainWindow window) {
        this.window = window;
    }

    @Override
    public void onTabOpen(TabBlueprint blueprint) {
        for (var tab : window.getTabbedPane().getTabs()) {
            if (tab.getNode().equals(blueprint.getNode())) {
                if (!(tab instanceof AbstractCodeContentPanel)) return;
                FileUtils.loadCode(window, tab);

                var textArea = ((AbstractCodeContentPanel) tab).getCodeArea();
                FileUtils.tabContent.put(textArea, textArea.getText());

                JarEdit.LOG.debug("onTabOpen ran successfully");
            }
        }
    }
}
