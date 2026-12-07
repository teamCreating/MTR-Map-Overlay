package io.github.teamcreating.mtrmap.extension;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

final class GuiTexture {
    private GuiTexture() {}

    static void drawDockGlyph(GuiGraphics graphics, ResourceLocation glyph, int x, int y) {
        graphics.blit(RenderType::guiTextured, glyph, x, y, 0, 0, 12, 12, 16, 16, 16, 16);
    }
}
