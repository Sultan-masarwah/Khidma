package com.example.khidmatest;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class WorkersActivity extends DrawerActivity {

    private RecyclerView recyclerView;
    private WorkerAdapter adapter;
    private FirebaseFirestore db;
    private SearchView searchView;
    private TextView tvActiveFilters;
    private TextView tvFilterBadge;
    private TextView tvEmpty;

    private static final List<String> GOVERNORATES = Arrays.asList(
            "Any",
            "Amman", "Zarqa", "Irbid", "Balqa", "Aqaba",
            "Mafraq", "Jerash", "Ajloun", "Madaba",
            "Karak", "Tafilah", "Ma'an"
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getLayoutInflater().inflate(R.layout.activity_workers, contentFrame, true);

        recyclerView   = findViewById(R.id.recyclerWorkers);
        searchView     = findViewById(R.id.searchView);
        tvActiveFilters = findViewById(R.id.tvActiveFilters);
        tvFilterBadge  = findViewById(R.id.tvFilterBadge);
        tvEmpty        = findViewById(R.id.tvEmpty);
        ImageButton btnFilter = findViewById(R.id.btnFilter);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setHasFixedSize(true);

        adapter = new WorkerAdapter(this::openRequestServiceActivity);
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();

        setupSearch();
        loadWorkers();

        btnFilter.setOnClickListener(v -> showFilterBottomSheet());
    }

    // ── Search ────────────────────────────────────────────────────────────────

    private void setupSearch() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                adapter.search(query);
                updateEmptyState();
                return true;
            }
            @Override
            public boolean onQueryTextChange(String newText) {
                adapter.search(newText);
                updateEmptyState();
                return true;
            }
        });
    }

    // ── Filter bottom sheet ───────────────────────────────────────────────────

    private void showFilterBottomSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.bottom_sheet_filter, null);
        dialog.setContentView(view);

        Spinner spinnerGov         = view.findViewById(R.id.filterSpinnerGovernorate);
        TextInputEditText etService = view.findViewById(R.id.filterEditService);
        ChipGroup chipGroupRating  = view.findViewById(R.id.chipGroupRating);
        TextInputEditText etMaxRate = view.findViewById(R.id.filterEditMaxRate);

        // Setup governorate spinner
        ArrayAdapter<String> govAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, GOVERNORATES
        );
        govAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerGov.setAdapter(govAdapter);

        // ── Restore current filter state into the sheet ───────────────────────
        String currentGov = adapter.getFilterGovernorate();
        if (!currentGov.isEmpty()) {
            int idx = GOVERNORATES.indexOf(currentGov);
            if (idx >= 0) spinnerGov.setSelection(idx);
        }

        String currentService = adapter.getFilterService();
        if (!currentService.isEmpty()) etService.setText(currentService);

        double currentMinRating = adapter.getFilterMinRating();
        if (currentMinRating == 3.0)      chipGroupRating.check(R.id.chipRating3);
        else if (currentMinRating == 4.0) chipGroupRating.check(R.id.chipRating4);
        else if (currentMinRating == 4.5) chipGroupRating.check(R.id.chipRating45);
        else                              chipGroupRating.check(R.id.chipRatingAny);

        double currentMaxRate = adapter.getFilterMaxRate();
        if (currentMaxRate > 0)
            etMaxRate.setText(String.valueOf((int) currentMaxRate));

        // ── Apply button ──────────────────────────────────────────────────────
        view.findViewById(R.id.btnApplyFilters).setOnClickListener(v -> {

            String gov     = spinnerGov.getSelectedItem().toString();
            String service = etService.getText().toString().trim();

            double minRating = 0;
            int checkedChip  = chipGroupRating.getCheckedChipId();
            if      (checkedChip == R.id.chipRating3)  minRating = 3.0;
            else if (checkedChip == R.id.chipRating4)  minRating = 4.0;
            else if (checkedChip == R.id.chipRating45) minRating = 4.5;

            double maxRate = 0;
            String rawRate = etMaxRate.getText().toString().trim();
            if (!rawRate.isEmpty()) {
                try { maxRate = Double.parseDouble(rawRate); }
                catch (NumberFormatException e) {
                    Toast.makeText(this, "Invalid max rate", Toast.LENGTH_SHORT).show();
                    return;
                }
            }

            // "Any" governorate = no filter
            String govFilter = "Any".equals(gov) ? "" : gov;

            adapter.applyFilters(govFilter, service, minRating, maxRate);
            updateBadgeAndSummary();
            updateEmptyState();
            dialog.dismiss();
        });

        // ── Reset button ──────────────────────────────────────────────────────
        view.findViewById(R.id.btnResetFilters).setOnClickListener(v -> {
            adapter.resetFilters();
            updateBadgeAndSummary();
            updateEmptyState();
            dialog.dismiss();
        });

        dialog.show();
    }



    private void updateBadgeAndSummary() {
        int count = adapter.activeFilterCount();

        if (count > 0) {
            tvFilterBadge.setText(String.valueOf(count));
            tvFilterBadge.setVisibility(View.VISIBLE);
            tvActiveFilters.setVisibility(View.VISIBLE);
            tvActiveFilters.setText(buildSummaryText());
        } else {
            tvFilterBadge.setVisibility(View.GONE);
            tvActiveFilters.setVisibility(View.GONE);
        }
    }

    private String buildSummaryText() {
        List<String> parts = new ArrayList<>();
        if (!adapter.getFilterGovernorate().isEmpty())
            parts.add("📍 " + adapter.getFilterGovernorate());
        if (!adapter.getFilterService().isEmpty())
            parts.add("🔧 " + adapter.getFilterService());
        if (adapter.getFilterMinRating() > 0)
            parts.add("⭐ " + adapter.getFilterMinRating() + "+");
        if (adapter.getFilterMaxRate() > 0)
            parts.add("💰 Under $" + String.format(Locale.US, "%.0f", adapter.getFilterMaxRate()) + "/hr");
        return "Active filters: " + String.join("  •  ", parts);
    }

    private void updateEmptyState() {
        if (adapter.getItemCount() == 0) {
            tvEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    // ── Load workers ──────────────────────────────────────────────────────────

    private void loadWorkers() {
        db.collection("workers")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Worker> list = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        Worker worker = doc.toObject(Worker.class);
                        list.add(worker);
                    }
                    adapter.updateWorkerList(list);
                    updateEmptyState();
                })
                .addOnFailureListener(e -> {
                    Log.e("FIRESTORE", "Failed to load workers", e);
                    Toast.makeText(this, "Failed to load workers",
                            Toast.LENGTH_LONG).show();
                });
    }

    // ── Anti-spam request logic ───────────────────────────────────────────────

    private void openRequestServiceActivity(Worker worker) {
        String customerId = FirebaseAuth.getInstance().getUid();

        db.collection("jobs")
                .whereEqualTo("customerId", customerId)
                .whereEqualTo("workerId", worker.getUserId())
                .get()
                .addOnSuccessListener(query -> {
                    for (var doc : query.getDocuments()) {
                        String status = doc.getString("status");
                        if ("pending".equals(status) || "accepted".equals(status)) {
                            Toast.makeText(this,
                                    "You already have an active request with this worker.",
                                    Toast.LENGTH_LONG).show();
                            return;
                        }
                    }
                    createJob(worker, customerId);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error checking existing jobs",
                                Toast.LENGTH_SHORT).show()
                );
    }

    private void createJob(Worker worker, String customerId) {
        db.collection("users").document(customerId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    String customerName = snapshot.getString("name");
                    if (customerName == null)
                        customerName = snapshot.getString("email");

                    Job job = new Job(
                            customerId, customerName,
                            worker.getUserId(), worker.getName(),
                            worker.getService(), worker.getHourlyRate(),
                            "pending", System.currentTimeMillis()
                    );

                    db.collection("jobs")
                            .add(job)
                            .addOnSuccessListener(doc ->
                                    Toast.makeText(this, "Request sent successfully!",
                                            Toast.LENGTH_SHORT).show()
                            )
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "Failed to send request",
                                            Toast.LENGTH_SHORT).show()
                            );
                });
    }
}