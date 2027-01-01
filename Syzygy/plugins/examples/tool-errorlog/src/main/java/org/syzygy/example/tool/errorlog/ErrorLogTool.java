/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.syzygy.example.tool.errorlog;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.syzygy.axt.AxtScene;
import org.syzygy.axt.Vector3;
import org.syzygy.axt.widget.LayoutMode;
import org.syzygy.axt.widget.PanelWidget;
import org.syzygy.axt.widget.SelectableText;
import org.syzygy.axt.widget.TextExpansionConfig;
import org.syzygy.core.ErrorLogService;
import org.syzygy.workverse.VirtualTool;

public final class ErrorLogTool implements VirtualTool {

    public static final String ID = "tool.errorlog";
    public static final String TITLE = "Error Log";
    public static final String PANEL_MARKER = "ERROR_LOG";
    public static final String PANEL_ID = "errorLogPanel";
    public static final int MAX_VISIBLE_ENTRIES = 20;
    public static final String EMPTY_STATE = "No errors";
    public static final TextExpansionConfig EXPANSION = new TextExpansionConfig(2.0, 3.0);

    private final ErrorLogService log;

    public ErrorLogTool() {
        this(ErrorLogService.shared());
    }

    public ErrorLogTool(ErrorLogService log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public String id() { return ID; }

    @Override
    public String title() { return TITLE; }

    @Override
    public boolean is2D() { return true; }

    public PanelModel panelModel() {
        return new PanelModel(PANEL_MARKER, TITLE, log.recentEntries(MAX_VISIBLE_ENTRIES));
    }

    @Override
    public void contributeScene(AxtScene roomScene, AxtScene toolScene) {
        PanelModel model = panelModel();
        toolScene.comment(PANEL_MARKER);
        toolScene.sceneObject(PANEL_ID, PANEL_MARKER,
                Map.of("toolId", ID, "title", model.title(), "entries", model.entries()));

        PanelWidget panel = new PanelWidget();
        panel.setElementId(PANEL_ID);
        panel.layout(LayoutMode.COLUMN).spacing(0.12).padding(0.0, 0.0)
                .itemSize(1.6, 0.22).size(1.8, 1.2);
        panel.setPosition(new Vector3(0.0, 1.4, -2.2));

        SelectableText heading = new SelectableText(model.title(), EXPANSION);
        heading.setElementId("errorLogTitle");
        panel.addChild(heading);

        if (model.entries().isEmpty()) {
            SelectableText empty = new SelectableText(EMPTY_STATE, EXPANSION);
            empty.setElementId("errorLogEmpty");
            panel.addChild(empty);
        } else {
            for (int i = 0; i < model.entries().size(); i++) {
                SelectableText entry = new SelectableText(model.entries().get(i), EXPANSION);
                entry.setElementId("errorLogEntry" + i);
                panel.addChild(entry);
            }
        }
        toolScene.add(panel);
    }

    public record PanelModel(String marker, String title, List<String> entries) {
        public String snapshot() {
            StringBuilder sb = new StringBuilder(marker).append('\n').append(title).append('\n');
            for (String entry : entries) {
                sb.append(entry).append('\n');
            }
            return sb.toString();
        }
    }
}
