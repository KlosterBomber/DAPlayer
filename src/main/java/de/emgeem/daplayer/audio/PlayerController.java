package de.emgeem.daplayer.audio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import de.emgeem.daplayer.model.Playlist;
import de.emgeem.daplayer.model.StreamInfo;
import de.emgeem.daplayer.model.Track;

/**
 * Steuert die Wiedergabe der Playlist. Alle öffentlichen Methoden werden auf dem
 * UI-Thread aufgerufen; Ereignisse der Engine werden über {@code uiExecutor} dorthin übergeben.
 */
public class PlayerController {

    public enum State {STOPPED, PLAYING, PAUSED}

    /** "PREV" innerhalb dieser Zeit springt zum vorherigen Track, sonst an den Anfang. */
    private static final long RESTART_THRESHOLD_MILLIS = 3000;

    private final AudioEngine engine;
    private Playlist active;
    private final Consumer<Runnable> uiExecutor;
    private final List<Integer> shuffleOrder = new ArrayList<>();
    private final Random random;

    private Consumer<State> stateListener;
    private Runnable trackChangedListener;
    private BiConsumer<Track, String> errorListener;

    private State state = State.STOPPED;
    private boolean repeat = false;
    private boolean shuffle = false;
    private int shufflePosition = -1;
    private StreamInfo streamInfo;

    public PlayerController(AudioEngine engine, Playlist playlist) {
        this(engine, playlist, javafx.application.Platform::runLater, new Random());
    }

    public PlayerController(AudioEngine engine, Playlist playlist, Consumer<Runnable> uiExecutor, Random random) {
        this.engine = engine;
        this.active = playlist;
        this.uiExecutor = uiExecutor;
        this.random = random;
        engine.setTrackFinishedListener(track -> uiExecutor.accept(() -> onTrackFinished(track)));
        engine.setErrorListener((track, error) -> uiExecutor.accept(() -> onTrackError(track, error)));
        engine.setStreamInfoListener((track, info) -> uiExecutor.accept(() -> onStreamInfo(track, info)));
    }

    // ============================================================
    // TRANSPORT
    // ============================================================

    public void play() {
        Track track = active.getCurrentTrack();
        if (track == null) {
            setState(State.STOPPED);
            return;
        }
        streamInfo = null;
        engine.play(track);
        setState(State.PLAYING);
    }

    /** Spielt den Track an index (z. B. Doppelklick in der Playlist). */
    public void playIndex(Playlist list, int index) {
        if (index < 0 || index >= list.size()) {return;}
        if (list != active) {
            engine.stop();
            active = list;
            shuffleOrder.clear();
            shufflePosition = -1;
        }
        active.setCurrentIndex(index);
        if (shuffle) {syncShufflePosition();}
        notifyTrackChanged();
        play();
    }

    public Playlist getActivePlaylist() {return active;}

    /** PLAY/PAUSE-Taster: Start, Pause oder Fortsetzen. */
    public void togglePlayPause() {
        switch (state) {
            case STOPPED -> play();
            case PLAYING -> pause();
            case PAUSED -> resume();
        }
    }

    public void pause() {
        if (state != State.PLAYING) {return;}
        engine.pause();
        setState(State.PAUSED);
    }

    public void resume() {
        if (state != State.PAUSED) {return;}
        engine.resume();
        setState(State.PLAYING);
    }

    public void stop() {
        engine.stop();
        setState(State.STOPPED);
    }

    public void next() {
        int nextIndex = advanceToNextIndex();
        if (nextIndex < 0) {
            stop();
            rewindAfterEnd();
            return;
        }
        moveTo(nextIndex);
    }

    public void previous() {
        if (state != State.STOPPED && engine.getCurrentPositionMillis() > RESTART_THRESHOLD_MILLIS) {
            play(); // Track von vorne
            return;
        }
        int previousIndex;
        if (shuffle) {
            ensureShuffleOrder();
            if (shufflePosition > 0) {
                shufflePosition--;
                previousIndex = shuffleOrder.get(shufflePosition);
            } else {
                previousIndex = active.getCurrentIndex();
            }
        } else {
            previousIndex = active.getCurrentIndex() > 0 ? active.getCurrentIndex() - 1
                          : (repeat ? active.size() - 1 : active.getCurrentIndex());
        }
        if (previousIndex < 0) {return;}
        moveTo(previousIndex);
    }

