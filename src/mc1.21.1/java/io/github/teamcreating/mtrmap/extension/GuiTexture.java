package io.github.teamcreating.mtrmap.extension;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

final class GuiTexture {
    private GuiTexture() {}

    static void drawDockGlyph(GuiGraphics graphics, ResourceLocation glyph, int x, int y) {
        graphics.blit(glyph, x, y, 12, 12, 0, 0, 16, 16, 16, 16);
    }
}
