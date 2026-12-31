package com.sjsu.securephone.theftdetector;

import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.v7.app.AppCompatActivity;
import android.text.TextUtils;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;

public class LoginActivity extends AppCompatActivity {

    private EditText mEmailView;
    private EditText mPasswordView;
    private TextView mErrorView;
    private Button mSignInButton;
    private Button mRegisterButton;
    private FirebaseAuth mAuth;
    private boolean mInProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_login);

        mEmailView = (EditText) findViewById(R.id.email);
        mPasswordView = (EditText) findViewById(R.id.password);
        mErrorView = (TextView) findViewById(R.id.login_error);
        mSignInButton = (Button) findViewById(R.id.email_sign_in_button);
        mRegisterButton = (Button) findViewById(R.id.email_register_button);
        mAuth = FirebaseAuth.getInstance();
        SecurePrefs.wipeLegacyPlaintextPrefs(this);
    }

    public void onSignIn(View view) {
        authenticate(false);
    }

    public void onRegister(View view) {
        authenticate(true);
    }

    private void authenticate(final boolean register) {
        if (mInProgress) {
            return;
        }

        final String email = mEmailView.getText().toString().trim();
        final String password = mPasswordView.getText().toString();

        if (TextUtils.isEmpty(email) || !SessionManager.isEmailValid(email)) {
            showError(getString(R.string.error_invalid_email));
            return;
        }
        if (register && !SessionManager.isPasswordValid(password)) {
            showError(getString(R.string.error_invalid_password));
            return;
        }
        if (!register && !SessionManager.isPasswordValid(password)) {
            showError(getString(R.string.error_invalid_password));
            return;
        }

        setInProgress(true);
        showError("");

        Task<AuthResult> task = register
                ? mAuth.createUserWithEmailAndPassword(email, password)
                : mAuth.signInWithEmailAndPassword(email, password);

        task.addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
            @Override
            public void onComplete(@NonNull Task<AuthResult> task) {
                setInProgress(false);
                mPasswordView.setText("");
                if (!task.isSuccessful() || mAuth.getCurrentUser() == null) {
                    showError(register
                            ? getString(R.string.error_register_failed)
                            : getString(R.string.error_sign_in_failed));
                    return;
                }

                SessionManager.startSession(LoginActivity.this, email, password);
                FirebaseStore.writeProfile(email);
                FirebaseStore.wipeLegacyPasswordNode(LoginActivity.this);
                finish();
            }
        });
    }

    private void setInProgress(boolean inProgress) {
        mInProgress = inProgress;
        mSignInButton.setEnabled(!inProgress);
        mRegisterButton.setEnabled(!inProgress);
    }

    private void showError(String message) {
        mErrorView.setText(message);
        mErrorView.setVisibility(TextUtils.isEmpty(message) ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onBackPressed() {
        moveTaskToBack(true);
    }
}
