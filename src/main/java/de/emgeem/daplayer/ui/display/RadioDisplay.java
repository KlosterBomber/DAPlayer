package de.emgeem.daplayer.ui.display;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import de.emgeem.daplayer.model.Playlist;
import de.emgeem.daplayer.model.RadioStation;
import de.emgeem.daplayer.model.StreamInfo;
import de.emgeem.daplayer.radio.RadioStations;
import de.emgeem.daplayer.ui.painter.UiColors;
import javafx.animation.PauseTransition;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

public class RadioDisplay extends DisplayMode {

    // GEOMETRIE ++++++++++==========++++++++++
    private static final double LIST_LEFT = 20, LIST_RIGHT = 1138;
    private static final double NAME_X = 30, URL_X = 560;
    private static final double HEADER_Y = 50;
    private static final double LIST_TOP = 60, LIST_BOTTOM = 340;
    private static final double FIRST_ROW_TOP = 63, ROW_HEIGHT = 20;
    private static final int VISIBLE_ROWS = 14;
    private static final double STATUS_Y = 371;

    // Namensband der Hauptansicht
    private static final double BAND_Y = 68, BAND_H = 54;
    private static final double BAND_FONT_SIZE = 40;

    // Info-Bereich der Hauptansicht
    private static final double LOGO_X = 30, LOGO_Y = 140, LOGO_SIZE = 180;
    private static final double INFO_LABEL_X = 240, INFO_VALUE_X = 390;
    private static final double INFO_FIRST_Y = 165, INFO_LINE = 32;

    // Knöpfe: Hauptansicht und Untermodus STATIONS
    private static final double BUTTON_Y = 350, BUTTON_HEIGHT = 30;
    private static final double[] MAIN_BUTTON_X = {30};
    private static final double[] MAIN_BUTTON_W = {160};
    private static final String[] MAIN_BUTTON_TEXT = {"STATIONS"};
    private static final int BTN_STATIONS = 0;

    private static final double[] LIST_BUTTON_X = {30, 240, 390, 540};
    private static final double[] LIST_BUTTON_W = {200, 140, 140, 140};
    private static final String[] LIST_BUTTON_TEXT = {"ADD STATION", "RENAME", "REMOVE", "BACK"};
    private static final int BTN_ADD = 0, BTN_RENAME = 1, BTN_REMOVE = 2, BTN_BACK = 3;

    // FELDER ++++++++++==========++++++++++
    private final Canvas canvas;
    private final Font displayFont;
    private final Font listFont;
    private final Font bandFont;
    private final PauseTransition messageTimer = new PauseTransition(Duration.seconds(4));
    private final Image placeholderLogo = loadPlaceholder();
    private final Map<String, Image> logoCache = new HashMap<>();

    private RadioStations radio;
    private Runnable addAction;
    private IntConsumer playAction;
    private IntConsumer renameAction;
    private IntConsumer removeAction;
    private IntSupplier playingIndexSupplier = () -> -1;
    private BooleanSupplier runningSupplier = () -> false;
    private Supplier<StreamInfo> streamInfoSupplier = () -> null;

    private boolean stationsMode;
    private int selected = -1;
    private int pressedButton = -1;
    private double scrollOffset;
    private String statusMessage;

