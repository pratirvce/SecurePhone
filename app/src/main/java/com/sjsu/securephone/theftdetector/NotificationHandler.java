package com.sjsu.securephone.theftdetector;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.widget.Toast;

public class NotificationHandler extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        String action = intent.getAction();
        if (TextUtils.isEmpty(action) || !continuousLocationFragment.ACTION_STOP.equals(action)) {
            return;
        }

        int notifId = intent.getIntExtra(continuousLocationFragment.EXTRA_NOTIFICATION_ID, 0);
        Intent serviceIntent = new Intent(context, LocationUpdateService.class);
        if (LocationUpdateService.isEnded) {
            context.stopService(serviceIntent);
            Toast.makeText(context, "Service stopped.", Toast.LENGTH_SHORT).show();
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            manager.cancel(notifId);
        }
    }
}
