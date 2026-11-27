package de.emgeem.daplayer.radio;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import de.emgeem.daplayer.model.RadioStation;
import de.emgeem.daplayer.util.AppPaths;

public class StationStore {

    private static final String FILE_NAME = "stations.json";
    private static final int FORMAT_VERSION = 1;

    private final Path file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public StationStore() {
        this(new File(AppPaths.getConfigDirectory(), FILE_NAME).toPath());
    }
    public StationStore(Path file) {this.file = file;}

    private static class StationData {
        private int version = FORMAT_VERSION;
        private List<RadioStation> stations = new ArrayList<>();
    }

    public List<RadioStation> load() {
        if (!Files.isRegularFile(file)) {return new ArrayList<>();}
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            StationData data = gson.fromJson(reader, StationData.class);
            if (data == null || data.stations == null) {return new ArrayList<>();}
            data.stations.removeIf(s -> s == null || s.getUrl() == null || s.getUrl().isBlank());
            return data.stations;
        } catch (IOException | JsonParseException e) {
            System.err.println("Senderliste nicht lesbar: " + e.getMessage());
            backupBrokenFile();
            return new ArrayList<>();
        }
    }

    private void backupBrokenFile() {
        try {
            Path backup = file.resolveSibling(FILE_NAME + ".broken");
            Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
            System.err.println("Defekte Datei gesichert als: " + backup);
        } catch (IOException e) {
            System.err.println("Sicherung fehlgeschlagen: " + e.getMessage());
        }
    }

    public void save(List<RadioStation> stations) throws IOException {
        StationData data = new StationData();
        data.stations = new ArrayList<>(stations);
        Path temp = file.resolveSibling(FILE_NAME + ".tmp");
        try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
            gson.toJson(data, writer);
        }
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