    // KONSTRUKTOR ++++++++++==========++++++++++
    public RadioDisplay(Font displayFont, Font listFont) {
        this.displayFont = displayFont;
        this.listFont = listFont;
        this.bandFont = Font.font(displayFont.getFamily(), BAND_FONT_SIZE);
        canvas = new Canvas();
        getChildren().add(canvas);

        messageTimer.setOnFinished(e -> {
            statusMessage = null;
            draw();
        });

        canvas.setOnMousePressed(e -> {
            if (e.getButton() != MouseButton.PRIMARY) {return;}
            int button = buttonAt(e.getX(), e.getY());
            if (button >= 0) {
                pressedButton = button;
                draw();
                return;
            }
            if (!stationsMode) {return;}
            int row = rowAt(e.getX(), e.getY());
            if (row >= 0) {
                pick(row);
                returnIfPlaying(row);
            }
        });

        canvas.setOnMouseClicked(e -> {
            if (!stationsMode || e.getButton() != MouseButton.PRIMARY || e.getClickCount() != 2) {return;}
            int row = rowAt(e.getX(), e.getY());
            if (row >= 0) {
                playIfNew(row);
                returnIfPlaying(row);
            }
        });

        canvas.setOnMouseReleased(e -> {
            int button = pressedButton;
            pressedButton = -1;
            boolean inside = button >= 0 && buttonAt(e.getX(), e.getY()) == button;
            draw();
            if (!inside) {return;}
            if (!stationsMode) {
                if (button == BTN_STATIONS) {setStationsMode(true);}
                return;
            }
            switch (button) {
                case BTN_ADD -> {if (addAction != null) {addAction.run();}}
                case BTN_RENAME -> runSelected(renameAction);
                case BTN_REMOVE -> runSelected(removeAction);
                case BTN_BACK -> setStationsMode(false);
                default -> { }
            }
        });

        canvas.setOnScroll(e -> {
            if (!stationsMode) {return;}
            double rows = e.getDeltaY() > 0 ? -3 : (e.getDeltaY() < 0 ? 3 : 0);
            scrollOffset = clampScroll(scrollOffset + rows * ROW_HEIGHT);
            draw();
        });
    }

    // AUSWAHL / ABSPIELEN ++++++++++==========++++++++++
    /** Klick auf einen Sender: auswählen; läuft gerade etwas, sofort umschalten. */
    private void pick(int row) {
        selected = row;
        if (runningSupplier.getAsBoolean()) {playIfNew(row);}
        else {draw();}
    }

    /** Spielt row, außer dieser Sender läuft schon (sonst würde neu verbunden). */
    private void playIfNew(int row) {
        if (row == playingIndexSupplier.getAsInt()) {return;}
        selected = row;
        run(playAction, row);
    }

    /** Pfeiltasten: wie das Senderrad am Tuner. */
    private void step(int delta) {
        if (count() == 0) {return;}
        int target = selected < 0 ? 0 : Math.max(0, Math.min(count() - 1, selected + delta));
        ensureVisible(target);
        pick(target);
    }

    private void setStationsMode(boolean on) {
        stationsMode = on;
        if (on && selected >= 0) {ensureVisible(selected);}
        draw();
    }

    /** Nach dem Starten aus der Liste zurück zur Hauptansicht. */
    private void returnIfPlaying(int row) {
        if (stationsMode && row == playingIndexSupplier.getAsInt()) {setStationsMode(false);}
    }

    // ZEICHNEN ++++++++++==========++++++++++
    @Override
    public void draw() {
        double w = getWidth();
        double h = getHeight();
        canvas.setWidth(w);
        canvas.setHeight(h);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, w, h);

        // Auswahl folgt dem laufenden Sender (z. B. nach NEXT)
        int playing = playingIndexSupplier.getAsInt();
        if (playing >= 0) {selected = playing;}

        gc.setFont(displayFont);
        gc.setFill(UiColors.accentLight());
        gc.setStroke(UiColors.accentLight());
        gc.setLineWidth(1);
        gc.setEffect(UiColors.displayGlow());

        if (stationsMode) {
            gc.fillText("STATIONS (" + count() + ")", NAME_X, HEADER_Y);
            gc.fillText("ADDRESS", URL_X, HEADER_Y);
        } else {
            gc.fillText("RADIO", NAME_X, HEADER_Y);
        }
        gc.strokeLine(LIST_LEFT, 55, LIST_RIGHT, 55);
        gc.strokeLine(LIST_LEFT, 345, LIST_RIGHT, 345);

        for (int i = 0; i < buttonText().length; i++) {
            SettingsDisplay.drawSubmenuButton(gc, displayFont, buttonX()[i], BUTTON_Y,
                    buttonW()[i], BUTTON_HEIGHT, buttonText()[i], i == pressedButton);
        }
        gc.setFill(UiColors.accentLight());

        String status = statusMessage != null ? statusMessage : (stationsMode ? onAirText() : null);
        if (status != null) {
            gc.setTextAlign(TextAlignment.RIGHT);
            gc.fillText(TrackListDisplay.limitText(status, 50), LIST_RIGHT - 10, STATUS_Y);
            gc.setTextAlign(TextAlignment.LEFT);
        }

