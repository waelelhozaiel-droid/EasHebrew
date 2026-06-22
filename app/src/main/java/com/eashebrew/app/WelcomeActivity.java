package com.eashebrew.app;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

public class WelcomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        if (StudentSession.hasSession(this)) {
            startActivity(new Intent(this, BeginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
            return;
        }
        setContentView(R.layout.activity_welcome);
        MaterialButton btnStudent = findViewById(R.id.btn_welcome_continue);
        btnStudent.setOnClickListener(v -> startActivity(new Intent(this, StudentGateActivity.class)));

        findViewById(R.id.btn_welcome_teacher).setOnClickListener(v -> {
            Intent i = new Intent(this, BeginActivity.class);
            i.putExtra(BeginActivity.EXTRA_BYPASS_STUDENT_GATE, true);
            i.putExtra(BeginActivity.EXTRA_OPEN_TEACHER_TAB, true);
            startActivity(i);
        });
    }
}
