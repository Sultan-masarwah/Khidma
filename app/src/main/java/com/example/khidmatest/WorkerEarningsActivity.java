package com.example.khidmatest;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WorkerEarningsActivity extends DrawerActivity {

    private TextView totalEarningsText;
    private WorkerEarningsAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // ✅ Inflate into the drawer's content frame (consistent with all other activities)
        getLayoutInflater().inflate(R.layout.activity_worker_earnings, contentFrame, true);

        totalEarningsText = findViewById(R.id.textTotalEarnings);

        RecyclerView recyclerView = findViewById(R.id.recyclerCompletedJobs);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new WorkerEarningsAdapter();
        recyclerView.setAdapter(adapter);

        loadCompletedJobs();
    }

    private void loadCompletedJobs() {

        String workerId = FirebaseAuth.getInstance().getUid();

        // ✅ Real-time listener — updates instantly when a job is marked completed
        FirebaseFirestore.getInstance()
                .collection("jobs")
                .whereEqualTo("workerId", workerId)
                .whereEqualTo("status", "completed")
                .addSnapshotListener((snapshots, error) -> {

                    if (error != null || snapshots == null) {
                        Toast.makeText(this,
                                "Failed to load earnings",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    List<Job> jobs = new ArrayList<>();
                    double total = 0;

                    for (QueryDocumentSnapshot doc : snapshots) {
                        Job job = doc.toObject(Job.class);
                        job.setId(doc.getId());
                        jobs.add(job);

                        // ✅ Use actual hoursWorked (no longer defaults to 1)
                        double hours = job.getHoursWorked() > 0 ? job.getHoursWorked() : 0;
                        total += job.getHourlyRate() * hours;
                    }

                    adapter.setJobs(jobs);

                    // ✅ Proper currency formatting — e.g. $125.00 not $125.0
                    totalEarningsText.setText(
                            String.format(Locale.US, "Total Earnings: $%.2f", total)
                    );
                });
    }
}