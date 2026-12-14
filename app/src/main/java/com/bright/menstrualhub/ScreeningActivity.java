package com.bright.menstrualhub;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class ScreeningActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_screening);
        long userId = new AuthManager(this).getSessionUserId();
        ArrayList<HealthRepository.CycleRecord> records =
                new HealthRepository(this).getCycles(userId);
        ArrayList<String> findings =
                new HealthRepository(this).getScreeningFindings(records);
        StringBuilder text = new StringBuilder();
        for (String finding : findings) text.append("\u2022 ").append(finding).append('\n');
        ((TextView) findViewById(R.id.findings)).setText(text.toString().trim());
    }
}
