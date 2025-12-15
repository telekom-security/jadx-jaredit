package jadx.plugins.jaredit.utils;

import jadx.plugins.jaredit.JarEdit;
import jadx.gui.ui.MainWindow;
import jadx.gui.ui.codearea.AbstractCodeContentPanel;
import jadx.gui.ui.filedialog.FileDialogWrapper;
import jadx.gui.ui.filedialog.FileOpenMode;
import jadx.gui.ui.panel.ContentPanel;
import org.slf4j.Logger;

import javax.swing.*;
import javax.swing.text.JTextComponent;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class FileUtils {
    public static List<String> edited;
    public static List<String> excluded;
    public static Logger LOG;
    public static final Map<JTextComponent, String> tabContent = new HashMap<>();
    
    public static boolean saveCode(MainWindow mainWindow, ContentPanel contentPanel, boolean newEdit) {
        if (!(contentPanel instanceof AbstractCodeContentPanel)) return false;

        var path = getPathFromPanel((AbstractCodeContentPanel) contentPanel);
        if (path == null) return false;

        var projectPath = mainWindow.getProject().getProjectPath();
        if (projectPath == null) return false;

        if (!newEdit && !edited.contains(path))
            return false;

        var root = new File(projectPath + "-jaredit");
        var file = new File(root, path);
        try {
            JTextComponent textArea = ((AbstractCodeContentPanel) contentPanel).getCodeArea();
            var codeContent = textArea.getText();

            Files.createDirectories(file.getParentFile().toPath());
            if (!file.exists()) {
                var res = JOptionPane.showConfirmDialog(null,
                        "Do you want to start editing on '" + path + "'?",
                        "Edit Mode",
                        JOptionPane.YES_NO_OPTION);

                if (res == JOptionPane.NO_OPTION) {
                    LOG.info("Canceled edit mode for '" + path + "'");
                    return false;
                }

                edited.add(root.toPath().relativize(file.toPath()).toString());
                LOG.info("Updated list of edited files: " + edited);

                if (file.createNewFile())
                    LOG.info("Save file created at '" + file.getAbsolutePath() + "'");
                try (var writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
                    writer.write(codeContent);

                    tabContent.put(textArea, codeContent);
                    LOG.info("Code saved to '" + file.getAbsolutePath() + "'");
                }
                return true;
            }

            var fileContent = Files.readString(file.toPath());
            if (fileContent.equals(codeContent)) {
                LOG.info("No changes detected, '" + file.getAbsolutePath() + "' is up-to-date");
                return true;
            }

            var res = JOptionPane.showConfirmDialog(null,
                    "Do you want to save the changes made to '" + path + "'",
                    "Save changes",
                    JOptionPane.YES_NO_OPTION);

            if (res == JOptionPane.NO_OPTION) {
                LOG.info("Changes to '" + path + "' were not saved");
                return false;
            }
            try (var writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
                writer.write(codeContent);
                LOG.info("Changes saved to '" + file.getAbsolutePath() + "'");
            }
        } catch (IOException ex) {
            throw new RuntimeException(ex);
        }

        return true;
    }

    public static void excludeFile(MainWindow window, ContentPanel contentPanel) {
        if (!(contentPanel instanceof AbstractCodeContentPanel)) return;

        var path = getPathFromPanel((AbstractCodeContentPanel) contentPanel);
        if (path == null) return;

        var projectPath = window.getProject().getProjectPath();
        if (projectPath == null) return;

        if (excluded.contains(path)) return;

        var res = JOptionPane.showConfirmDialog(null,
                "Do you want to exclude the file '" + path + "' in the updated jar?",
                "Exclude Mode",
                JOptionPane.YES_NO_OPTION);

        if (res == JOptionPane.NO_OPTION) {
            LOG.info("Canceled exclusion for '" + path + "'");
            return;
        }

        var root = new File(projectPath + "-jaredit");
        var file = new File(root, path);

        excluded.add(root.toPath().relativize(file.toPath()).toString());
        LOG.info("Updated list of excluded files: " + excluded);
    }

    public static void loadCode(MainWindow mainWindow, ContentPanel contentPanel) {
        if (!(contentPanel instanceof AbstractCodeContentPanel)) return;

        var path = getPathFromPanel((AbstractCodeContentPanel) contentPanel);
        if (path == null) return;

        var projectPath = mainWindow.getProject().getProjectPath();
        if (projectPath == null) return;

        if (!edited.contains(path)) return;

        var editPath = projectPath + "-jaredit";
        var file = new File(editPath, path);
        if (!file.exists()) {
            LOG.warn("File: '" + file.getAbsolutePath() + "' does not exists.");
            return;
        }

        try {
            var text = Files.readString(file.toPath());
            ((AbstractCodeContentPanel) contentPanel).getCodeArea().setText(text);
            LOG.info("Successfully loaded code from '" + file.getAbsolutePath() + "'");
        } catch (IOException e) {
            LOG.error("An error occurred while trying to read '" + file.getAbsolutePath() + "'");
        }
    }

    public static void compile(MainWindow window) {
        var rootPath = new File(window.getProject().getProjectPath() + "-jaredit/");
        if (!rootPath.exists()) return;

        // generate class path string
        var wrapper = new FileDialogWrapper(window, FileOpenMode.CUSTOM_OPEN);
        wrapper.setTitle("Select all classes you want to add to the class path");
        var paths = new ArrayList<>(wrapper.show());
        var filePaths = window.getProject().getFilePaths();
        paths.addAll(filePaths);
        var pathStrings = paths.stream().distinct().map(Path::toString).sorted().collect(Collectors.toList());
        LOG.info("The following file paths will be added to compile: " + pathStrings);
        var cp = String.join(":", pathStrings);

        // get java path from plugin settings
        String jarPath = "jar", javacPath = "javac";
        var jdkPath = PluginCacheManager.getJdkPaths().get(PluginCacheManager.getSelectedJdk()).toString();
        jarPath = new File(jdkPath, jarPath).getAbsolutePath();
        javacPath = new File(jdkPath, javacPath).getAbsolutePath();
        LOG.info("Using jdk in file: " + jdkPath);

        // generate updated jar for each input file
        for (Path filePath : filePaths) {
            var jarName = filePath.getFileName().toString();
            var extractedPath = new File(filePath + "-extracted/");
            var ignored = extractedPath.mkdirs();
            try {
                LOG.info("Extracting '" + jarName + "' to '" + extractedPath + "'");
                var builder = new ProcessBuilder();
                builder.command(jarPath, "xf", filePath.toAbsolutePath().toString());
                builder.directory(extractedPath);
                if (printResults(builder.start())) {
                    LOG.error("Error occurred while extracting '" + jarName + "', stopping process!");
                    return;
                }

                LOG.info("Recompiling and replacing edited class files");
                for (var file : edited) {
                    if (!file.startsWith(jarName + "/")) continue;
                    if (excluded.contains(file.substring(0, file.length() - 4) + "class")) {
                        LOG.info("Skipping compile step for '" + file + "' (excluded)");
                        continue;
                    }
                    LOG.info("Compiling '" + file + "'");
                    builder.command(javacPath, "-cp", cp, "-proc:none", "-Xlint:none", "-d", extractedPath.getAbsolutePath(), file);
                    builder.directory(new File(rootPath, jarName));
                    if (printResults(builder.start())) {
                        LOG.error("Error occurred during compile step, stopping process!");
                        return;
                    }
                }

                LOG.info("Rebuild jar with edited class files");
                if (new File(extractedPath, "META-INF/MANIFEST.MF").exists())
                    builder.command(jarPath, "cfm", "../updated-" + jarName, "META-INF/MANIFEST.MF", ".");
                else
                    builder.command(jarPath, "cf", "../updated-" + jarName, ".");
                builder.directory(extractedPath);
                if (printResults(builder.start())) {
                    LOG.error("Error occurred while rebuilding, stopping process!");
                    return;
                }

                LOG.info("Removing extracted '" + jarName + "' for cleanup: ");
                if (System.getProperty("os.name").toLowerCase().startsWith("windows"))
                    builder.command("powershell.exe", "-command", "rm -r " + extractedPath.getName());
                else
                    builder.command("rm", "-r", extractedPath.getName());
                builder.directory(extractedPath.getParentFile());
                if (printResults(builder.start())) {
                    LOG.error("Error occurred while removing extracted jar!");
                    return;
                }

                LOG.info("Successfully generated updated '" + jarName + "' at '" + new File(extractedPath.getParentFile(), "updated-" + jarName).getAbsolutePath() + "'");
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        LOG.info("Successfully generated updated jars.");
    }

    /**
     * Print output of process pipeline to jadx log
     * @param process A process
     * @return true if error or warning was logged, false if process ran smoothly
     * @throws IOException shouldn't happen in practice, since process should always return appropriate streams
     */
    public static boolean printResults(Process process) throws IOException {
        var reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
        var error = new BufferedReader(new InputStreamReader(process.getErrorStream()));
        final boolean[] success = {true};
        reader.lines().forEachOrdered(LOG::info);
        error.lines().forEachOrdered(s -> {
            if (!s.startsWith("Note: ")) {
                if (success[0]) success[0] = false;
                LOG.error(s);
            }
        });
        return !success[0];
    }

    public static String getPathFromPanel(AbstractCodeContentPanel contentPanel) {
        var inputFile = contentPanel.getNode().getJavaNode().getTopParentClass().getClassNode().getInputFileName().split(":", 2);
        if (inputFile.length != 2) {
            JarEdit.LOG.error("Input file name does not include .jar origin: '" + inputFile[0] + "'");
            return null;
        }
        return Path.of(inputFile[0], inputFile[1].replace(".class", "").replaceAll("\\.", "/") + ".java").toString();
    }
}
