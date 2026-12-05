package com.example.stegtile;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

import androidx.health.services.client.PassiveListenerService;
import androidx.health.services.client.data.DataPointContainer;
import androidx.health.services.client.data.DataType;
import androidx.health.services.client.data.IntervalDataPoint;
import androidx.wear.tiles.TileService;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Receives daily calorie data from Health Services and keeps today's total.
 * Summed per day; a new day starts at zero. No data today means "–" on the tile.
 */
public class StegPassiveService extends PassiveListenerService {
    private static final String K_CAL_DAY = "cal_day";
    private static final String K_CAL = "cal_today";

    @Override
    public void onNewDataPointsReceived(DataPointContainer container) {
        List<IntervalDataPoint<Double>> points = container.getData(DataType.CALORIES_DAILY);
        if (points == null || points.isEmpty()) return;

        LocalDate today = LocalDate.now();
        Instant boot = Instant.now().minusMillis(SystemClock.elapsedRealtime());
        double added = 0;
        for (IntervalDataPoint<Double> dp : points) {
            Instant end = dp.getEndInstant(boot);
            if (end.atZone(ZoneId.systemDefault()).toLocalDate().equals(today)) {
                added += dp.getValue();
            }
        }

        SharedPreferences p = getSharedPreferences(StepCounter.PREFS, MODE_PRIVATE);
        boolean sameDay = today.toString().equals(p.getString(K_CAL_DAY, null));
        float previous = sameDay ? p.getFloat(K_CAL, 0f) : 0f;
        p.edit()
                .putString(K_CAL_DAY, today.toString())
                .putFloat(K_CAL, (float) (previous + added))
                .apply();

        TileService.getUpdater(this).requestUpdate(StegTileService.class);
    }

    /** Today's calories rounded to an integer, or null if there is no data for today. */
    static Long todayCalories(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(StepCounter.PREFS, Context.MODE_PRIVATE);
        if (!LocalDate.now().toString().equals(p.getString(K_CAL_DAY, null))) return null;
        return (long) Math.round(p.getFloat(K_CAL, 0f));
    }
}
