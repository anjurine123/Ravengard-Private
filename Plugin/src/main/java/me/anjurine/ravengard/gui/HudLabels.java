package me.anjurine.ravengard.gui;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;

public final class HudLabels {
    private static final TextColor HEALTH = TextColor.color(0xFEFD04);
    private static final TextColor STAMINA = TextColor.color(0xFEFD06);

    private static final Style SHIFT_STYLE = Style.empty().font(Key.key("hypixel_ravengard", "ravengard"));
    private static final Component TO_CANVAS = glyph(0xCE000);
    private static final Component FROM_CANVAS = glyph(0xD2000);
    private static final Component ANCHOR = Component.text("\uFFFF");

    private HudLabels() {}

    public static Component render(String health, String stamina, Component minimap) {
        // The canvas glyphs shift the cursor 99,999px left and back. The shader
        // selects the row by color, with both X coordinates relative to screen center.
        final int rightEdgeX = 89;
        final int shaderOriginX = 89;
        final int rightOffset = rightEdgeX - shaderOriginX;

        return Component.text()
                .append(TO_CANVAS)
                .append(shift(rightOffset - width(health)))
                .append(Component.text(health, HEALTH))
                .append(shift(-width(stamina)))
                .append(Component.text(stamina, STAMINA))
                .append(minimap)
                // Keep the text bounds on screen but cancel the anchor's 1px advance.
                .append(shift(-rightOffset - 1))
                .append(FROM_CANVAS)
                .append(ANCHOR)
                .build();
    }

    private static int width(String label) {
        // Digits and '/' each advance six pixels in the default font.
        return label.length() * 6;
    }

    private static Component shift(int pixels) {
        return pixels == 0 ? Component.empty() : glyph(0xD0000 + pixels);
    }

    private static Component glyph(int codePoint) {
        return Component.text(Character.toString(codePoint), SHIFT_STYLE);
    }
}
