package com.example.khidmatest;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Locale;

public class MainActivity extends DrawerActivity {

    private TextView tvWelcome, tvPendingCount, tvAcceptedCount,
            tvCompletedCount, tvEarningsSummary;
    private Button btnShowWorkers, btnMyRequests, btnMyJobs, btnEarnings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getLayoutInflater().inflate(R.layout.activity_main, contentFrame, true);

        tvWelcome         = findViewById(R.id.tvWelcome);
        tvPendingCount    = findViewById(R.id.tvPendingCount);
        tvAcceptedCount   = findViewById(R.id.tvAcceptedCount);
        tvCompletedCount  = findViewById(R.id.tvCompletedCount);
        tvEarningsSummary = findViewById(R.id.tvEarningsSummary);

        btnShowWorkers = findViewById(R.id.btnShowWorkers);
        btnMyRequests  = findViewById(R.id.btnMyRequests);
        btnMyJobs      = findViewById(R.id.btnMyJobs);
        btnEarnings    = findViewById(R.id.btnEarnings);

        setupByRole();
    }

    @Override
    protected void onResume() {
        super.onResume();
        setupByRole();
    }

    private void setupByRole() {
        if (UserSession.role == null) {
            tvWelcome.setText("Welcome!");
            return;
        }
        if ("customer".equals(UserSession.role)) {
            setupCustomerDashboard();
        } else if ("worker".equals(UserSession.role)) {
            setupWorkerDashboard();
        }
    }


    private void loadWelcomeName() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        FirebaseFirestore.getInstance()
                .collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    String name = doc.getString("name");
                    if (name != null && !name.isEmpty()) {
                        tvWelcome.setText("Welcome, " + name + "!");
                    }
                });
    }

    // ── Customer dashboard ────────────────────────────────────────────────────

    private void setupCustomerDashboard() {
        loadWelcomeName();

        btnShowWorkers.setVisibility(View.VISIBLE);
        btnMyRequests.setVisibility(View.VISIBLE);
        btnMyJobs.setVisibility(View.GONE);
        btnEarnings.setVisibility(View.GONE);
        tvEarningsSummary.setVisibility(View.GONE);

        btnShowWorkers.setOnClickListener(v ->
                startActivity(new Intent(this, WorkersActivity.class)));
        btnMyRequests.setOnClickListener(v ->
                startActivity(new Intent(this, MyRequestsActivity.class)));

        String customerId = FirebaseAuth.getInstance().getUid();

        FirebaseFirestore.getInstance()
                .collection("jobs")
                .whereEqualTo("customerId", customerId)
                .addSnapshotListener((snapshots, error) -> {
                    if (snapshots == null || error != null) return;

                    int pending = 0, accepted = 0, completed = 0;
                    for (var doc : snapshots.getDocuments()) {
                        String status = doc.getString("status");
                        if (status == null) continue;
                        switch (status) {
                            case "pending":   pending++;   break;
                            case "accepted":  accepted++;  break;
                            case "completed": completed++; break;
                        }
                    }

                    tvPendingCount.setText(String.valueOf(pending));
                    tvAcceptedCount.setText(String.valueOf(accepted));
                    tvCompletedCount.setText(String.valueOf(completed));
                });
    }

    // ── Worker dashboard ──────────────────────────────────────────────────────

    private void setupWorkerDashboard() {
        loadWelcomeName();

        btnMyJobs.setVisibility(View.VISIBLE);
        btnEarnings.setVisibility(View.VISIBLE);
        btnShowWorkers.setVisibility(View.GONE);
        btnMyRequests.setVisibility(View.GONE);
        tvEarningsSummary.setVisibility(View.VISIBLE);

        btnMyJobs.setOnClickListener(v ->
                startActivity(new Intent(this, MyJobsActivity.class)));
        btnEarnings.setOnClickListener(v ->
                startActivity(new Intent(this, WorkerEarningsActivity.class)));

        String workerId = FirebaseAuth.getInstance().getUid();

        FirebaseFirestore.getInstance()
                .collection("jobs")
                .whereEqualTo("workerId", workerId)
                .addSnapshotListener((snapshots, error) -> {
                    if (snapshots == null || error != null) return;

                    int pending = 0, accepted = 0, completed = 0;
                    double totalEarnings = 0;

                    for (var doc : snapshots.getDocuments()) {
                        String status = doc.getString("status");
                        if (status == null) continue;
                        switch (status) {
                            case "pending":  pending++;  break;
                            case "accepted": accepted++; break;
                            case "completed":
                                completed++;
                                Double rate  = doc.getDouble("hourlyRate");
                                Double hours = doc.getDouble("hoursWorked");
                                if (rate != null && hours != null && hours > 0)
                                    totalEarnings += rate * hours;
                                break;
                        }
                    }

                    tvPendingCount.setText(String.valueOf(pending));
                    tvAcceptedCount.setText(String.valueOf(accepted));
                    tvCompletedCount.setText(String.valueOf(completed));
                    tvEarningsSummary.setText(
                            String.format(Locale.US, "Total Earned: $%.2f", totalEarnings));
                });
    }
}