/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.material;

import org.syzygy.axt.GraphicsContext;

public abstract class Material {
    private Object owningObject;

    public Object getOwningObject() { return owningObject; }
    public void setOwningObject(Object owningObject) { this.owningObject = owningObject; }

    public abstract String getMaterialContext();
    public abstract void dispose(GraphicsContext gc);
}
