package com.example.stegtile;

import androidx.wear.protolayout.ColorBuilders;
import androidx.wear.protolayout.DimensionBuilders;
import androidx.wear.protolayout.LayoutElementBuilders;
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement;
import androidx.wear.protolayout.ModifiersBuilders;
import androidx.wear.protolayout.TimelineBuilders;
import androidx.wear.tiles.RequestBuilders;
import androidx.wear.tiles.TileBuilders;
import androidx.wear.tiles.TileService;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.SettableFuture;

/** Tile with STEG / RÖRELSE / KALORIER, black background, three centered blocks. */
public class StegTileService extends TileService {
    private static final long FRESHNESS_MS = 15 * 60 * 1000L;

    private static final int COLOR_BG = 0xFF000000;
    private static final int COLOR_WHITE = 0xFFFFFFFF;
    private static final int COLOR_STEPS = 0xFF2EAAFF;
    private static final int COLOR_MOVE = 0xFF4CD964;
    private static final int COLOR_KCAL = 0xFFFF5262;

    private static final float TITLE_SP = 15f;
    private static final float VALUE_SP = 44f;

    @Override
    protected ListenableFuture<TileBuilders.Tile> onTileRequest(RequestBuilders.TileRequest requestParams) {
        SettableFuture<TileBuilders.Tile> result = SettableFuture.create();
        StepCounter.read(this, steps -> {
            try {
                Long kcal = StegPassiveService.todayCalories(this);
                result.set(buildTile(steps, kcal));
            } catch (RuntimeException e) {
                result.setException(e);
            }
        });
        return result;
    }

    private TileBuilders.Tile buildTile(Long steps, Long kcal) {
        LayoutElement stepsBlock = block("STEG", COLOR_STEPS,
                steps == null ? Fmt.MISSING : Fmt.grouped(steps));
        LayoutElement moveBlock = block("RÖRELSE", COLOR_MOVE, Fmt.MISSING); // no active-minutes type in Health Services 1.1.0
        LayoutElement kcalBlock = block("KALORIER", COLOR_KCAL,
                kcal == null ? Fmt.MISSING : Long.toString(kcal));

        LayoutElementBuilders.Column column = new LayoutElementBuilders.Column.Builder()
                .setWidth(DimensionBuilders.wrap())
                .setHeight(DimensionBuilders.wrap())
                .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                .addContent(stepsBlock)
                .addContent(spacer(10))
                .addContent(moveBlock)
                .addContent(spacer(10))
                .addContent(kcalBlock)
                .build();

        LayoutElementBuilders.Box root = new LayoutElementBuilders.Box.Builder()
                .setWidth(DimensionBuilders.expand())
                .setHeight(DimensionBuilders.expand())
                .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
                .setModifiers(new ModifiersBuilders.Modifiers.Builder()
                        .setBackground(new ModifiersBuilders.Background.Builder()
                                .setColor(ColorBuilders.argb(COLOR_BG))
                                .build())
                        .build())
                .addContent(column)
                .build();

        return new TileBuilders.Tile.Builder()
                .setResourcesVersion("1")
                .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(root))
                .setFreshnessIntervalMillis(FRESHNESS_MS)
                .build();
    }

    private static LayoutElement block(String title, int titleColor, String value) {
        return new LayoutElementBuilders.Column.Builder()
                .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                .addContent(text(title, TITLE_SP, titleColor))
                .addContent(text(value, VALUE_SP, COLOR_WHITE))
                .build();
    }

    private static LayoutElement text(String value, float sizeSp, int color) {
        return new LayoutElementBuilders.Text.Builder()
                .setText(value)
                .setMultilineAlignment(LayoutElementBuilders.TEXT_ALIGN_CENTER)
                .setFontStyle(new LayoutElementBuilders.FontStyle.Builder()
                        .setSize(DimensionBuilders.sp(sizeSp))
                        .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                        .setColor(ColorBuilders.argb(color))
                        .build())
                .build();
    }

    private static LayoutElement spacer(float dp) {
        return new LayoutElementBuilders.Spacer.Builder()
                .setHeight(DimensionBuilders.dp(dp))
                .build();
    }
}
