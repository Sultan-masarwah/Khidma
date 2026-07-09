package com.example.khidmatest;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MyFeedbackActivity extends DrawerActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getLayoutInflater().inflate(R.layout.activity_my_feedback, contentFrame, true);

        RecyclerView recycler = findViewById(R.id.recyclerMyFeedback);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        TextView tvEmpty = findViewById(R.id.tvEmpty);

        MyFeedbackAdapter adapter = new MyFeedbackAdapter();
        recycler.setAdapter(adapter);

        String uid = FirebaseAuth.getInstance().getUid();

        FirebaseFirestore.getInstance()
                .collection("feedback")
                .whereEqualTo("userId", uid)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (snapshots == null) return;

                    List<Map<String, Object>> list = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        list.add(doc.getData());
                    }

                    adapter.setData(list);

                    boolean empty = list.isEmpty();
                    tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
                    recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
                });
    }

    // ── Adapter ───────────────────────────────────────────────────────────────

    static class MyFeedbackAdapter
            extends RecyclerView.Adapter<MyFeedbackAdapter.VH> {

        private final List<Map<String, Object>> data = new ArrayList<>();

        void setData(List<Map<String, Object>> newData) {
            data.clear();
            data.addAll(newData);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_my_feedback, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Map<String, Object> item = data.get(position);

            String category   = str(item, "category");
            String message    = str(item, "message");
            String status     = str(item, "status");
            String adminReply = str(item, "adminReply");
            long   ts = item.get("timestamp") instanceof Long
                    ? (Long) item.get("timestamp") : 0L;

            holder.tvCategory.setText(category);
            holder.tvMessage.setText(message);

            String time = new SimpleDateFormat("MMM d, yyyy  h:mm a",
                    Locale.getDefault()).format(new Date(ts));
            holder.tvTime.setText(time);

            boolean resolved = "resolved".equals(status);

            // Status bar + badge
            holder.statusBar.setBackgroundColor(
                    resolved ? Color.parseColor("#4CAF50")
                            : Color.parseColor("#FF6B35")
            );
            holder.tvStatus.setText(resolved ? "Resolved" : "Open");
            holder.tvStatus.setTextColor(
                    resolved ? Color.parseColor("#4CAF50")
                            : Color.parseColor("#FF6B35")
            );

            // Admin reply section
            if (!adminReply.isEmpty()) {
                holder.tvAdminReply.setText(adminReply);
                holder.layoutAdminReply.setVisibility(View.VISIBLE);
            } else {
                holder.layoutAdminReply.setVisibility(View.GONE);
            }
        }

        private String str(Map<String, Object> map, String key) {
            Object v = map.get(key);
            return v == null ? "" : String.valueOf(v);
        }

        @Override
        public int getItemCount() { return data.size(); }

        static class VH extends RecyclerView.ViewHolder {
            View statusBar;
            TextView tvCategory, tvStatus, tvTime, tvMessage, tvAdminReply;
            LinearLayout layoutAdminReply;

            VH(@NonNull View v) {
                super(v);
                statusBar       = v.findViewById(R.id.myFeedbackStatusBar);
                tvCategory      = v.findViewById(R.id.tvMyCategory);
                tvStatus        = v.findViewById(R.id.tvMyStatus);
                tvTime          = v.findViewById(R.id.tvMyTime);
                tvMessage       = v.findViewById(R.id.tvMyMessage);
                tvAdminReply    = v.findViewById(R.id.tvMyAdminReply);
                layoutAdminReply = v.findViewById(R.id.layoutMyAdminReply);
            }
        }
    }
}