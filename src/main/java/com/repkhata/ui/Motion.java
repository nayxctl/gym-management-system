package com.repkhata.ui;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.util.Duration;

/**
 * Material 3 Expressive-inspired smooth, slightly springy motion helpers.
 */
public final class Motion {
    private static final Interpolator M3_EMPHASIZED = Interpolator.SPLINE(0.2, 0.0, 0.0, 1.0);

    private Motion() {
    }

    public static void enterUp(Node node) {
        node.setOpacity(0);
        node.setTranslateY(14);

        FadeTransition fade = new FadeTransition(Duration.millis(240), node);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setInterpolator(M3_EMPHASIZED);

        TranslateTransition slide = new TranslateTransition(Duration.millis(260), node);
        slide.setFromY(14);
        slide.setToY(0);
        slide.setInterpolator(M3_EMPHASIZED);

        new ParallelTransition(fade, slide).play();
    }
}
