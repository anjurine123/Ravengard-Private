package me.anjurine.ravengard.gui;

import me.anjurine.ravengard.management.Minimap;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;

import java.util.Map;

public final class MinimapLabels {
    private static final Style GLYPH_STYLE = Style.empty().font(Key.key("hypixel_ravengard", "ravengard"));
    private static final TextColor WHITE = TextColor.color(0xFFFFFF);
    private static final int GLYPH_ADVANCE = 5;
    private static final int BACKGROUND = 0xE100;
    private static final int FRAME = 0xE101;
    private static final int PLAYER_MARKER = 0xE102;

    private static final Map<String, int[]> LAYOUTS = Map.of(
            "crypt", tiles(0xE110, 6),
            "hub", tiles(0xE120, 6),
            "tutorial", tiles(0xE126, 6),
            "ruins", tiles(0xF25D, 6)
    );

    private MinimapLabels() {}

    public static Component render(Minimap.Snapshot minimap) {
        int[] tiles = LAYOUTS.get(minimap.map());
        int tileCount = tiles == null ? 0 : tiles.length;

        // The shader positions these glyphs absolutely at the top-right corner.
        TextComponent.Builder builder = Component.text()
                .append(glyph(BACKGROUND, WHITE));
        if (tiles != null) {
            TextColor position = TextColor.color(minimap.positionTint());
            for (int tile : tiles) {
                builder.append(glyph(tile, position));
            }
        }
        builder.append(glyph(FRAME, WHITE))
                .append(glyph(PLAYER_MARKER, TextColor.color(minimap.markerTint())))
                // These glyphs are only shader inputs; cancel their advances so the sidebar stays empty.
                .append(shift(-(tileCount + 3) * GLYPH_ADVANCE));
        return builder.build();
    }

    private static int[] tiles(int first, int count) {
        int[] tiles = new int[count];
        for (int i = 0; i < count; i++) {
            tiles[i] = first + i;
        }
        return tiles;
    }

    private static Component glyph(int codePoint, TextColor color) {
        return Component.text(Character.toString(codePoint), GLYPH_STYLE).color(color);
    }

    private static Component shift(int pixels) {
        return Component.text(Character.toString(0xD0000 + pixels), GLYPH_STYLE);
    }
}
