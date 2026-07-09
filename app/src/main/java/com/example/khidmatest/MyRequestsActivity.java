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

public class MyRequestsActivity extends DrawerActivity {

    private RecyclerView recyclerView;
    private CustomerJobAdapter adapter;
    private TextView tvEmpty;
    private final List<Job> allJobs = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!"customer".equals(UserSession.role)) {
            finish();
            return;
        }

        getLayoutInflater().inflate(R.layout.activity_my_requests, contentFrame, true);

        tvEmpty      = findViewById(R.id.tvEmpty);
        recyclerView = findViewById(R.id.recyclerRequests);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new CustomerJobAdapter();
        recyclerView.setAdapter(adapter);

        setupTabs();
        loadMyRequests();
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
                    filtered.add(job);
                    break;
            }
        }

        adapter.setJobs(filtered);

        if (filtered.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            switch (tabIndex) {
                case 0: tvEmpty.setText("No active requests right now"); break;
                case 1: tvEmpty.setText("No completed requests yet");    break;
                case 2: tvEmpty.setText("No requests found");            break;
            }
        } else {
            tvEmpty.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void loadMyRequests() {
        String customerId = FirebaseAuth.getInstance().getUid();

        FirebaseFirestore.getInstance()
                .collection("jobs")
                .whereEqualTo("customerId", customerId)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null) {
                        Toast.makeText(this, "Failed to load requests",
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