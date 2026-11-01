package de.emgeem.daplayer.ui.background;

import java.util.Random;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;

public class PlayerViewBackground extends Canvas {

    private WritableImage brushTexture;

    public PlayerViewBackground(double width, double height) {
        super(width, height);
        widthProperty().addListener((obs, oldValue, newValue) -> draw());
        heightProperty().addListener((obs, oldValue, newValue) -> draw());
        draw();
    }

    private void draw() {
        GraphicsContext gc = getGraphicsContext2D();
        double w = getWidth();
        double h = getHeight();
        gc.clearRect(0, 0, w, h);
        drawBackground(gc, w, h);
        drawPanel(gc, w, h);
    }


    private void drawBackground(GraphicsContext gc, double w, double h) {
        gc.setFill(Color.TRANSPARENT);
        gc.fillRect(0, 0, w, h);
    }

    private void drawPanel(GraphicsContext gc, double w, double h) {
        double x = 0;
        double y = 0;
        double pw = w;
        double ph = h;
        LinearGradient gradient = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, new Stop[]{
            new Stop(0.0, Color.rgb(52, 52, 52)),
            new Stop(0.05, Color.rgb(38, 38, 38)),
            new Stop(0.50, Color.rgb(26, 26, 26)),
            new Stop(0.95, Color.rgb(19, 19, 19)),
            new Stop(1.0, Color.rgb(10, 10, 10))
        });
        gc.setFill(gradient);
        gc.fillRoundRect(x, y, pw, ph, 24, 24);

        // äußerer Rahmen
        gc.setStroke(Color.rgb(120, 120, 120, 0.35));
        gc.setLineWidth(2);
        gc.strokeRoundRect(x + 2, y + 2, pw - 4, ph - 4, 24, 24);

        // innerer Schattenrahmen
        gc.setStroke(Color.rgb(0, 0, 0, 0.55));
        gc.setLineWidth(2);
        gc.strokeRoundRect(x + 6, y + 6, pw - 12, ph - 12, 24, 24);

        // oberer Lichtreflex
        LinearGradient highlight = new LinearGradient(0, y, 0, y + 70, false, CycleMethod.NO_CYCLE, new Stop[]{
            new Stop(0, Color.rgb(255, 255, 255, 0.10)),
            new Stop(1, Color.TRANSPARENT)
        });

        gc.setFill(highlight);
        gc.fillRoundRect(x + 4, y + 4, pw - 8, 60, 24, 24);

        // gebürstetes Metall
        drawBrushedMetal(gc, x, y, pw, ph);

        // abschließende Rahmen
        gc.setStroke(Color.rgb(90, 90, 90));
        gc.setLineWidth(1);
        gc.strokeRoundRect(x + 1, y + 1, pw - 2, ph - 2, 24, 24);
        gc.setStroke(Color.rgb(12, 12, 12));
        gc.setLineWidth(2);
        gc.strokeRoundRect(x + 4, y + 4, pw - 8, ph - 8, 24, 24);
    }

    private void drawBrushedMetal(GraphicsContext gc, double x, double y, double w, double h) {
        int tw = (int) Math.round(w - 24);
        int th = (int) Math.round(h);
        if (tw <= 0 || th <= 0) {return;}
        gc.drawImage(brushTexture(tw, th), x + 12, y);
    }
    private WritableImage brushTexture(int w, int h) {
        if (brushTexture != null && brushTexture.getWidth() == w && brushTexture.getHeight() == h) {return brushTexture;}
        
        Random random = new Random(42);
        int radius = 50;
        double strength = 0.9;
        double maxAlpha = 0.06;
        
        WritableImage image = new WritableImage(w, h);
        PixelWriter writer = image.getPixelWriter();
        double[] noise = new double[w];

        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {noise[px] = random.nextDouble() - 0.5;}
            double rowGain = 0.6 + random.nextDouble() * 0.8;
            double sum = 0;
            for (int k = -radius; k <= radius; k++) {sum += noise[Math.floorMod(k, w)];}
            for (int px = 0; px < w; px++) {
                double value = sum / (2 * radius + 1) * strength * rowGain;
                sum += noise[Math.floorMod(px + radius + 1, w)] - noise[Math.floorMod(px - radius, w)];
                int alpha = (int) (Math.min(maxAlpha, Math.abs(value)) * 255);
                int gray = value > 0 ? 255 : 0;
                writer.setArgb(px, py, (alpha << 24) | (gray << 16) | (gray << 8) | gray);
            }
        }
        brushTexture = image;
        return image;
    }
}