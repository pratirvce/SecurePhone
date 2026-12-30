package com.sjsu.securephone.theftdetector;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

public class DialogActivity extends AppCompatActivity {

    private EditText editTextPassword;
    private TextView statusView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        this.requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.activity_dialog);

        editTextPassword = (EditText) findViewById(R.id.editTextPassword);
        statusView = (TextView) findViewById(R.id.dialog_status);
        updateLockoutStatus();
    }

    public void onEnter(View view) {
        if (SessionManager.isLockedOut(this)) {
            updateLockoutStatus();
            return;
        }

        String password = editTextPassword.getText().toString();
        editTextPassword.setText("");

        if (password == null || password.length() == 0) {
            statusView.setText(R.string.error_field_required);
            return;
        }

        if (SessionManager.verifyLocalPassword(this, password)) {
            SessionManager.recordSuccessfulUnlock(this);
            Intent returnIntent = new Intent();
            returnIntent.putExtra("result", true);
            if (getIntent() != null) {
                returnIntent.putExtra(MainActivity.EXTRA_UNLOCK_MODE,
                        getIntent().getStringExtra(MainActivity.EXTRA_UNLOCK_MODE));
            }
            setResult(Activity.RESULT_OK, returnIntent);
            finish();
            return;
        }

        SessionManager.recordFailedUnlock(this);
        FirebaseStore.writeEvent("tracking_incorrect_pw", "failed_unlock");
        Intent returnIntent = new Intent();
        returnIntent.putExtra("result", false);
        setResult(Activity.RESULT_CANCELED, returnIntent);
        finish();
    }

    public void onCancel(View view) {
        Intent returnIntent = new Intent();
        returnIntent.putExtra("result", false);
        setResult(Activity.RESULT_CANCELED, returnIntent);
        finish();
    }

    @Override
    public void onBackPressed() {
        onCancel(null);
    }

    private void updateLockoutStatus() {
        if (SessionManager.isLockedOut(this)) {
            long seconds = (SessionManager.lockoutRemainingMs(this) + 999) / 1000;
            statusView.setText(getString(R.string.error_locked_out, seconds));
            Toast.makeText(this, statusView.getText(), Toast.LENGTH_SHORT).show();
        } else {
            statusView.setText("");
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_POWER) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                Intent closeDialog = new Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
                sendBroadcast(closeDialog);
            }
        }
        return super.dispatchKeyEvent(event);
    }
}
