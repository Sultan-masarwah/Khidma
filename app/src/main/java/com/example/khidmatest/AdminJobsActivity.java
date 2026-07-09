package com.example.khidmatest;

import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AdminJobsActivity extends AppCompatActivity {

    private AdminJobAdapter adapter;
    private TextView tvEmpty;
    private RecyclerView recycler;
    private final List<Job> allJobs = new ArrayList<>();
    private String activeFilter = "all";
    private String searchQuery  = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_jobs);

        // Back button
        Toolbar toolbar = findViewById(R.id.adminToolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        recycler = findViewById(R.id.recyclerAdmin);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        tvEmpty = findViewById(R.id.tvEmpty);
        adapter = new AdminJobAdapter();
        recycler.setAdapter(adapter);

        // Search
        TextInputEditText editSearch = findViewById(R.id.editSearchJobs);
        editSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                searchQuery = s.toString().toLowerCase(Locale.getDefault()).trim();
                applyFilterAndSearch();
            }
        });

        // Status filter chips
        ChipGroup chipGroup = findViewById(R.id.chipGroupFilter);
        chipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if      (checkedId == R.id.chipAll)       activeFilter = "all";
            else if (checkedId == R.id.chipPending)   activeFilter = "pending";
            else if (checkedId == R.id.chipAccepted)  activeFilter = "accepted";
            else if (checkedId == R.id.chipCompleted) activeFilter = "completed";
            else if (checkedId == R.id.chipRejected)  activeFilter = "rejected";
            applyFilterAndSearch();
        });

        loadJobs();
    }

    private void loadJobs() {
        FirebaseFirestore.getInstance()
                .collection("jobs")
                .addSnapshotListener((snapshots, error) -> {
                    if (snapshots == null) return;
                    allJobs.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Job job = doc.toObject(Job.class);
                        job.setId(doc.getId());
                        allJobs.add(job);
                    }
                    applyFilterAndSearch();
                });
    }

    private void applyFilterAndSearch() {
        List<Job> filtered = new ArrayList<>();
        for (Job job : allJobs) {
            // Status filter
            boolean statusMatch = "all".equals(activeFilter)
                    || activeFilter.equals(job.getStatus());

            // Search: customer name or worker name
            boolean searchMatch = searchQuery.isEmpty()
                    || (job.getCustomerName() != null
                    && job.getCustomerName().toLowerCase().contains(searchQuery))
                    || (job.getWorkerName() != null
                    && job.getWorkerName().toLowerCase().contains(searchQuery));

            if (statusMatch && searchMatch) filtered.add(job);
        }

        adapter.setJobs(filtered);
        boolean empty = filtered.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    // ── Adapter ───────────────────────────────────────────────────────────────

    static class AdminJobAdapter extends RecyclerView.Adapter<AdminJobAdapter.VH> {

        private final List<Job> jobs = new ArrayList<>();

        void setJobs(List<Job> list) {
            jobs.clear(); jobs.addAll(list); notifyDataSetChanged();
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_admin_job, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Job job = jobs.get(position);
            holder.tvCustomer.setText("Customer: " + job.getCustomerName());
            holder.tvWorker.setText("Worker: "     + job.getWorkerName());
            holder.tvService.setText("Service: "   + job.getService());
            holder.tvStatus.setText(job.getStatus().toUpperCase());

            switch (job.getStatus()) {
                case "pending":   holder.tvStatus.setTextColor(Color.parseColor("#FF6B35")); break;
                case "accepted":  holder.tvStatus.setTextColor(Color.parseColor("#4CAF50")); break;
                case "completed": holder.tvStatus.setTextColor(Color.parseColor("#2196F3")); break;
                default:          holder.tvStatus.setTextColor(Color.parseColor("#9E9E9E")); break;
            }
        }

        @Override public int getItemCount() { return jobs.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvCustomer, tvWorker, tvService, tvStatus;
            VH(@NonNull View v) {
                super(v);
                tvCustomer = v.findViewById(R.id.tvJobCustomer);
                tvWorker   = v.findViewById(R.id.tvJobWorker);
                tvService  = v.findViewById(R.id.tvJobService);
                tvStatus   = v.findViewById(R.id.tvJobStatus);
            }
        }
    }
}