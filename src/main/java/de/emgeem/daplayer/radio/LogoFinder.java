package de.emgeem.daplayer.radio;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;

import javafx.scene.image.Image;

/** Sucht Senderlogos bei Radio Browser. Alle Methoden blockieren: nur im Hintergrund aufrufen. */
public class LogoFinder {

    private static final String[] SERVERS = {
        "de1.api.radio-browser.info",
        "de2.api.radio-browser.info",
        "nl1.api.radio-browser.info"
    };
    private static final String USER_AGENT = "DAPlayer/0.6.0";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).followRedirects(HttpClient.Redirect.NORMAL).build();
    private final Gson gson = new Gson();

    /** Ein Eintrag der Antwort; Gson füllt nur die Felder, die es hier gibt. */
    private static class Entry {
        String name;
        String url;
        @SerializedName("url_resolved") String urlResolved;
        String favicon;
    }

    // ÖFFENTLICH +++++=====+++++=====+++++
    /** @return die Bilddaten eines lesbaren Logos, oder null */
    public byte[] findLogo(String name, String streamUrl) {
        if (name == null || name.isBlank()) {return null;}
        Entry best = pick(search(name), name, streamUrl);
        if (best == null) {return null;}
        byte[] data = download(best.favicon);
        return isReadableImage(data) ? data : null;
    }

    // SUCHE +++++=====+++++=====+++++
    private Entry[] search(String name) {
        String term = URLEncoder.encode(name.strip(), StandardCharsets.UTF_8).replace("+", "%20");
        for (String server : SERVERS) {
            try {
                HttpRequest request = HttpRequest.newBuilder(URI.create("https://" + server + "/json/stations/byname/" + term))
                                                 .header("User-Agent", USER_AGENT)
                                                 .timeout(TIMEOUT)
                                                 .GET()
                                                 .build();
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) {continue;}
                Entry[] entries = gson.fromJson(response.body(), Entry[].class);
                return entries != null ? entries : new Entry[0];
            } catch (IOException | JsonParseException e) {
                // nächsten Server probieren
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return new Entry[0];
            }
        }
        return new Entry[0];
    }

    /** Erst passende Adresse, sonst gleicher Name; immer nur Einträge mit Logo. */
    private static Entry pick(Entry[] entries, String name, String streamUrl) {
        String target = normalize(streamUrl);
        for (Entry e : entries) {
            if (!hasText(e.favicon)) {continue;}
            if (target.equals(normalize(e.url)) || target.equals(normalize(e.urlResolved))) {return e;}
        }
        for (Entry e : entries) {
            if (hasText(e.favicon) && e.name != null && e.name.strip().equalsIgnoreCase(name.strip())) {return e;}
        }
        return null;
    }

    /** "HTTPS://Stream.de/live/" -> "stream.de/live" */
    private static String normalize(String url) {
        if (url == null) {return "";}
        String s = url.strip().toLowerCase(Locale.ROOT);
        for (String prefix : List.of("https://", "http://")) {
            if (s.startsWith(prefix)) {s = s.substring(prefix.length());}
        }
        while (s.endsWith("/")) {s = s.substring(0, s.length() - 1);}
        return s;
    }

    private static boolean hasText(String s) {return s != null && !s.isBlank();}

    // BILD +++++=====+++++=====+++++
    private byte[] download(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url.strip()))
                                             .header("User-Agent", USER_AGENT)
                                             .timeout(TIMEOUT)
                                             .GET()
                                             .build();
            HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            return response.statusCode() == 200 ? response.body() : null;
        } catch (IOException | IllegalArgumentException e) {
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    /** JavaFX liest PNG, JPG, GIF, BMP; SVG, ICO, WebP scheitern hier. */
    private static boolean isReadableImage(byte[] data) {
        if (data == null || data.length == 0) {return false;}
        Image image = new Image(new ByteArrayInputStream(data));
        return !image.isError() && image.getWidth() > 0;
    }
}
