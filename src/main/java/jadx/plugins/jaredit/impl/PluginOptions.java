package jadx.plugins.jaredit.impl;

import jadx.plugins.jaredit.JarEdit;
import jadx.api.plugins.options.OptionFlag;
import jadx.api.plugins.options.impl.BasePluginOptionsBuilder;
import jadx.gui.ui.MainWindow;

import java.util.Objects;

public class PluginOptions extends BasePluginOptionsBuilder {
    private String mode = "jar";
    private final MainWindow window;

    public PluginOptions(MainWindow window) {
        this.window = window;
    }

    @Override
    public void registerOptions() {
        strOption(JarEdit.PLUGIN_ID + ".mode")
                .defaultValue("jar")
                .flags(OptionFlag.PER_PROJECT, OptionFlag.HIDE_IN_GUI)
                .description("Indicates type of software to edit.")
                .setter(v -> mode = v);
    }

    public boolean isModeAPK() {
        var projectAPK = false;
        if (window.getProject().getPluginOption("mode") != null)
            projectAPK = Objects.requireNonNull(window.getProject().getPluginOption("mode")).equalsIgnoreCase("apk");
        return mode.equalsIgnoreCase("apk") || projectAPK;
    }
}
