package jadx.plugins.jaredit.utils;

import com.google.gson.*;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;

public class PluginCacheManager {
    private static File jdkCacheFile;
    private static File settingsFile;
    private static final ArrayList<Path> jdkPaths = new ArrayList<>();
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private static final Path defaultJdk = Path.of(System.getProperty("java.home"), "bin");
    private static Path selectedJdk;
    // settings
    private static boolean tabInterceptDisabled;

    public static void setCacheFolder(File cacheFolder) {
        jdkCacheFile = new File(cacheFolder, "jdks.json");
        settingsFile = new File(cacheFolder, "settings.json");
    }

    public static void loadJdkPaths() {
        jdkPaths.clear();
        if (jdkCacheFile.exists()) {
            try (var reader = Files.newBufferedReader(jdkCacheFile.toPath())) {
                var json = JsonParser.parseReader(reader);
                assert (json instanceof JsonObject);
                selectedJdk = Paths.get(((JsonObject) json).get("selected").getAsString());
                for (var path : ((JsonObject) json).get("paths").getAsJsonArray()) jdkPaths.add(Paths.get(path.getAsString()));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        jdkPaths.remove(defaultJdk);
        jdkPaths.sort(Path::compareTo);
        jdkPaths.add(0, defaultJdk);
    }

    public static void saveJdkPaths() {
        assert(!jdkPaths.isEmpty());
        var json = new JsonObject();
        json.addProperty("selected", selectedJdk.toString());
        // remove default jdk path
        jdkPaths.remove(0);
        var list = new JsonArray();
        for (var path : jdkPaths) list.add(path.toString());
        json.add("paths", list);
        try (var writer = new FileWriter(jdkCacheFile.getAbsoluteFile(), StandardCharsets.UTF_8)) {
            gson.toJson(json, writer);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        jdkPaths.add(0, defaultJdk);
    }

    public static void loadSettings() {
        if (settingsFile.exists()) {
            try (var reader = Files.newBufferedReader(settingsFile.toPath())) {
                var json = JsonParser.parseReader(reader);
                assert (json instanceof JsonObject);
                tabInterceptDisabled = json.getAsJsonObject().get("tabInterceptDisabled").getAsBoolean();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        } else
            tabInterceptDisabled = true;
    }

    public static void saveSettings() {
        var json = new JsonObject();
        json.addProperty("tabInterceptDisabled", tabInterceptDisabled);
        try (var writer = new FileWriter(settingsFile.getAbsoluteFile(), StandardCharsets.UTF_8)) {
            gson.toJson(json, writer);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void setTabInterceptDisabled(boolean state) {
        tabInterceptDisabled = state;
        saveSettings();
    }

    public static boolean isTabInterceptDisabled() {
        return tabInterceptDisabled;
    }

    public static ArrayList<Path> getJdkPaths() {
        return jdkPaths;
    }

    public static int getSelectedJdk() {
        if (jdkPaths.contains(selectedJdk))
            return jdkPaths.indexOf(selectedJdk);
        selectedJdk = jdkPaths.get(0);
        saveJdkPaths();
        return 0;
    }

    public static void setSelectedJdk(int index) {
        assert (index >= 0 && index < jdkPaths.size());
        selectedJdk = jdkPaths.get(index);
    }

    public static void removeJdk(int index) {
        assert (index > 0 && index < jdkPaths.size());
        jdkPaths.remove(index);
        saveJdkPaths();
    }

    public static void addJdk(Path jdkPath) {
        jdkPaths.add(jdkPath);
        selectedJdk = jdkPath;
        saveJdkPaths();
        loadJdkPaths();
    }
}