    private void moveTo(int index) {
        active.setCurrentIndex(index);
        notifyTrackChanged();
        play();
    }

    private void onTrackFinished(Track finished) {
        if (state == State.STOPPED) {return;}
        if (finished.isStream()) {
            engine.stop();
            setState(State.STOPPED);
            return;
        }
        int nextIndex = advanceToNextIndex();
        if (nextIndex < 0) {
            engine.stop();
            setState(State.STOPPED);
            rewindAfterEnd();
            return;
        }
        active.setCurrentIndex(nextIndex);
        notifyTrackChanged();
        play();
    }

    /** Nach dem Ende der Playlist: PLAY startet wieder von vorne bzw. mit einer neuen Zufallsrunde. */
    private void rewindAfterEnd() {
        if (active.isEmpty()) {return;}
        if (shuffle) {
            createShuffleOrder(-1);
            active.setCurrentIndex(shuffleOrder.get(0));
        } else {
            active.setCurrentIndex(0);
        }
        notifyTrackChanged();
    }

    private void onTrackError(Track track, Exception error) {
        String message = error.getMessage() != null ? error.getMessage() : error.getClass().getSimpleName();
        if (errorListener != null) {errorListener.accept(track, message);}
        setState(State.STOPPED);
    }

    /**
     * Ermittelt den nächsten Index (berücksichtigt Shuffle/Repeat) und zählt die Shuffle-Position weiter.
     * @return -1 am Ende der Playlist
     */
    private int advanceToNextIndex() {
        if (active.isEmpty()) {return -1;}
        if (shuffle) {
            ensureShuffleOrder();
            if (shufflePosition + 1 < shuffleOrder.size()) {
                shufflePosition++;
                return shuffleOrder.get(shufflePosition);
            }
            if (!repeat) {return -1;}
            if (active.size() == 1) {return active.getCurrentIndex();}
            createShuffleOrder(-1);
            // nicht denselben Track direkt zweimal hintereinander
            if (shuffleOrder.get(0) == active.getCurrentIndex()) {Collections.swap(shuffleOrder, 0, shuffleOrder.size() - 1);}
            shufflePosition = 0;
            return shuffleOrder.get(0);
        }
        if (active.hasNextTrack()) {return active.getCurrentIndex() + 1;}
        return repeat ? 0 : -1;
    }

    // ============================================================
    // PLAYLIST-ÄNDERUNGEN
    // ============================================================

    /** Entfernt einen Eintrag; läuft er gerade, wird die Wiedergabe gestoppt. */
    public void removeTrack(Playlist list, int index) {
        if (index < 0 || index >= list.size()) {return;}
        if (list != active) {
            list.removeTrack(index);
            return;
        }
        boolean removingCurrent = index == active.getCurrentIndex();
        if (removingCurrent && state != State.STOPPED) {stop();}
        active.removeTrack(index);
        shuffleOrder.clear();
        notifyTrackChanged();
    }

    public void clearPlaylist(Playlist list) {
        if (list != active) {
            list.clear();
            return;
        }
        stop();
        active.clear();
        shuffleOrder.clear();
        shufflePosition = -1;
        notifyTrackChanged();
    }

    /** Muss nach dem Hinzufügen von Einträgen aufgerufen werden. */
    public void playlistChanged(Playlist list) {
        if (list != active) {return;}
        if (shuffle && shuffleOrder.size() != active.size()) {
            // neue Tracks hinten zufällig einmischen, bereits gespielte Reihenfolge bleibt erhalten
            List<Integer> missing = new ArrayList<>();
            for (int i = 0; i < active.size(); i++) {if (!shuffleOrder.contains(i)) {missing.add(i);}}
            if (shuffleOrder.isEmpty() || shuffleOrder.stream().anyMatch(i -> i >= active.size())) {
                createShuffleOrder(active.getCurrentIndex());
            } else {
                Collections.shuffle(missing, random);
                shuffleOrder.addAll(missing);
            }
        }
    }

    // ============================================================
    // STATUS
    // ============================================================

    public State getState() {return state;}
    public boolean isPlaying() {return state != State.STOPPED;}
    public boolean isPaused() {return state == State.PAUSED;}

