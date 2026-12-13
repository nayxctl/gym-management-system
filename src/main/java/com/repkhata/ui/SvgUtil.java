package com.repkhata.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads Figma SVG files into crisp, scalable JavaFX vector nodes.
 */
public final class SvgUtil {

    private SvgUtil() {
    }

    /**
     * Loads all &lt;path&gt; elements from a resource SVG and scales them to targetWidth x targetHeight.
     * If overrideColorHex is non-null, replaces the path fill (or stroke if fill is none).
     */
    public static Group loadSvg(String resourcePath, double targetWidth, double targetHeight, String overrideColorHex) {
        Group group = new Group();
        try (InputStream in = SvgUtil.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                return group;
            }
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(in);
            Element svgEl = doc.getDocumentElement();

            double vbWidth = targetWidth;
            double vbHeight = targetHeight;
            String viewBox = svgEl.getAttribute("viewBox");
            if (viewBox != null && !viewBox.isBlank()) {
                String[] parts = viewBox.trim().split("\\s+");
                if (parts.length == 4) {
                    vbWidth = Double.parseDouble(parts[2]);
                    vbHeight = Double.parseDouble(parts[3]);
                }
            }

            List<Node> paths = new ArrayList<>();
            NodeList pathNodes = svgEl.getElementsByTagName("path");
            for (int i = 0; i < pathNodes.getLength(); i++) {
                Element p = (Element) pathNodes.item(i);
                String d = p.getAttribute("d");
                if (d == null || d.isBlank()) {
                    continue;
                }
                SVGPath svgPath = new SVGPath();
                svgPath.setContent(d);

                String fillAttr = p.getAttribute("fill");
                String strokeAttr = p.getAttribute("stroke");
                String strokeW = p.getAttribute("stroke-width");

                if (strokeAttr != null && !strokeAttr.isBlank() && !"none".equalsIgnoreCase(strokeAttr)) {
                    svgPath.setFill(Color.TRANSPARENT);
                    svgPath.setStroke(Color.web(overrideColorHex != null ? overrideColorHex : strokeAttr));
                    svgPath.setStrokeWidth(strokeW != null && !strokeW.isBlank() ? Double.parseDouble(strokeW) : 2.0);
                    svgPath.setStrokeLineCap(StrokeLineCap.ROUND);
                    svgPath.setStrokeLineJoin(StrokeLineJoin.ROUND);
                } else {
                    String fill = overrideColorHex != null
                            ? overrideColorHex
                            : (fillAttr != null && !fillAttr.isBlank() && !"none".equalsIgnoreCase(fillAttr) ? fillAttr : "#212121");
                    svgPath.setFill(Color.web(fill));
                }
                paths.add(svgPath);
            }

            group.getChildren().addAll(paths);
            if (vbWidth > 0 && vbHeight > 0) {
                group.setScaleX(targetWidth / vbWidth);
                group.setScaleY(targetHeight / vbHeight);
            }
        } catch (Exception ignored) {
        }
        return group;
    }
}
