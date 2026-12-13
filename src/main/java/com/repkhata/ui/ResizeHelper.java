package com.repkhata.ui;

import javafx.event.EventHandler;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

/**
 * Adds 8-direction edge and corner resize support to an undecorated JavaFX Stage.
 */
public final class ResizeHelper {
    private static final int BORDER = 8;

    private ResizeHelper() {
    }

    public static void addResizeListener(Stage stage) {
        ResizeListener listener = new ResizeListener(stage);
        Scene scene = stage.getScene();
        if (scene != null) {
            scene.addEventFilter(MouseEvent.MOUSE_MOVED, listener);
            scene.addEventFilter(MouseEvent.MOUSE_PRESSED, listener);
            scene.addEventFilter(MouseEvent.MOUSE_DRAGGED, listener);
            scene.addEventFilter(MouseEvent.MOUSE_EXITED, listener);
        }
    }

    public static void makeDraggable(Stage stage, Node dragHandle, Runnable onDoubleClick) {
        final double[] offset = new double[2];
        dragHandle.setOnMousePressed(e -> {
            if (stage.isMaximized() || stage.isFullScreen()) {
                return;
            }
            offset[0] = e.getScreenX() - stage.getX();
            offset[1] = e.getScreenY() - stage.getY();
        });
        dragHandle.setOnMouseDragged(e -> {
            if (stage.isMaximized() || stage.isFullScreen()) {
                return;
            }
            stage.setX(e.getScreenX() - offset[0]);
            stage.setY(e.getScreenY() - offset[1]);
        });
        if (onDoubleClick != null) {
            dragHandle.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2) {
                    onDoubleClick.run();
                }
            });
        }
    }

    private static final class ResizeListener implements EventHandler<MouseEvent> {
        private final Stage stage;
        private Cursor cursor = Cursor.DEFAULT;
        private double startX;
        private double startY;
        private double startWidth;
        private double startHeight;
        private double startStageX;
        private double startStageY;

        private ResizeListener(Stage stage) {
            this.stage = stage;
        }

        @Override
        public void handle(MouseEvent event) {
            Scene scene = stage.getScene();
            if (scene == null || stage.isMaximized() || stage.isFullScreen()) {
                if (scene != null) {
                    scene.setCursor(Cursor.DEFAULT);
                }
                return;
            }

            if (MouseEvent.MOUSE_MOVED.equals(event.getEventType())) {
                cursor = detectCursor(event.getSceneX(), event.getSceneY(), scene.getWidth(), scene.getHeight());
                scene.setCursor(cursor);
            } else if (MouseEvent.MOUSE_EXITED.equals(event.getEventType())) {
                scene.setCursor(Cursor.DEFAULT);
            } else if (MouseEvent.MOUSE_PRESSED.equals(event.getEventType())) {
                startX = event.getScreenX();
                startY = event.getScreenY();
                startWidth = stage.getWidth();
                startHeight = stage.getHeight();
                startStageX = stage.getX();
                startStageY = stage.getY();
            } else if (MouseEvent.MOUSE_DRAGGED.equals(event.getEventType()) && !Cursor.DEFAULT.equals(cursor)) {
                double dx = event.getScreenX() - startX;
                double dy = event.getScreenY() - startY;
                double minW = Math.max(stage.getMinWidth(), 320);
                double minH = Math.max(stage.getMinHeight(), 400);

                if (Cursor.E_RESIZE.equals(cursor) || Cursor.NE_RESIZE.equals(cursor) || Cursor.SE_RESIZE.equals(cursor)) {
                    stage.setWidth(Math.max(minW, startWidth + dx));
                }
                if (Cursor.S_RESIZE.equals(cursor) || Cursor.SE_RESIZE.equals(cursor) || Cursor.SW_RESIZE.equals(cursor)) {
                    stage.setHeight(Math.max(minH, startHeight + dy));
                }
                if (Cursor.W_RESIZE.equals(cursor) || Cursor.NW_RESIZE.equals(cursor) || Cursor.SW_RESIZE.equals(cursor)) {
                    double newWidth = Math.max(minW, startWidth - dx);
                    if (newWidth > minW || startWidth > minW) {
                        stage.setX(startStageX + (startWidth - newWidth));
                        stage.setWidth(newWidth);
                    }
                }
                if (Cursor.N_RESIZE.equals(cursor) || Cursor.NE_RESIZE.equals(cursor) || Cursor.NW_RESIZE.equals(cursor)) {
                    double newHeight = Math.max(minH, startHeight - dy);
                    if (newHeight > minH || startHeight > minH) {
                        stage.setY(startStageY + (startHeight - newHeight));
                        stage.setHeight(newHeight);
                    }
                }
                event.consume();
            }
        }

        private Cursor detectCursor(double x, double y, double w, double h) {
            boolean left = x < BORDER;
            boolean right = x > w - BORDER;
            boolean top = y < BORDER;
            boolean bottom = y > h - BORDER;

            if (left && top) return Cursor.NW_RESIZE;
            if (left && bottom) return Cursor.SW_RESIZE;
            if (right && top) return Cursor.NE_RESIZE;
            if (right && bottom) return Cursor.SE_RESIZE;
            if (left) return Cursor.W_RESIZE;
            if (right) return Cursor.E_RESIZE;
            if (top) return Cursor.N_RESIZE;
            if (bottom) return Cursor.S_RESIZE;
            return Cursor.DEFAULT;
        }
    }
}
