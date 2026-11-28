package de.emgeem.daplayer.ui.display;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import de.emgeem.daplayer.model.Playlist;
import de.emgeem.daplayer.model.RadioStation;
import de.emgeem.daplayer.radio.RadioStations;
import de.emgeem.daplayer.ui.painter.UiColors;
import javafx.animation.PauseTransition;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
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

    private static final double BUTTON_Y = 350, BUTTON_HEIGHT = 30;
    private static final double[] BUTTON_X = {30, 240, 390};
    private static final double[] BUTTON_W = {200, 140, 140};
    private static final String[] BUTTON_TEXT = {"ADD STATION", "RENAME", "REMOVE"};
    private static final int BTN_ADD = 0, BTN_RENAME = 1, BTN_REMOVE = 2;

    // FELDER ++++++++++==========++++++++++
    private final Canvas canvas;
    private final Font displayFont;
    private final Font listFont;
    private final PauseTransition messageTimer = new PauseTransition(Duration.seconds(4));

    private RadioStations radio;
    private Runnable addAction;
    private IntConsumer playAction;
    private IntConsumer renameAction;
    private IntConsumer removeAction;
    private IntSupplier playingIndexSupplier = () -> -1;

    private int selected = -1;
    private int pressedButton = -1;
    private double scrollOffset;
    private String statusMessage;

    // KONSTRUKTOR ++++++++++==========++++++++++
    public RadioDisplay(Font displayFont, Font listFont) {
        this.displayFont = displayFont;
        this.listFont = listFont;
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
            int row = rowAt(e.getX(), e.getY());
            if (row >= 0) {
                selected = row;
                draw();
            }
        });

        canvas.setOnMouseClicked(e -> {
            if (e.getButton() != MouseButton.PRIMARY || e.getClickCount() != 2) {return;}
            int row = rowAt(e.getX(), e.getY());
            if (row >= 0) {run(playAction, row);}
        });

        canvas.setOnMouseReleased(e -> {
            int button = pressedButton;
            pressedButton = -1;
            boolean inside = button >= 0 && buttonAt(e.getX(), e.getY()) == button;
            draw();
            if (!inside) {return;}
            switch (button) {
                case BTN_ADD -> {if (addAction != null) {addAction.run();}}
                case BTN_RENAME -> runSelected(renameAction);
                case BTN_REMOVE -> runSelected(removeAction);
                default -> { }
            }
        });

        canvas.setOnScroll(e -> {
            double rows = e.getDeltaY() > 0 ? -3 : (e.getDeltaY() < 0 ? 3 : 0);
            scrollOffset = clampScroll(scrollOffset + rows * ROW_HEIGHT);
            draw();
        });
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

        gc.setFont(displayFont);
        gc.setFill(UiColors.accentLight());
        gc.setStroke(UiColors.accentLight());
        gc.setLineWidth(1);
        gc.setEffect(UiColors.displayGlow());

        gc.fillText("STATIONS (" + count() + ")", NAME_X, HEADER_Y);
        gc.fillText("ADDRESS", URL_X, HEADER_Y);
        gc.strokeLine(LIST_LEFT, 55, LIST_RIGHT, 55);
        gc.strokeLine(LIST_LEFT, 345, LIST_RIGHT, 345);

        for (int i = 0; i < BUTTON_TEXT.length; i++) {
            SettingsDisplay.drawSubmenuButton(gc, displayFont, BUTTON_X[i], BUTTON_Y,
                    BUTTON_W[i], BUTTON_HEIGHT, BUTTON_TEXT[i], i == pressedButton);
        }
        gc.setFill(UiColors.accentLight());

        // Statuszeile rechts: Meldung oder laufender Sender
        String status = statusMessage != null ? statusMessage : onAirText();
        if (status != null) {
            gc.setTextAlign(TextAlignment.RIGHT);
            gc.fillText(TrackListDisplay.limitText(status, 50), LIST_RIGHT - 10, STATUS_Y);
            gc.setTextAlign(TextAlignment.LEFT);
        }

        gc.setEffect(null);
        drawList(gc);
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

    private int buttonAt(double x, double y) {
        if (y < BUTTON_Y || y > BUTTON_Y + BUTTON_HEIGHT) {return -1;}
        for (int i = 0; i < BUTTON_X.length; i++) {
            if (x >= BUTTON_X[i] && x <= BUTTON_X[i] + BUTTON_W[i]) {return i;}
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
            case UP -> moveSelection(-1);
            case DOWN -> moveSelection(1);
            case ENTER -> runSelected(playAction);
            case DELETE -> runSelected(removeAction);
            default -> {return false;}
        }
        draw();
        return true;
    }

    private void moveSelection(int delta) {
        if (count() == 0) {return;}
        selected = selected < 0 ? 0 : Math.max(0, Math.min(count() - 1, selected + delta));
        ensureVisible(selected);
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
}