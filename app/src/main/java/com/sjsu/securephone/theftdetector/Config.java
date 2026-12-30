package com.sjsu.securephone.theftdetector;

import android.content.Context;

public class Config {
    public static String firebaseUrl(Context context) {
        String url = context.getString(R.string.firebase_database_url);
        if (url == null || url.length() == 0) {
            throw new IllegalStateException("firebase_database_url is missing. Copy app/google-services.json.example to app/google-services.json and fill in your Firebase project values.");
        }
        if (!url.endsWith("/")) {
            return url + "/";
        }
        return url;
    }
}
