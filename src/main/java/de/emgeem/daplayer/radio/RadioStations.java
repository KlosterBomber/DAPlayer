package de.emgeem.daplayer.radio;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import de.emgeem.daplayer.model.Playlist;
import de.emgeem.daplayer.model.RadioStation;
import de.emgeem.daplayer.util.AppPaths;

/** Senderliste + passende Playlist für den Controller + Speicher. */
public class RadioStations {

    private final StationStore store;
    private final List<RadioStation> stations;
    private final Playlist playlist = new Playlist("Radio");
    private final File logoDirectory = new File(AppPaths.getConfigDirectory(), "logos");

    // KONSTRUKTOR ++++++++++==========++++++++++
    public RadioStations(StationStore store) {
        this.store = store;
        this.stations = new ArrayList<>(store.load());
        for (RadioStation station : stations) {playlist.addTrack(station.toTrack());}
    }

    // GETTER ++++++++++==========++++++++++
    /** Nur lesbar: Änderungen laufen über add/rename/remove. */
    public List<RadioStation> getStations() {return Collections.unmodifiableList(stations);}
    public Playlist getPlaylist() {return playlist;}
    public int size() {return stations.size();}

    public int indexOfUrl(String url) {
        for (int i = 0; i < stations.size(); i++) {
            if (stations.get(i).getUrl().equalsIgnoreCase(url.strip())) {return i;}
        }
        return -1;
    }

    // ÄNDERN ++++++++++==========++++++++++
    /** @return false, wenn die Adresse schon gespeichert ist */
    public boolean add(RadioStation station) {
        if (indexOfUrl(station.getUrl()) >= 0) {return false;}
        stations.add(station);
        playlist.addTrack(station.toTrack());
        save();
        return true;
    }

    public void rename(int index, String name) {
        RadioStation station = stations.get(index);
        station.setName(name);
        playlist.getTracks().get(index).setTitle(station.getDisplayName());
        save();
    }

    /** Entfernt nur aus der Senderliste; die Playlist erledigt controller.removeTrack(...). */
    public void remove(int index) {
        File logo = getLogoFile(stations.get(index));
        stations.remove(index);
        if (logo != null) {logo.delete();}
        save();
    }

    private void save() {
        try {store.save(stations);}
        catch (IOException e) {System.err.println("Senderliste nicht gespeichert: " + e.getMessage());}
    }

    public File getLogoFile(RadioStation station) {
        return station.getLogo() == null ? null : new File(logoDirectory, station.getLogo());
    }

    /** Speichert das Suchergebnis; data == null heißt: nichts gefunden. */
    public void storeLogo(String url, byte[] data) {
        int index = indexOfUrl(url);
        if (index < 0) {return;}    // Sender wurde inzwischen gelöscht
        String fileName = null;
        if (data != null) {
            fileName = Integer.toHexString(url.toLowerCase(Locale.ROOT).hashCode()) + ".img";
            try {
                Files.createDirectories(logoDirectory.toPath());
                Files.write(new File(logoDirectory, fileName).toPath(), data);
            } catch (IOException e) {
                System.err.println("Logo nicht gespeichert: " + e.getMessage());
                fileName = null;
            }
        }
        stations.get(index).setLogo(fileName);
        save();
    }
}