package jadx.plugins.jaredit;

import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.formdev.flatlaf.intellijthemes.FlatAllIJThemes;
import jadx.plugins.jaredit.impl.*;
import jadx.plugins.jaredit.utils.FileUtils;
import jadx.plugins.jaredit.utils.PluginCacheManager;
import jadx.api.plugins.JadxPlugin;
import jadx.api.plugins.JadxPluginContext;
import jadx.api.plugins.JadxPluginInfo;
import jadx.api.plugins.JadxPluginInfoBuilder;
import jadx.gui.ui.MainWindow;
import jadx.gui.ui.codearea.AbstractCodeContentPanel;
import jadx.gui.ui.codearea.ClassCodeContentPanel;
import jadx.gui.ui.filedialog.FileDialogWrapper;
import jadx.gui.ui.filedialog.FileOpenMode;
import jadx.gui.ui.menu.JadxMenu;
import jadx.gui.ui.tab.ITabStatesListener;
import jadx.gui.ui.tab.TabbedPane;
import jadx.gui.ui.tab.TabsController;
import jadx.gui.utils.ui.ActionHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.util.*;
import java.util.List;

public class JarEdit implements JadxPlugin {
    public static final String PLUGIN_ID = "jadx-jaredit";
    public static final Logger LOG = LoggerFactory.getLogger(JarEdit.class);
    public static PluginOptions options;
    private MainWindow mainWindow;
    private JadxMenu menuBarEntry;
    private JToolBar toolBar;
    private final ArrayList<Component> toolBarComponents = new ArrayList<>();
    private TabCloseListener tabCloseListener;
    private TabOpenListener tabOpenListener;
    private final Set<String> darkThemes = new HashSet<>();
    private String iconExtension = "-light";

    @Override
    public JadxPluginInfo getPluginInfo() {
        return JadxPluginInfoBuilder.pluginId(PLUGIN_ID)
                .name("Jar Edit")
                .description("Directly edit and recompile jars in jadx")
                .requiredJadxVersion("1.5.2, r2472")
                .build();
    }

