package com.sjsu.securephone.theftdetector;

import android.app.Service;
import android.content.Intent;
import android.os.CountDownTimer;
import android.os.IBinder;

public class FlagCounterService extends Service {

    CountDownTimer cdt = null;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        cdt = new CountDownTimer(30000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
            }

            @Override
            public void onFinish() {
                SecurePrefs.putBoolean(FlagCounterService.this,
                        getString(R.string.preference_allow_power_key), false);
                stopSelf();
            }
        };
        cdt.start();
    }

    @Override
    public void onDestroy() {
        if (cdt != null) {
            cdt.cancel();
        }
        super.onDestroy();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_NOT_STICKY;
    }
}
