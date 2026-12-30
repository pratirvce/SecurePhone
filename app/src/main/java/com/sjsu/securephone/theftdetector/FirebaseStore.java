package com.sjsu.securephone.theftdetector;

import android.content.Context;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

final class FirebaseStore {
    private FirebaseStore() {
    }

    static DatabaseReference userRef() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return null;
        }
        return FirebaseDatabase.getInstance().getReference("users").child(user.getUid());
    }

    static void writeProfile(String email) {
        DatabaseReference ref = userRef();
        if (ref == null) {
            return;
        }
        Map<String, Object> profile = new HashMap<String, Object>();
        profile.put("email", email);
        profile.put("updatedAt", System.currentTimeMillis() / 1000);
        ref.child("profile").updateChildren(profile);
        ref.child("password").removeValue();
        ref.child("email").removeValue();
    }

    static void writeEvent(String child, String value) {
        DatabaseReference ref = userRef();
        if (ref == null) {
            return;
        }
        String ts = Long.toString(System.currentTimeMillis() / 1000);
        ref.child(child).child(ts).setValue(value);
    }

    static void writeLocation(double latitude, double longitude, String address) {
        DatabaseReference ref = userRef();
        if (ref == null) {
            return;
        }
        String ts = Long.toString(System.currentTimeMillis() / 1000);
        Map<String, Object> point = new HashMap<String, Object>();
        point.put("Latitude", latitude);
        point.put("Longitude", longitude);
        point.put("Address", address == null ? "" : address);
        ref.child("tracking").child(ts).setValue(point);
    }

    static void wipeLegacyPasswordNode(Context context) {
        DatabaseReference ref = userRef();
        if (ref != null) {
            ref.child("password").removeValue();
        }
    }
}
