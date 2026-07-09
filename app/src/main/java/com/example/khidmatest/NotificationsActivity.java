package com.example.khidmatest;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class NotificationsActivity extends DrawerActivity {

    private NotificationAdapter adapter;
    private TextView tvEmpty;
    private Button btnClearAll;

    private final List<String> notificationIds = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getLayoutInflater().inflate(R.layout.activity_notifications, contentFrame, true);

        tvEmpty     = findViewById(R.id.tvNoNotifications);
        btnClearAll = findViewById(R.id.btnClearAll);

        RecyclerView recyclerView = findViewById(R.id.recyclerNotifications);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new NotificationAdapter();
        recyclerView.setAdapter(adapter);

        btnClearAll.setOnClickListener(v -> clearAllNotifications());

        loadNotifications();
    }

    private void loadNotifications() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        // No orderBy here — sorting is done in memory below
        // This avoids the composite index requirement entirely
        FirebaseFirestore.getInstance()
                .collection("notifications")
                .whereEqualTo("userId", uid)
                .addSnapshotListener((snapshots, error) -> {

                    // Show error clearly instead of swallowing it silently
                    if (error != null) {
                        Toast.makeText(this,
                                "Failed to load notifications: " + error.getMessage(),
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    if (snapshots == null) return;

                    List<AppNotification> list = new ArrayList<>();
                    notificationIds.clear();

                    for (QueryDocumentSnapshot doc : snapshots) {
                        AppNotification n = doc.toObject(AppNotification.class);
                        n.setId(doc.getId());
                        list.add(n);
                        notificationIds.add(doc.getId());
                    }

                    // Sort newest first in memory — no composite index needed
                    list.sort((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));

                    adapter.setNotifications(list);

                    boolean empty = list.isEmpty();
                    tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
                    btnClearAll.setVisibility(empty ? View.GONE : View.VISIBLE);
                });
    }

    private void clearAllNotifications() {
        if (notificationIds.isEmpty()) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        for (String id : notificationIds) {
            db.collection("notifications").document(id).delete();
        }

        Toast.makeText(this, "All notifications cleared", Toast.LENGTH_SHORT).show();
    }
}