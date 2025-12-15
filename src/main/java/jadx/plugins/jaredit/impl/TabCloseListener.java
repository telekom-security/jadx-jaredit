package jadx.plugins.jaredit.impl;

import jadx.plugins.jaredit.JarEdit;
import jadx.plugins.jaredit.utils.FileUtils;
import jadx.gui.treemodel.JNode;
import jadx.gui.ui.MainWindow;
import jadx.gui.ui.codearea.AbstractCodeContentPanel;
import jadx.gui.ui.panel.ContentPanel;
import jadx.gui.ui.tab.ITabStatesListener;
import jadx.gui.ui.tab.TabBlueprint;
import jadx.gui.ui.tab.TabbedPane;

import java.util.Map;

public class TabCloseListener implements ITabStatesListener {
    private final MainWindow mainWindow;
    private final TabbedPane tabbedPane;
    private final Map<JNode, ContentPanel> tabsMap;

    public TabCloseListener(MainWindow mainWindow) {
        this.mainWindow = mainWindow;
        this.tabbedPane = mainWindow.getTabbedPane();
        tabsMap = getTabsMap();
    }

    @SuppressWarnings("unchecked")
    private Map<JNode, ContentPanel> getTabsMap() {
        try {
            var tabsMapField = TabbedPane.class.getDeclaredField("tabsMap");
            tabsMapField.setAccessible(true);
            return (Map<JNode, ContentPanel>) tabsMapField.get(tabbedPane);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void onTabClose(TabBlueprint blueprint) {
        var tab = tabsMap.get(blueprint.getNode());
        if (tab == null) {
            JarEdit.LOG.info("Missing tab for node '" + blueprint + "'");
            return;
        }

        if (!(tab instanceof AbstractCodeContentPanel)) return;

        var textArea = ((AbstractCodeContentPanel) tab).getCodeArea();
        if (textArea == null) return;
        if (!(textArea.getText().equals(FileUtils.tabContent.getOrDefault(textArea, null)))) {
            FileUtils.saveCode(mainWindow, tab, false);
        }
        JarEdit.LOG.debug("onTabClose ran successfully");
    }
}
