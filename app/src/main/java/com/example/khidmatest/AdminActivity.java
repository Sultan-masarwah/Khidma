package com.example.khidmatest;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class AdminActivity extends AppCompatActivity {

    private TextView tvWorkerCount, tvCustomerCount, tvJobCount;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        db = FirebaseFirestore.getInstance();

        tvWorkerCount   = findViewById(R.id.tvWorkerCount);
        tvCustomerCount = findViewById(R.id.tvCustomerCount);
        tvJobCount      = findViewById(R.id.tvJobCount);

        Button btnViewWorkers   = findViewById(R.id.btnViewWorkers);
        Button btnViewCustomers = findViewById(R.id.btnViewCustomers);
        Button btnViewJobs      = findViewById(R.id.btnViewJobs);
        Button btnViewFeedback  = findViewById(R.id.btnViewFeedback);
        Button btnLogout        = findViewById(R.id.btnLogout);

        loadStats();

        btnViewWorkers.setOnClickListener(v ->
                startActivity(new Intent(this, AdminUsersActivity.class)
                        .putExtra("type", "workers")));

        btnViewCustomers.setOnClickListener(v ->
                startActivity(new Intent(this, AdminUsersActivity.class)
                        .putExtra("type", "customers")));

        btnViewJobs.setOnClickListener(v ->
                startActivity(new Intent(this, AdminJobsActivity.class)));

        btnViewFeedback.setOnClickListener(v ->
                startActivity(new Intent(this, AdminFeedbackActivity.class)));

        btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            UserSession.role = null;
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }

    private void loadStats() {
        // Live worker count
        db.collection("workers").addSnapshotListener((s, e) -> {
            if (s != null) tvWorkerCount.setText(String.valueOf(s.size()));
        });

        // Live customer count
        db.collection("customers").addSnapshotListener((s, e) -> {
            if (s != null) tvCustomerCount.setText(String.valueOf(s.size()));
        });

        // Live job count
        db.collection("jobs").addSnapshotListener((s, e) -> {
            if (s != null) tvJobCount.setText(String.valueOf(s.size()));
        });
    }
}