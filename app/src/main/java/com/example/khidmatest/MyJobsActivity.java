package com.example.khidmatest;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class MyJobsActivity extends DrawerActivity {

    private RecyclerView recyclerView;
    private JobAdapter adapter;
    private TextView tvEmpty;
    private final List<Job> allJobs = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getLayoutInflater().inflate(R.layout.activity_my_jobs, contentFrame, true);

        tvEmpty      = findViewById(R.id.tvEmpty);
        recyclerView = findViewById(R.id.recyclerJobs);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new JobAdapter();
        recyclerView.setAdapter(adapter);

        setupTabs();
        loadMyJobs();
    }

    private void setupTabs() {
        TabLayout tabLayout = findViewById(R.id.tabLayout);
        tabLayout.addTab(tabLayout.newTab().setText("Active"));
        tabLayout.addTab(tabLayout.newTab().setText("Completed"));
        tabLayout.addTab(tabLayout.newTab().setText("All"));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                applyFilter(tab.getPosition());
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    /**
     * 0 = Active    → pending + accepted
     * 1 = Completed → completed ONLY (✅ rejected removed from here)
     * 2 = All       → everything including rejected
     */
    private void applyFilter(int tabIndex) {
        List<Job> filtered = new ArrayList<>();

        for (Job job : allJobs) {
            String status = job.getStatus();
            switch (tabIndex) {
                case 0:
                    if ("pending".equals(status) || "accepted".equals(status))
                        filtered.add(job);
                    break;
                case 1:
                    if ("completed".equals(status)) // ✅ rejected excluded
                        filtered.add(job);
                    break;
                case 2:
                    filtered.add(job); // everything
                    break;
            }
        }

        adapter.setJobs(filtered);

        if (filtered.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            switch (tabIndex) {
                case 0: tvEmpty.setText("No active jobs right now");  break;
                case 1: tvEmpty.setText("No completed jobs yet");     break;
                case 2: tvEmpty.setText("No jobs found");             break;
            }
        } else {
            tvEmpty.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void loadMyJobs() {
        String workerId = FirebaseAuth.getInstance().getUid();

        FirebaseFirestore.getInstance()
                .collection("jobs")
                .whereEqualTo("workerId", workerId)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null) {
                        Toast.makeText(this, "Failed to load jobs",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    allJobs.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Job job = doc.toObject(Job.class);
                        job.setId(doc.getId());
                        allJobs.add(job);
                    }

                    TabLayout tabLayout = findViewById(R.id.tabLayout);
                    applyFilter(tabLayout.getSelectedTabPosition());
                });
    }
}