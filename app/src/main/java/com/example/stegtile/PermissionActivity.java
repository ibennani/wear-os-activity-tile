package com.example.stegtile;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;

import androidx.health.services.client.HealthServices;
import androidx.health.services.client.data.DataType;
import androidx.health.services.client.data.PassiveListenerConfig;
import androidx.wear.tiles.TileService;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;

import java.util.Collections;

/** Opens once from the launcher: asks for permissions and starts passive calorie monitoring. */
public class PermissionActivity extends Activity {
    private static final int REQ_ACTIVITY = 1;

    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        status = new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setBackgroundColor(Color.BLACK);
        status.setTextSize(16);
        status.setPadding(24, 24, 24, 24);
        setContentView(status);
        setStatus("Steg: begär behörigheter...");
        requestNext();
    }

    private void requestNext() {
        // Only ACTIVITY_RECOGNITION is requested. BODY_SENSORS is not needed for steps or calories
        // (it is for heart rate), and on this watch the system closed its dialog without asking,
        // which left the app in an error state. BODY_SENSORS_BACKGROUND cannot be requested
        // without BODY_SENSORS, so it is not requested either.
        if (checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION}, REQ_ACTIVITY);
        } else {
            registerPassive();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (!granted) {
            setStatus("Behörighet nekades (" + permissions[0] + "). Öppna appen igen och tryck Tillåt.");
            TileService.getUpdater(this).requestUpdate(StegTileService.class);
            return;
        }
        requestNext();
    }

    private void registerPassive() {
        PassiveListenerConfig config = new PassiveListenerConfig.Builder()
                .setDataTypes(Collections.singleton(DataType.CALORIES_DAILY))
                .build();
        ListenableFuture<Void> f = HealthServices.getClient(this)
                .getPassiveMonitoringClient()
                .setPassiveListenerServiceAsync(StegPassiveService.class, config);
        Futures.addCallback(f, new FutureCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                setStatus("Steg: klart. Kalorier uppdateras i bakgrunden.");
                TileService.getUpdater(PermissionActivity.this).requestUpdate(StegTileService.class);
            }

            @Override
            public void onFailure(Throwable t) {
                setStatus("Kalorier: kunde inte starta (" + t.getClass().getSimpleName() + ": " + t.getMessage() + ")");
                TileService.getUpdater(PermissionActivity.this).requestUpdate(StegTileService.class);
            }
        }, getMainExecutor());
    }

    private void setStatus(String text) {
        status.setText(text);
    }
}
