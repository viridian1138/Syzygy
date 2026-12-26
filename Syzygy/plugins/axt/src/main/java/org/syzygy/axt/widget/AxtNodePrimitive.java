/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

import java.util.Objects;

import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsBuilder;
import org.syzygy.axt.JsContext;

abstract class AxtNodePrimitive extends AxtWidget {

    protected String label;
    protected String nodeId;
    protected String color = "0x66aadd";
    protected String selectedColor = "0xffaa33";
    protected String labelColor = "#ffffff";
    protected int fontSize = 40;
    protected String eventPath;

    protected AxtNodePrimitive(String label, String nodeId) {
        this.label = label == null ? "" : label;
        this.nodeId = nodeId == null ? "" : nodeId;
    }

    public String label() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    public String nodeId() { return nodeId; }
    public void setNodeId(String nodeId) { this.nodeId = nodeId == null ? "" : nodeId; }

    public String color() { return color; }
    public void setColor(String color) { this.color = validateColor(color); }

    public String selectedColor() { return selectedColor; }
    public void setSelectedColor(String color) { this.selectedColor = validateColor(color); }

    public String eventPath() { return eventPath; }
    public void setEventPath(String eventPath) { this.eventPath = eventPath; }

    static String validateColor(String color) {
        String value = Objects.requireNonNull(color, "color");
        if (!value.matches("0x[0-9a-fA-F]{1,8}")) {
            throw new IllegalArgumentException("Invalid hex color: " + value);
        }
        return value;
    }

    protected void emitCommonHeader(JsBuilder js, String name, String kind) {
        js.line("const " + name + " = new THREE.Group();");
        js.line(name + ".userData.kind = " + JsBuilder.string(kind) + ";");
        js.line(name + ".userData.elementId = " + JsBuilder.string(name) + ";");
        js.line(name + ".userData.nodeId = " + JsBuilder.string(nodeId) + ";");
        js.line(name + ".userData.text = " + JsBuilder.string(label) + ";");
        js.line(name + ".position.set(" + JsBuilder.number(position().getX()) + ", "
                + JsBuilder.number(position().getY()) + ", " + JsBuilder.number(position().getZ()) + ");");
        js.line(name + ".scale.set(" + JsBuilder.number(scale().getX()) + ", "
                + JsBuilder.number(scale().getY()) + ", " + JsBuilder.number(scale().getZ()) + ");");
    }

    protected void emitCommonFooter(JsBuilder js, String name, String materialVar) {
        js.line(name + ".userData.setSelected = function (selected) {");
        js.line("  " + materialVar + ".color.setHex(selected ? " + selectedColor + " : " + color + ");");
        js.line("  " + name + ".userData.selected = !!selected;");
        js.line("};");
        js.line(name + ".userData.selected = false;");
        if (eventPath != null && !eventPath.isEmpty()) {
            js.line(name + ".addEventListener(\"selectstart\", function () {");
            js.line("  " + name + ".userData.setSelected(true);");
            js.line("  AXT.postEventTo(" + JsBuilder.string(eventPath) + ", \"wnf-select\", "
                    + JsBuilder.string(name) + ", { nodeId: " + JsBuilder.string(nodeId) + ", selected: true });");
            js.line("  AXT.postEventTo(" + JsBuilder.string(eventPath) + ", \"wnf-drag-begin\", "
                    + JsBuilder.string(name) + ", { nodeId: " + JsBuilder.string(nodeId) + " });");
            js.line("});");
            js.line(name + ".addEventListener(\"selectend\", function () {");
            js.line("  AXT.postEventTo(" + JsBuilder.string(eventPath) + ", \"wnf-drag-end\", "
                    + JsBuilder.string(name) + ", { nodeId: " + JsBuilder.string(nodeId) + " });");
            js.line("});");
        }
    }

    public void setSelected(boolean selected, GraphicsContext gc) {
        gc.appendJs(updateTarget(gc) + ".userData.setSelected(" + JsBuilder.bool(selected) + ");\n");
    }
}