    /** Track, der gerade in der Engine läuft (oder null). */
    public Track getPlayingTrack() {return state == State.STOPPED ? null : engine.getCurrentTrack();}

    public long getCurrentPositionMillis() {return state == State.STOPPED ? 0 : engine.getCurrentPositionMillis();}

    public long getTotalDurationMillis() {
        if (state != State.STOPPED) {return engine.getTotalDurationMillis();}
        Track track = active.getCurrentTrack();
        return track != null ? track.getDuration() : 0;
    }

    public boolean isSeekable() {return state != State.STOPPED && engine.isSeekable();}

    public void seekToMillis(long positionMillis) {engine.seekToMillis(positionMillis);}

    /** Relativer Sprung, z. B. per Pfeiltaste. */
    public void seekBy(long deltaMillis) {
        if (!isSeekable()) {return;}
        engine.seekToMillis(Math.max(0, engine.getCurrentPositionMillis() + deltaMillis));
    }

    /** Startet den aktuellen Track an gleicher Position neu (z. B. nach Gerätewechsel). */
    public void restartOnNewDevice() {
        if (state == State.STOPPED) {return;}
        Track track = engine.getCurrentTrack();
        if (track == null) {return;}
        long position = engine.isSeekable() ? engine.getCurrentPositionMillis() : 0;
        boolean wasPaused = state == State.PAUSED;
        engine.play(track, position);
        if (wasPaused) {engine.pause();}
    }

    public void setStateListener(Consumer<State> listener) {this.stateListener = listener;}
    public void setTrackChangedListener(Runnable listener) {this.trackChangedListener = listener;}
    public void setErrorListener(BiConsumer<Track, String> listener) {this.errorListener = listener;}

    /** Kompatibilität zu 0.2.0. */
    public void setPlaybackStoppedListener(Runnable listener) {
        Consumer<State> previous = stateListener;
        setStateListener(state -> {
            if (previous != null) {previous.accept(state);}
            if (state == State.STOPPED) {listener.run();}
        });
    }

    private void setState(State newState) {
        state = newState;
        if (stateListener != null) {stateListener.accept(newState);}
    }

    private void notifyTrackChanged() {
        if (trackChangedListener != null) {trackChangedListener.run();}
    }

    // ============================================================
    // MODI
    // ============================================================

    public void setRepeat(boolean repeat) {this.repeat = repeat;}
    public boolean isRepeat() {return repeat;}

    public void setShuffle(boolean shuffle) {
        this.shuffle = shuffle;
        if (shuffle) {createShuffleOrder(active.getCurrentIndex());}
        else {
            shuffleOrder.clear();
            shufflePosition = -1;
        }
    }
    public boolean isShuffle() {return shuffle;}

    private void ensureShuffleOrder() {
        if (shuffleOrder.size() != active.size()) {playlistChanged(active);}
        if (shuffleOrder.size() != active.size()) {createShuffleOrder(active.getCurrentIndex());}
        syncShufflePosition();
    }

    private void syncShufflePosition() {
        int position = shuffleOrder.indexOf(active.getCurrentIndex());
        if (position >= 0) {shufflePosition = position;}
    }

    /** Neue Zufallsreihenfolge; first (falls >= 0) steht vorne. */
    private void createShuffleOrder(int first) {
        shuffleOrder.clear();
        for (int i = 0; i < active.size(); i++) {shuffleOrder.add(i);}
        Collections.shuffle(shuffleOrder, random);
        if (first >= 0 && first < active.size()) {
            shuffleOrder.remove(Integer.valueOf(first));
            shuffleOrder.add(0, first);
        }
        shufflePosition = shuffleOrder.isEmpty() ? -1 : 0;
    }

    private void onStreamInfo(Track track, StreamInfo info) {
        // Meldung eines Senders, der inzwischen nicht mehr läuft
        if (track != engine.getCurrentTrack()) {return;}
        streamInfo = info;
        System.out.println("STREAM: " + info); // TEST
        notifyTrackChanged();
    }

    /** Sender-Infos des laufenden Streams oder null. */
    public StreamInfo getStreamInfo() {return state == State.STOPPED ? null : streamInfo;}
}
