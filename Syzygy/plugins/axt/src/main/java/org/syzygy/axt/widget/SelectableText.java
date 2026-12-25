/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

import java.util.Objects;

import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsBuilder;
import org.syzygy.axt.JsContext;
import org.syzygy.axt.event.AxtEvent;

/**
 * Text widget that expands its plane and font scale on selection and returns to
 * 1.0 on deselection (AXT accessibility support without corrective VR lenses).
 */
public final class SelectableText extends AxtLabel {

    private final TextExpansionConfig config;
    private boolean selected;

    public SelectableText(String text) {
        this(text, new TextExpansionConfig());
    }

    public SelectableText(String text, TextExpansionConfig config) {
        super(text);
        this.config = Objects.requireNonNull(config, "config");
    }

    public static SelectableText create(GraphicsContext gc, String text, TextExpansionConfig config) {
        Objects.requireNonNull(gc, "gc");
        SelectableText widget = new SelectableText(text, config);
        widget.emitInto(gc);
        return widget;
    }

    public TextExpansionConfig config() { return config; }
    public boolean isSelected() { return selected; }

    public double selectionScale() {
        return selected ? config.factor() : 1.0;
    }

    public double expandedFontSize() {
        return fontSize() * config.factor();
    }

    @Override
    protected String idPrefix() {
        return "selectableText";
    }

    @Override
    protected String kind() {
        return "axt-selectable-text";
    }

    public String select(JsContext ctx) {
        return emitSelectionChange(true, ctx);
    }

    public String deselect(JsContext ctx) {
        return emitSelectionChange(false, ctx);
    }

    public String toggle(JsContext ctx) {
        return emitSelectionChange(!selected, ctx);
    }

    public String select(GraphicsContext gc) {
        return emitSelectionChange(true, gc);
    }

    public String deselect(GraphicsContext gc) {
        return emitSelectionChange(false, gc);
    }

    public String setSelected(boolean selected, GraphicsContext gc) {
        return emitSelectionChange(selected, gc);
    }

    /**
     * Emits an incremental scale change from 1.0 to the configured factor (or back)
     * and posts the corresponding event to POST /axt/event.
     */
    public String emitSelectionChange(boolean selected, JsContext ctx) {
        Objects.requireNonNull(ctx, "ctx");
        if (elementId() == null) {
            assignId(ctx, idPrefix());
        }
        return emitSelectionChange(selected, elementId(), ctx);
    }

    /** Emits an incremental selection update targeting this widget's runtime reference. */
    public String emitSelectionChange(boolean selected, GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        return emitSelectionChange(selected, updateTarget(gc), gc.js());
    }

    private String emitSelectionChange(boolean selected, String target, JsContext ctx) {
        this.selected = selected;
        String name = elementId();
        String scale = JsBuilder.number(selectionScale());
        String eventType = selected ? AxtEvent.TYPE_SELECT : AxtEvent.TYPE_DESELECT;
        JsBuilder js = new JsBuilder();
        js.line(target + ".scale.set(" + scale + ", " + scale + ", " + scale + ");");
        js.line(target + ".userData.selected = " + JsBuilder.bool(selected) + ";");
        js.line("AXT.postEvent(" + JsBuilder.string(eventType) + ", " + JsBuilder.string(name)
                + ", { expansion: " + scale + ", factor: " + JsBuilder.number(config.factor()) + " });");
        String emitted = js.build();
        ctx.append(emitted);
        return emitted;
    }

    @Override
    public String emit(JsContext ctx) {
        String base = super.emit(ctx);
        String name = elementId();
        String factor = JsBuilder.number(config.factor());
        JsBuilder js = new JsBuilder();
        js.append(base);
        js.line(name + ".userData.expansionFactor = " + factor + ";");
        js.line(name + ".userData.expansionMax = " + JsBuilder.number(config.max()) + ";");
        js.line(name + ".userData.baseFontSize = " + fontSize() + ";");
        js.line(name + ".userData.selected = " + JsBuilder.bool(selected) + ";");
        js.line(name + ".userData.setSelected = function (isSelected) {");
        js.line("  const scale = isSelected ? " + factor + " : 1;");
        js.line("  " + name + ".scale.set(scale, scale, scale);");
        js.line("  " + name + ".userData.selected = isSelected;");
        js.line("  " + name + ".userData.fontSize = isSelected ? " + JsBuilder.number(expandedFontSize()) + " : " + fontSize() + ";");
        js.line("  AXT.postEvent(isSelected ? \"select\" : \"deselect\", " + JsBuilder.string(name)
                + ", { expansion: scale });");
        js.line("};");
        js.line(name + ".addEventListener(\"selectstart\", function () {");
        js.line("  " + name + ".userData.setSelected(!" + name + ".userData.selected);");
        js.line("});");
        return js.build();
    }
}
