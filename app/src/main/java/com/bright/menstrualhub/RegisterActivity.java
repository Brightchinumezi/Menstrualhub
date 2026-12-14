package com.bright.menstrualhub;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class RegisterActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        TextInputEditText name = findViewById(R.id.registerName);
        TextInputEditText email = findViewById(R.id.registerEmail);
        TextInputEditText password = findViewById(R.id.registerPassword);
        MaterialButton register = findViewById(R.id.registerButton);

        register.setOnClickListener(v -> {
            register.setEnabled(false);
            new AuthManager(this).register(value(name), value(email), value(password),
                    new AuthManager.AuthCallback() {
                        @Override public void onSuccess(long userId) {
                            startActivity(new Intent(RegisterActivity.this, MainActivity.class));
                            finishAffinity();
                        }
                        @Override public void onError(String message) {
                            register.setEnabled(true);
                            Toast.makeText(RegisterActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    });
        });
    }

    private String value(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString();
    }
}
