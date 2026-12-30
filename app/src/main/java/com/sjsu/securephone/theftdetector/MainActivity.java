package com.sjsu.securephone.theftdetector;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.support.annotation.NonNull;
import android.support.design.widget.TabLayout;
import android.support.v4.view.ViewPager;
import android.support.v7.app.AlertDialog;
import android.support.v7.app.AppCompatActivity;
import android.support.v7.widget.Toolbar;
import android.support.v4.app.ActivityCompat;
import android.support.v4.content.ContextCompat;
import android.content.pm.PackageManager;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.WindowManager;
import android.widget.Toast;

import butterknife.ButterKnife;

public class MainActivity extends AppCompatActivity {

    private boolean doubleBackToExitPressedOnce = false;
    private static final int RC_LOCATION = 101;
    private static final int RC_UNLOCK = 1;
    static final String EXTRA_UNLOCK_MODE = "unlock_mode";
    static final String MODE_RESUME = "resume";
    static final String MODE_POWER = "power";
    private boolean unlockPromptVisible = false;
    private boolean permissionRequestInFlight = false;
    private boolean uiReady = false;
    private String pendingUnlockMode = MODE_RESUME;

    private final BroadcastReceiver screenOffReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent != null && Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                requireUnlock();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.main_activity);
        ButterKnife.bind(this);

        Toolbar toolbar = (Toolbar) findViewById(R.id.tabanim_toolbar);
        setSupportActionBar(toolbar);
        SecurePrefs.wipeLegacyPlaintextPrefs(this);
        SecurePrefs.putBoolean(this, getString(R.string.preference_allow_power_key), false);
        registerReceiver(screenOffReceiver, new IntentFilter(Intent.ACTION_SCREEN_OFF));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!SessionManager.isAuthenticated(this)) {
            openLogin();
            return;
        }
        if (SecurePrefs.getBoolean(this, getString(R.string.preference_require_unlock_key), false)
                && !unlockPromptVisible) {
            promptUnlock(MODE_RESUME);
            return;
        }
        requestNeededPermissions();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (SessionManager.isAuthenticated(this) && !unlockPromptVisible && !permissionRequestInFlight) {
            requireUnlock();
        }
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(screenOffReceiver);
        super.onDestroy();
    }

    private void openLogin() {
        Intent loginActivity = new Intent(this, LoginActivity.class);
        loginActivity.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(loginActivity);
    }

    private void promptUnlock(String mode) {
        unlockPromptVisible = true;
        pendingUnlockMode = mode;
        Intent dialogIntent = new Intent(this, DialogActivity.class);
        dialogIntent.putExtra(EXTRA_UNLOCK_MODE, mode);
        startActivityForResult(dialogIntent, RC_UNLOCK);
    }

    private void requireUnlock() {
        SecurePrefs.putBoolean(this, getString(R.string.preference_require_unlock_key), true);
        SecurePrefs.putBoolean(this, getString(R.string.preference_allow_power_key), false);
    }

    private void requestNeededPermissions() {
        String[] perms = {
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        };
        if (hasPermissions(perms)) {
            sendAndOpenIntent();
        } else {
            permissionRequestInFlight = true;
            ActivityCompat.requestPermissions(this, perms, RC_LOCATION);
        }
    }

    private void setupViewPager(ViewPager viewPager) {
        ViewPagerAdapter adapter = new ViewPagerAdapter(getSupportFragmentManager());
        adapter.addFrag(new SIMDetectorFragment(), "SIM Info");
        adapter.addFrag(new continuousLocationFragment(), "Location Info");
        viewPager.setAdapter(adapter);
    }

    @Override
    public void onBackPressed() {
        if (doubleBackToExitPressedOnce) {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_HOME);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
            return;
        }

        this.doubleBackToExitPressedOnce = true;
        Toast.makeText(this, "Please BACK again to exit", Toast.LENGTH_SHORT).show();

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                doubleBackToExitPressedOnce = false;
            }
        }, 2000);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_logout) {
            SessionManager.endSession(this);
            openLogin();
            finish();
            return true;
        }

        if (id == R.id.action_settings) {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_HOME);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    public void sendAndOpenIntent() {
        if (uiReady) {
            return;
        }
        ViewPager viewPager = (ViewPager) findViewById(R.id.tabanim_viewpager);
        setupViewPager(viewPager);
        TabLayout tabLayout = (TabLayout) findViewById(R.id.tabanim_tabs);
        tabLayout.setupWithViewPager(viewPager);
        uiReady = true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        permissionRequestInFlight = false;
        if (requestCode == RC_LOCATION && hasPermissions(new String[] {
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        })) {
            sendAndOpenIntent();
        } else {
            Toast.makeText(getApplicationContext(), "Location permission is required to track this device", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean hasPermissions(String[] permissions) {
        for (String permission : permissions) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_POWER) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                boolean allowPower = SecurePrefs.getBoolean(this, getString(R.string.preference_allow_power_key), false);
                if (!allowPower) {
                    Intent closeDialog = new Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
                    sendBroadcast(closeDialog);
                    promptUnlock(MODE_POWER);
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != RC_UNLOCK) {
            return;
        }
        unlockPromptVisible = false;

        if (resultCode == Activity.RESULT_OK && data != null && data.getBooleanExtra("result", false)) {
            SecurePrefs.putBoolean(this, getString(R.string.preference_require_unlock_key), false);
            FirebaseStore.writeEvent("tracking_correct_pw", "unlock_ok");
            if (MODE_POWER.equals(pendingUnlockMode)) {
                SecurePrefs.putBoolean(this, getString(R.string.preference_allow_power_key), true);
                startService(new Intent(this, FlagCounterService.class));

                AlertDialog.Builder alertDialogBuilder = new AlertDialog.Builder(this);
                alertDialogBuilder.setMessage("Password is correct. Please hold the power button again.");
                alertDialogBuilder.setPositiveButton("OKAY", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                    }
                });
                alertDialogBuilder.create();
                alertDialogBuilder.show();
            }
        } else {
            requireUnlock();
            FirebaseStore.writeEvent("tracking_cancelled", "unlock_denied");
        }
    }
}