        gc.setEffect(null);
        if (stationsMode) {drawList(gc);}
        else {drawBand(gc);}
    }

    /** Großes Namensband: laufender Sender hell, nur ausgewählter gedimmt. */
    private void drawBand(GraphicsContext gc) {
        int playing = playingIndexSupplier.getAsInt();
        if (selected < 0 || selected >= count()) {
            gc.setFill(UiColors.accentLight().deriveColor(0, 1, 1, 0.45));
            gc.fillText(count() == 0 ? "NO STATIONS  -  CLICK STATIONS TO ADD ONE" : "NO STATION SELECTED",
                    NAME_X, BAND_Y + 36);
            return;
        }
        boolean live = playing >= 0;
        gc.setFill(live ? UiColors.accentLight() : UiColors.accentLight().deriveColor(0, 1, 1, 0.35));
        if (live) {gc.setEffect(UiColors.displayGlow());}
        gc.fillRect(LIST_LEFT, BAND_Y, LIST_RIGHT - LIST_LEFT, BAND_H);
        gc.setEffect(null);
        gc.setFill(Color.rgb(10, 10, 10));
        gc.setFont(bandFont);
        int maxChars = (int) ((LIST_RIGHT - LIST_LEFT - 40) / (BAND_FONT_SIZE * 0.6));
        String name = radio.getStations().get(selected).getDisplayName();
        gc.fillText(TrackListDisplay.limitText(name, maxChars), LIST_LEFT + 20, BAND_Y + 41);
        gc.setFont(displayFont);
        drawInfo(gc, live);
        drawLogo(gc);
    }

    /** Logo links, Sender-Infos rechts daneben. */
    private void drawInfo(GraphicsContext gc, boolean live) {
        StreamInfo info = live ? streamInfoSupplier.get() : null;
        if (live && info == null) {
            gc.setFill(UiColors.accentLight().deriveColor(0, 1, 1, 0.45));
            gc.fillText("CONNECTING ...", INFO_LABEL_X, INFO_FIRST_Y);
            return;
        }
        if (info == null) {return;}

        String name = radio.getStations().get(selected).getDisplayName();
        String[][] rows = {
            {"NOW PLAYING", differentFrom(info.nowPlaying(), name, info.name())},
            {"GENRE", info.genre()},
            {"BITRATE", info.bitRate() > 0 ? info.bitRate() + " KBIT/S" : null},
            {"INFO", differentFrom(info.description(), name, info.name())},
        };

        int maxChars = (int) ((LIST_RIGHT - 10 - INFO_VALUE_X) / (displayFont.getSize() * 0.6));
        gc.setEffect(UiColors.displayGlow());
        gc.setFill(UiColors.accentLight());
        double y = INFO_FIRST_Y;
        for (String[] row : rows) {
            String value = row[1];
            if (value == null || value.isBlank()) {continue;}
            gc.fillText(row[0], INFO_LABEL_X, y);
            gc.fillText(TrackListDisplay.limitText(value, maxChars), INFO_VALUE_X, y);
            y += INFO_LINE;
        }
        gc.setEffect(null);
    }

    private void drawLogo(GraphicsContext gc) {
        gc.save();
        gc.setEffect(null);
        gc.setStroke(UiColors.accentLight().deriveColor(0, 1, 1, 0.3));
        gc.strokeRect(LOGO_X + 0.5, LOGO_Y + 0.5, LOGO_SIZE - 1, LOGO_SIZE - 1);
        Image logo = selected >= 0 && selected < count() ? logoFor(radio.getStations().get(selected)) : null;
        boolean ready = logo != null && !logo.isError() && logo.getProgress() >= 1.0;
        if (ready) {
            // ins Feld einpassen, Seitenverhältnis bleibt erhalten
            double inset = 10;
            double box = LOGO_SIZE - 2 * inset;
            double scale = Math.min(box / logo.getWidth(), box / logo.getHeight());
            double w = logo.getWidth() * scale;
            double h = logo.getHeight() * scale;
            gc.drawImage(logo, LOGO_X + inset + (box - w) / 2, LOGO_Y + inset + (box - h) / 2, w, h);
        } else if (placeholderLogo != null) {
            double inset = 30;
            gc.setGlobalAlpha(0.25);
            gc.drawImage(placeholderLogo, LOGO_X + inset, LOGO_Y + inset, LOGO_SIZE - 2 * inset, LOGO_SIZE - 2 * inset);
        }
        gc.restore();
    }

    private static  String differentFrom(String value, String name, String icyName) {
        if (value == null) {return null;}
        if (value.equalsIgnoreCase(name)) {return null;}
        if (icyName != null && value.equalsIgnoreCase(icyName)) {return null;}
        return value;
    }

    private static Image loadPlaceholder() {
        var stream = RadioDisplay.class.getResourceAsStream("/icons/DAPlayer_256.png");
        return stream != null ? new Image(stream) : null;
    }

    private void drawList(GraphicsContext gc) {
        if (count() == 0) {
            gc.setFill(UiColors.accentLight().deriveColor(0, 1, 1, 0.45));
            gc.fillText("NO STATIONS  -  CLICK ADD STATION", NAME_X, 120);
            return;
        }
        gc.save();
        gc.beginPath();
        gc.rect(LIST_LEFT, LIST_TOP, LIST_RIGHT - LIST_LEFT, LIST_BOTTOM - LIST_TOP);
        gc.closePath();
        gc.clip();
        gc.setFont(listFont);

        double charWidth = listFont.getSize() * 0.6;
        int nameChars = (int) ((URL_X - NAME_X - 20) / charWidth);
        int urlChars = (int) ((LIST_RIGHT - URL_X - 20) / charWidth);
        int playing = playingIndexSupplier.getAsInt();
        List<RadioStation> stations = radio.getStations();

        int first = Math.max(0, (int) (scrollOffset / ROW_HEIGHT));
        int last = Math.min(stations.size() - 1, first + VISIBLE_ROWS + 1);
        for (int i = first; i <= last; i++) {
            RadioStation station = stations.get(i);
            double rowTop = FIRST_ROW_TOP + i * ROW_HEIGHT - scrollOffset;
            double baseline = rowTop + 16;
            boolean isPlaying = i == playing;

            if (isPlaying) {
                gc.setFill(UiColors.accentLight().deriveColor(0, 1, 1, 0.15));
                gc.fillRect(LIST_LEFT + 5, rowTop, LIST_RIGHT - LIST_LEFT - 10, ROW_HEIGHT);
            }
            if (i == selected) {
                gc.setStroke(UiColors.accentLight().deriveColor(0, 1, 1, 0.6));
                gc.strokeRect(LIST_LEFT + 5.5, rowTop + 0.5, LIST_RIGHT - LIST_LEFT - 11, ROW_HEIGHT - 1);
            }
            gc.setFill(isPlaying ? UiColors.accentLight() : UiColors.accentLight().deriveColor(0, 1, 0.85, 1));
            String name = (isPlaying ? "> " : "") + station.getDisplayName();
            gc.fillText(TrackListDisplay.limitText(name, nameChars), NAME_X, baseline);
            gc.setFill(UiColors.accentLight().deriveColor(0, 1, 1, 0.5));
            gc.fillText(TrackListDisplay.limitText(station.getUrl(), urlChars), URL_X, baseline);
        }
        gc.restore();
    }

    private String onAirText() {
        int playing = playingIndexSupplier.getAsInt();
        if (playing < 0 || playing >= count()) {return null;}
        return "ON AIR: " + radio.getStations().get(playing).getDisplayName();
    }

    // HIT-TESTS / SCROLLEN ++++++++++==========++++++++++
    private int count() {return radio == null ? 0 : radio.size();}

    private double[] buttonX() {return stationsMode ? LIST_BUTTON_X : MAIN_BUTTON_X;}
    private double[] buttonW() {return stationsMode ? LIST_BUTTON_W : MAIN_BUTTON_W;}
    private String[] buttonText() {return stationsMode ? LIST_BUTTON_TEXT : MAIN_BUTTON_TEXT;}

    private int buttonAt(double x, double y) {
        if (y < BUTTON_Y || y > BUTTON_Y + BUTTON_HEIGHT) {return -1;}
        for (int i = 0; i < buttonX().length; i++) {
            if (x >= buttonX()[i] && x <= buttonX()[i] + buttonW()[i]) {return i;}
        }
        return -1;
    }

    private int rowAt(double x, double y) {
        if (x < LIST_LEFT || x > LIST_RIGHT || y < LIST_TOP || y >= LIST_BOTTOM) {return -1;}
        int index = (int) Math.floor((y - FIRST_ROW_TOP + scrollOffset) / ROW_HEIGHT);
        return index >= 0 && index < count() ? index : -1;
    }

    private double clampScroll(double offset) {
        double max = Math.max(0, count() - VISIBLE_ROWS) * ROW_HEIGHT;
        return Math.max(0, Math.min(max, offset));
    }

    private void ensureVisible(int index) {
        double rowTop = index * ROW_HEIGHT;
        double visible = VISIBLE_ROWS * ROW_HEIGHT;
        if (rowTop < scrollOffset) {scrollOffset = rowTop;}
        else if (rowTop + ROW_HEIGHT > scrollOffset + visible) {scrollOffset = rowTop + ROW_HEIGHT - visible;}
    }

    // TASTATUR ++++++++++==========++++++++++
    /** Wird von DAPlayerView zuerst gefragt; true = Taste verbraucht. */
    public boolean handleKey(KeyEvent e) {
        if (radio == null || e.isShortcutDown()) {return false;}
        switch (e.getCode()) {
            case UP -> step(-1);
            case DOWN -> step(1);
            case ENTER -> {
                if (selected >= 0) {
                    playIfNew(selected);
                    returnIfPlaying(selected);
                }
            }
            case DELETE -> {
                if (!stationsMode) {return false;}
                runSelected(removeAction);
            }
            case ESCAPE -> {
                if (!stationsMode) {return false;}
                setStationsMode(false);
            }
            default -> {return false;}
        }
        draw();
        return true;
    }

    // HILFSMETHODEN ++++++++++==========++++++++++
    private void runSelected(IntConsumer action) {
        if (selected >= 0 && selected < count()) {run(action, selected);}
    }

    private static void run(IntConsumer action, int index) {
        if (action != null) {action.accept(index);}
    }

    // ÖFFENTLICHE API ++++++++++==========++++++++++
    @Override
    public void setPlaylist(Playlist playlist) {}

    public void setRadio(RadioStations radio) {
        this.radio = radio;
        refresh();
    }

    /** Nach Hinzufügen oder Entfernen: Auswahl und Scrollposition in gültigen Grenzen halten. */
    public void refresh() {
        if (selected >= count()) {selected = count() - 1;}
        scrollOffset = clampScroll(scrollOffset);
        draw();
    }

    public void selectLast() {
        selected = count() - 1;
        if (selected >= 0) {ensureVisible(selected);}
        draw();
    }

    public int getSelectedIndex() {return selected;}

    public void showMessage(String text) {
        statusMessage = text;
        messageTimer.playFromStart();
        draw();
    }

    public void setAddAction(Runnable action) {this.addAction = action;}
    public void setPlayAction(IntConsumer action) {this.playAction = action;}
    public void setRenameAction(IntConsumer action) {this.renameAction = action;}
    public void setRemoveAction(IntConsumer action) {this.removeAction = action;}
    public void setPlayingIndexSupplier(IntSupplier supplier) {this.playingIndexSupplier = supplier;}
    public void setRunningSupplier(BooleanSupplier supplier) {this.runningSupplier = supplier;}
    public void setStreamInfoSupplier(Supplier<StreamInfo> supplier) {this.streamInfoSupplier = supplier;}

    /** Lädt das Logo einmal im Hintergrund und merkt es sich. */
    private Image logoFor(RadioStation station) {
        File file = radio.getLogoFile(station);
        if (file == null) {return null;}
        return logoCache.computeIfAbsent(file.getPath(), path -> {
            Image image = new Image(file.toURI().toString(), true);
            image.progressProperty().addListener((obs, oldValue, newValue) -> {
                if (newValue.doubleValue() >= 1.0) {draw();}
            });
            return image;
        });
    }
}