package com.bright.menstrualhub;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {
    private long userId;
    private HealthRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        userId = new AuthManager(this).getSessionUserId();
        if (userId <= 0) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        repository = new HealthRepository(this);

        TextView greeting = findViewById(R.id.greeting);
        SQLiteDatabase db = new DatabaseHelper(this).getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT name FROM users WHERE id=?",
                new String[]{String.valueOf(userId)})) {
            if (c.moveToFirst()) greeting.setText("Hello, " + c.getString(0));
        }

        findViewById(R.id.addPeriodButton).setOnClickListener(v ->
                startActivity(new Intent(this, AddRecordActivity.class)));
        findViewById(R.id.pregnancyButton).setOnClickListener(v ->
                startActivity(new Intent(this, PregnancyActivity.class)));
        findViewById(R.id.screeningButton).setOnClickListener(v ->
                startActivity(new Intent(this, ScreeningActivity.class)));
        MaterialButton logout = findViewById(R.id.logoutButton);
        logout.setOnClickListener(v -> {
            new AuthManager(this).logout();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (userId <= 0) return;
        ArrayList<HealthRepository.CycleRecord> records = repository.getCycles(userId);
        ((TextView) findViewById(R.id.cycleInsight)).setText(repository.getCycleInsight(records));
        TextView recent = findViewById(R.id.recentRecords);
        if (records.isEmpty()) {
            recent.setText("No records yet");
        } else {
            StringBuilder text = new StringBuilder();
            int limit = Math.min(records.size(), 5);
            for (int i = 0; i < limit; i++) {
                HealthRepository.CycleRecord r = records.get(i);
                text.append(r.startDate).append("  |  ").append(r.flow);
                if (r.symptoms != null && !r.symptoms.isEmpty()) text.append("  |  ").append(r.symptoms);
                text.append('\n');
            }
            recent.setText(text.toString().trim());
        }
    }
}
