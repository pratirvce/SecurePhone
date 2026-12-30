package com.sjsu.securephone.theftdetector;

import android.content.Context;
import android.os.Bundle;
import android.support.v4.app.Fragment;
import android.telephony.TelephonyManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.google.android.gms.analytics.HitBuilders;
import com.google.android.gms.analytics.Tracker;

import butterknife.Bind;
import butterknife.ButterKnife;

public class SIMDetectorFragment extends Fragment {
    @Bind(R.id.is_root) TextView root_text;
    @Bind(R.id.is_root_available) TextView t1;
    @Bind(R.id.super_user_text) TextView su_text;
    @Bind(R.id.is_su_found) TextView t2;
    @Bind(R.id.is_busy_box_installed) TextView t3;
    @Bind(R.id.path) TextView t4;
    @Bind(R.id.voicemail_tag) TextView voicemail;
    @Bind(R.id.device_id) TextView device_id;
    @Bind(R.id.device_software_version) TextView device_software_version;
    @Bind(R.id.sim_serial) TextView sim_serial;
    private Tracker mTracker;

    public SIMDetectorFragment() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.sim_detector, container, false);

        AnalyticsActivity application = (AnalyticsActivity) getActivity().getApplication();
        mTracker = application.getTracker(AnalyticsActivity.TrackerName.APP_TRACKER);
        mTracker.setScreenName("SIM Info");
        mTracker.send(new HitBuilders.ScreenViewBuilder().build());

        ButterKnife.bind(this, view);

        TelephonyManager manager = (TelephonyManager) getActivity().getSystemService(Context.TELEPHONY_SERVICE);
        t1.setText(safe(manager.getSimCountryIso()));
        t2.setText(safe(manager.getNetworkOperatorName()));
        t3.setText(safe(manager.getSimOperatorName()));
        t4.setText(String.valueOf(manager.isNetworkRoaming()));
        voicemail.setText("Hidden");
        device_id.setText("Hidden");
        device_software_version.setText("Hidden");
        sim_serial.setText("Hidden");
        return view;
    }

    private String safe(String value) {
        return value == null || value.length() == 0 ? "Unavailable" : value;
    }
}
