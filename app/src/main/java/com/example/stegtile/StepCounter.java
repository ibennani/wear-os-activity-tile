package com.example.stegtile;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;

import java.time.LocalDate;

/**
 * Today's steps from the hardware step counter (TYPE_STEP_COUNTER).
 *
 * The counter is cumulative since boot. We store the last counter value and add the
 * difference on every reading, so steps are counted correctly however rarely we read.
 * The day's total is only trusted if the previous reading was yesterday; otherwise the
 * steps of the day before our first reading are unknown and we return null ("–").
 */
final class StepCounter {
    interface Callback {
        /** steps today, or null if not known */
        void onResult(Long steps);
    }

    static final String PREFS = "stegtile";
    private static final String K_LAST = "steps_last_counter";
    private static final String K_LAST_DAY = "steps_last_day";
    private static final String K_DAY = "steps_day";
    private static final String K_STEPS = "steps_total_today";
    private static final String K_OK = "steps_day_known";
    private static final long TIMEOUT_MS = 4000;

    private StepCounter() {}

    static void read(Context ctx, Callback cb) {
        if (ctx.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
            cb.onResult(null);
            return;
        }
        SensorManager sm = ctx.getSystemService(SensorManager.class);
        Sensor sensor = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        if (sensor == null) {
            cb.onResult(null);
            return;
        }
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Handler main = new Handler(Looper.getMainLooper());
        final boolean[] done = {false};

        SensorEventListener listener = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent event) {
                if (done[0]) return;
                done[0] = true;
                main.removeCallbacksAndMessages(null);
                sm.unregisterListener(this);
                cb.onResult(apply(prefs, (long) event.values[0], LocalDate.now()));
            }

            @Override
            public void onAccuracyChanged(Sensor s, int accuracy) {}
        };
        Runnable timeout = () -> {
            if (done[0]) return;
            done[0] = true;
            sm.unregisterListener(listener);
            cb.onResult(null);
        };
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL, 0, main);
        main.postDelayed(timeout, TIMEOUT_MS);
    }

    /** Pure state update, exposed for clarity. Returns today's steps or null if unknown. */
    static synchronized Long apply(SharedPreferences p, long counter, LocalDate today) {
        String todayStr = today.toString();
        long last = p.getLong(K_LAST, -1L);
        String lastDay = p.getString(K_LAST_DAY, null);
        String day = p.getString(K_DAY, null);
        long steps = p.getLong(K_STEPS, 0L);
        boolean known = p.getBoolean(K_OK, false);

        if (last < 0) {
            // First ever reading: we have no baseline for steps before this point.
            steps = 0;
            known = false;
            day = todayStr;
        } else {
            long delta = counter >= last ? counter - last : counter; // counter reset by reboot
            if (!todayStr.equals(day)) {
                if (today.minusDays(1).toString().equals(lastDay)) {
                    // Last reading was yesterday: steps since then are (approximately) today's.
                    steps = delta;
                    known = true;
                } else {
                    steps = 0;
                    known = false;
                }
                day = todayStr;
            } else {
                steps += delta;
            }
        }
        p.edit()
                .putLong(K_LAST, counter)
                .putString(K_LAST_DAY, todayStr)
                .putString(K_DAY, day)
                .putLong(K_STEPS, steps)
                .putBoolean(K_OK, known)
                .apply();
        return known ? steps : null;
    }
}
