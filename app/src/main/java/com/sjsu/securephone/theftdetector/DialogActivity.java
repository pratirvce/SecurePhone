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

        final String password = editTextPassword.getText().toString();
        editTextPassword.setText("");

        if (password == null || password.length() == 0) {
            statusView.setText(R.string.error_field_required);
            return;
        }

        final String email = SessionManager.currentEmail(this);
        if (email != null && email.length() > 0) {
            com.google.firebase.auth.FirebaseAuth.getInstance()
                    .signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, new com.google.android.gms.tasks.OnCompleteListener<com.google.firebase.auth.AuthResult>() {
                        @Override
                        public void onComplete(@android.support.annotation.NonNull com.google.android.gms.tasks.Task<com.google.firebase.auth.AuthResult> task) {
                            if (task.isSuccessful()) {
                                finishUnlock(true);
                                return;
                            }
                            finishUnlock(SessionManager.verifyLocalPassword(DialogActivity.this, password));
                        }
                    });
            return;
        }

        finishUnlock(SessionManager.verifyLocalPassword(this, password));
    }

    private void finishUnlock(boolean success) {
        if (success) {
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
                onCancel(null);
            }
        }
        return super.dispatchKeyEvent(event);
    }
}
