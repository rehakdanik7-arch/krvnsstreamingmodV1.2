package com.streamvault;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Draws the KSM logo from the mod's resources. Isolated here so it can never break the rest. */
public final class Logo {
    private static final Identifier TEX = Identifier.of("krvns_streaming_mod", "textures/gui/logo.png");

    private Logo() { }

    public static void draw(DrawContext c, int x, int y, int w, int h) {
        try {
            c.drawTexture(RenderPipelines.GUI_TEXTURED, TEX, x, y, 0f, 0f, w, h, 288, 162, 288, 162);
        } catch (Exception ignored) { }
    }
}