    @Override
    public void init(JadxPluginContext context) {
        PluginCacheManager.setCacheFolder(context.files().getPluginCacheDir().toFile());
        PluginCacheManager.loadSettings();
        PluginCacheManager.loadJdkPaths();

        darkThemes.addAll(List.of("FlatLaf Dark", "FlatLaf macOS Dark", "FlatLaf Darcula"));
        for (var theme : FlatAllIJThemes.INFOS)
            if (theme.isDark()) darkThemes.add(theme.getName());

        FileUtils.edited = new ArrayList<>();
        FileUtils.excluded = new ArrayList<>();
        FileUtils.LOG = LOG;

        // add menu action to gui
        var guiContext = context.getGuiContext();
        if (guiContext == null) return;
        mainWindow = (MainWindow) guiContext.getMainFrame();
        iconExtension = darkThemes.contains(mainWindow.getSettings().getLafTheme()) ? "-dark.svg" : "-light.svg";

        addMenuOption(mainWindow);

        // add custom TabStatesListeners to TabsController
        tabCloseListener = new TabCloseListener(mainWindow);
        try {
            var listenersField = TabsController.class.getDeclaredField("listeners");
            listenersField.setAccessible(true);
            @SuppressWarnings("unchecked")
            var listeners = (List<ITabStatesListener>) listenersField.get(mainWindow.getTabsController());
            listeners.add(0, tabCloseListener);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
        tabOpenListener = new TabOpenListener(mainWindow);
        mainWindow.getTabsController().addListener(tabOpenListener);

        try {
            updateKeyEventDispatchers();
        } catch (NoSuchMethodException | InvocationTargetException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }

        // custom keybind (Ctrl + S) to save edits of current tab
        var actionKey = PLUGIN_ID + ".saveAction";
        var saveShortcut = KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK);
        mainWindow.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(saveShortcut, actionKey);
        mainWindow.getRootPane().getActionMap().put(actionKey, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                save(mainWindow);
            }
        });

        guiContext.settings().setCustomSettingsGroup(new CustomSettingsGroup(iconExtension));

        loadEdited(mainWindow);

        options = new PluginOptions(mainWindow);
        context.registerOptions(options);
        if (options.isModeAPK()) {
            LOG.info("Plugin started in APK mode.");
            mainWindow.getProject().updatePluginOptions(options -> options.put("mode", "apk"));
            mainWindow.getProject().getPluginOption("mode");
        }
    }

    @Override
    public void unload() {
        // remove menubar entry for plugin
        if (mainWindow == null) return;
        mainWindow.getJMenuBar().remove(menuBarEntry);

        // remove TabStatesListeners
        if (tabCloseListener != null) mainWindow.getTabsController().removeListener(tabCloseListener);
        if (tabOpenListener != null) mainWindow.getTabsController().removeListener(tabOpenListener);

        // remove custom toolbar icon buttons
        if (toolBar == null || toolBarComponents.isEmpty()) return;
        var startIndex = toolBar.getComponentIndex(toolBarComponents.get(0));
        var endIndex = toolBar.getComponentIndex(toolBarComponents.get(toolBarComponents.size() - 1)) + 1;
        assert(endIndex < toolBar.getComponentCount());
        for (var i = endIndex; i >= startIndex; i--) {
            toolBar.remove(i);
        }

        // update UI
        mainWindow.getJMenuBar().updateUI();
        toolBar.updateUI();
    }

    private void addMenuOption(MainWindow window) {
        Optional<JToolBar> optionalToolbar = Optional.empty();
        for (var i = 0; i < window.getContentPane().getComponentCount(); i++)
            if (window.getContentPane().getComponent(i) instanceof JToolBar)
                optionalToolbar = Optional.of((JToolBar) window.getContentPane().getComponent(i));
        if (optionalToolbar.isEmpty())
            return;
        toolBar = optionalToolbar.get();

        menuBarEntry = new JadxMenu("Jar Edit", window.getShortcutsController());
        menuBarEntry.addMenuListener(new CustomMenuListener(window, menuBarEntry));
        menuBarEntry.setMnemonic(74);

        var menuBar = window.getJMenuBar();
        menuBar.add(menuBarEntry);

        var editMode = new ActionHandler("Edit Mode", () -> makeEditable(window));
        editMode.setIcon(new FlatSVGIcon(JarEdit.class.getResource("/icons/edit" + iconExtension)).derive(16, 16));
        editMode.setShortDescription("Make Editable");

        var save = new ActionHandler("Save", () -> save(window));
        save.setIcon(new FlatSVGIcon(JarEdit.class.getResource("/icons/save" + iconExtension)).derive(16, 16));
        save.setShortDescription("Save File");

        var exclude = new ActionHandler("Exclude", () -> exclude(window));
        exclude.setIcon(new FlatSVGIcon(JarEdit.class.getResource("/icons/block" + iconExtension)).derive(16, 16));
        exclude.setShortDescription("Exclude File");

        var compile = new ActionHandler("Compile", () -> compile(window));
        compile.setIcon(new FlatSVGIcon(JarEdit.class.getResource("/icons/compile" + iconExtension)).derive(16, 16));
        compile.setShortDescription("Compile");

        var folder = new ActionHandler("Jdk", () -> selectJdk(window));
        folder.setIcon(new FlatSVGIcon(JarEdit.class.getResource("/icons/folder" + iconExtension)).derive(16, 16));
        folder.setShortDescription("Select JDK");

        assert(toolBarComponents.isEmpty());
        var toolbarComponentCount = toolBar.getComponentCount();
        var link = toolBar.getComponent(toolbarComponentCount - 1);
        toolBar.remove(toolbarComponentCount - 1);
        toolBar.remove(toolbarComponentCount - 2);

        toolBarComponents.add(toolBar.add(editMode));
        toolBarComponents.add(toolBar.add(save));
        toolBarComponents.add(toolBar.add(exclude));
        toolBarComponents.add(toolBar.add(compile));
        toolBarComponents.add(toolBar.add(folder));

        toolBar.addSeparator();
        toolBar.add(Box.createHorizontalGlue());
        toolBar.add(link);

        toolBar.updateUI();
        menuBar.updateUI();
    }

    public static void makeEditable(MainWindow window) {
        var contentPanel = window.getTabbedPane().getSelectedContentPanel();
        if (!(contentPanel instanceof AbstractCodeContentPanel)) return;

        if (!FileUtils.saveCode(window, contentPanel, true)) return;

        if (contentPanel instanceof ClassCodeContentPanel) {
            var classCodePanel = (ClassCodeContentPanel) contentPanel;
            var javaCode = classCodePanel.getCodeArea();
            javaCode.setEditable(true);
            classCodePanel.getSmaliCodeArea().setEditable(true);
        } else {
            var abstractCodePanel = (AbstractCodeContentPanel) contentPanel;
            abstractCodePanel.getCodeArea().setEditable(true);
        }
    }

    public static void save(MainWindow window) {
        var contentPanel = window.getTabbedPane().getSelectedContentPanel();
        if (!(contentPanel instanceof AbstractCodeContentPanel)) return;

        FileUtils.saveCode(window, contentPanel, false);
    }

    public static void exclude(MainWindow window) {
        var contentPanel = window.getTabbedPane().getSelectedContentPanel();
        if (!(contentPanel instanceof AbstractCodeContentPanel)) return;

        FileUtils.excludeFile(window, contentPanel);
    }

    public static void compile(MainWindow window) {
        FileUtils.compile(window);
    }

    public static void selectJdk(MainWindow window) {
        var wrapper = new FileDialogWrapper(window, FileOpenMode.EXPORT);
        wrapper.setTitle("Select jdk bin path");
        var paths = new ArrayList<>(wrapper.show());

        if (paths.isEmpty()) return;
        assert(paths.size() == 1);

        var path = paths.get(0).toString();
        if (!(path.endsWith("/bin") || path.endsWith("\\bin"))) {
            JOptionPane.showMessageDialog(null, "Selected folder was not named 'bin'. Jdk directory was not changed.");
            return;
        }

        PluginCacheManager.addJdk(paths.get(0));
    }

    public void loadEdited(MainWindow window) {
        var projectPath = window.getProject().getProjectPath();
        if (projectPath == null) return;
        var editPath = projectPath + "-jaredit/";
        var root = new File(editPath);
        if (!root.exists()) return;
        try (var files = Files.walk(root.toPath())) {
            files.filter(Files::isRegularFile)
                    .forEach(file -> FileUtils.edited.add(root.toPath().relativize(file).toString()));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void updateKeyEventDispatchers() throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        KeyboardFocusManager.setCurrentKeyboardFocusManager(new DefaultKeyboardFocusManager());

        if (!PluginCacheManager.isTabInterceptDisabled()) {
            var interceptTabKey = TabbedPane.class.getDeclaredMethod("interceptTabKey");
            interceptTabKey.setAccessible(true);
            interceptTabKey.invoke(mainWindow.getTabbedPane());
        }

        var interceptCloseKey = TabbedPane.class.getDeclaredMethod("interceptCloseKey");
        interceptCloseKey.setAccessible(true);
        interceptCloseKey.invoke(mainWindow.getTabbedPane());
    }
}
