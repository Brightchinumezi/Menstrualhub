package com.bright.menstrualhub;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AuthManager auth = new AuthManager(this);
        if (auth.getSessionUserId() > 0) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_login);
        TextInputEditText email = findViewById(R.id.loginEmail);
        TextInputEditText password = findViewById(R.id.loginPassword);
        MaterialButton login = findViewById(R.id.loginButton);
        MaterialButton register = findViewById(R.id.registerLink);

        login.setOnClickListener(v -> {
            login.setEnabled(false);
            auth.login(emailText(email), passwordText(password), new AuthManager.AuthCallback() {
                @Override public void onSuccess(long userId) {
                    startActivity(new Intent(LoginActivity.this, MainActivity.class));
                    finish();
                }
                @Override public void onError(String message) {
                    login.setEnabled(true);
                    Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        });
        register.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private String emailText(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString();
    }
    private String passwordText(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString();
    }
}
