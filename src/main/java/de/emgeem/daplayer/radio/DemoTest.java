package de.emgeem.daplayer.radio;

import java.util.List;

import de.emgeem.daplayer.model.RadioStation;

public class DemoTest {

    public static void main(String[] args) throws Exception {
        StationStore store = new StationStore();
        List<RadioStation> list = store.load();
        System.out.println("Geladen: " + list.size());
        list.add(new RadioStation("Antenne Brandenburg",
                "https://dispatcher.rndfnk.com/rbb/antennebrandenburg/live/mp3/mid"));
        store.save(list);
        System.out.println("Gespeichert. Jetzt nochmal starten.");
    }
}