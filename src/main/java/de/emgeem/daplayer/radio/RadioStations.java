package de.emgeem.daplayer.radio;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import de.emgeem.daplayer.model.Playlist;
import de.emgeem.daplayer.model.RadioStation;

/** Senderliste + passende Playlist für den Controller + Speicher. */
public class RadioStations {

    private final StationStore store;
    private final List<RadioStation> stations;
    private final Playlist playlist = new Playlist("Radio");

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
        stations.remove(index);
        save();
    }

    private void save() {
        try {store.save(stations);}
        catch (IOException e) {System.err.println("Senderliste nicht gespeichert: " + e.getMessage());}
    }
}