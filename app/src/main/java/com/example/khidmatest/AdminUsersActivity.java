package com.example.khidmatest;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminUsersActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private String type;

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_list);

        Toolbar toolbar = findViewById(R.id.adminToolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> finish());

        db   = FirebaseFirestore.getInstance();
        type = getIntent().getStringExtra("type");

        TextView tvTitle = findViewById(R.id.tvListTitle);
        tvTitle.setText("workers".equals(type) ? "All Workers" : "All Customers");

        RecyclerView recycler = findViewById(R.id.recyclerAdmin);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        TextView tvEmpty = findViewById(R.id.tvEmpty);
        UserListAdapter adapter = new UserListAdapter(type, recycler, tvEmpty);
        recycler.setAdapter(adapter);

        loadUsers(adapter, recycler, tvEmpty);
    }

    private void loadUsers(UserListAdapter adapter, RecyclerView recycler, TextView tvEmpty) {
        db.collection(type).addSnapshotListener((snapshots, error) -> {
            if (snapshots == null) return;
            List<Map<String, Object>> list = new ArrayList<>();
            List<String> ids = new ArrayList<>();
            for (QueryDocumentSnapshot doc : snapshots) {
                list.add(doc.getData());
                ids.add(doc.getId());
            }
            adapter.setData(list, ids);
            boolean empty = list.isEmpty();
            tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
            recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        });
    }

    class UserListAdapter extends RecyclerView.Adapter<UserListAdapter.VH> {

        private final List<Map<String, Object>> data = new ArrayList<>();
        private final List<String> ids = new ArrayList<>();
        private final String collection;
        private final RecyclerView recyclerView;
        private final TextView tvEmpty;

        UserListAdapter(String collection, RecyclerView rv, TextView tvEmpty) {
            this.collection   = collection;
            this.recyclerView = rv;
            this.tvEmpty      = tvEmpty;
        }

        public void setData(List<Map<String, Object>> newData, List<String> newIds) {
            data.clear(); ids.clear();
            data.addAll(newData); ids.addAll(newIds);
            notifyDataSetChanged();
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_admin_user, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Map<String, Object> item = data.get(position);
            String docId = ids.get(position);

            // Name
            String name = getStr(item, "name");
            holder.tvName.setText(name.isEmpty() ? "Unknown" : name);

            // Email
            String email = getStr(item, "email");
            holder.tvEmail.setVisibility(email.isEmpty() ? View.GONE : View.VISIBLE);
            holder.tvEmail.setText(email.isEmpty() ? "" : "✉️ " + email);

            // Phone
            String phone = getStr(item, "phone");
            holder.tvPhone.setVisibility(phone.isEmpty() ? View.GONE : View.VISIBLE);
            holder.tvPhone.setText(phone.isEmpty() ? "" : "📞 " + phone);

            // Governorate
            String gov = getStr(item, "governorate");
            holder.tvGovernorate.setVisibility(gov.isEmpty() ? View.GONE : View.VISIBLE);
            holder.tvGovernorate.setText(gov.isEmpty() ? "" : "📍 " + gov);

            if ("workers".equals(collection)) {
                // Service + rate
                String service = getStr(item, "service");
                String rate    = getStr(item, "hourlyRate");
                holder.tvDetail.setVisibility(View.VISIBLE);
                holder.tvDetail.setText("🔧 " + (service.isEmpty() ? "N/A" : service)
                        + "   💵 $" + (rate.isEmpty() ? "0" : rate) + "/hr");

                // Rating
                String ratingVal   = getStr(item, "rating");
                String ratingCount = getStr(item, "ratingCount");
                if (!ratingVal.isEmpty() && !ratingCount.isEmpty()) {
                    try {
                        double r = Double.parseDouble(ratingVal);
                        long   c = Long.parseLong(ratingCount);
                        holder.tvRating.setVisibility(View.VISIBLE);
                        holder.tvRating.setText(String.format("⭐ %.1f / 5.0  (%d rating%s)", r, c, c == 1 ? "" : "s"));
                    } catch (NumberFormatException e) {
                        holder.tvRating.setVisibility(View.GONE);
                    }
                } else {
                    holder.tvRating.setVisibility(View.GONE);
                }

                // Description
                String desc = getStr(item, "description");
                holder.tvDescription.setVisibility(desc.isEmpty() ? View.GONE : View.VISIBLE);
                holder.tvDescription.setText(desc.isEmpty() ? "" : "\"" + desc + "\"");

            } else {
                // Customer — hide worker-only fields
                holder.tvDetail.setVisibility(View.GONE);
                holder.tvRating.setVisibility(View.GONE);
                holder.tvDescription.setVisibility(View.GONE);
            }

            String userId   = getStr(item, "userId");
            String targetId = userId.isEmpty() ? docId : userId;

            holder.btnWarn.setOnClickListener(v -> showWarnDialog(holder, name, targetId));
            holder.btnRemove.setOnClickListener(v -> showRemoveDialog(holder, name, docId, targetId));
        }

        private void showWarnDialog(VH holder, String name, String userId) {
            int dp = (int)(holder.itemView.getContext()
                    .getResources().getDisplayMetrics().density * 16);
            EditText editWarning = new EditText(holder.itemView.getContext());
            editWarning.setHint("Type your warning message...");
            editWarning.setPadding(dp, dp / 2, dp, dp / 2);
            LinearLayout layout = new LinearLayout(holder.itemView.getContext());
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(dp, dp / 2, dp, 0);
            layout.addView(editWarning);

            new AlertDialog.Builder(holder.itemView.getContext())
                    .setTitle("⚠️ Send Warning to " + name)
                    .setMessage("This will appear as a notification to the user.")
                    .setView(layout)
                    .setPositiveButton("Send Warning", (d, w) -> {
                        String msg = editWarning.getText().toString().trim();
                        if (msg.isEmpty()) {
                            Toast.makeText(holder.itemView.getContext(),
                                    "Warning cannot be empty", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        Map<String, Object> notif = new HashMap<>();
                        notif.put("userId",    userId);
                        notif.put("message",   "⚠️ Warning from Admin: " + msg);
                        notif.put("read",      false);
                        notif.put("timestamp", System.currentTimeMillis());
                        db.collection("notifications").add(notif)
                                .addOnSuccessListener(r -> Toast.makeText(
                                        holder.itemView.getContext(),
                                        "Warning sent to " + name,
                                        Toast.LENGTH_SHORT).show());
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }

        private void showRemoveDialog(VH holder, String name, String docId, String userId) {
            new AlertDialog.Builder(holder.itemView.getContext())
                    .setTitle("Remove User")
                    .setMessage("Remove \"" + name + "\" from the platform?\n\n"
                            + "All their jobs will also be deleted. This cannot be undone.")
                    .setPositiveButton("Remove", (d, w) -> {
                        db.collection(collection).document(docId).delete();
                        String jobField = "workers".equals(collection) ? "workerId" : "customerId";
                        db.collection("jobs")
                                .whereEqualTo(jobField, userId)
                                .get()
                                .addOnSuccessListener(query -> {
                                    for (QueryDocumentSnapshot doc : query) doc.getReference().delete();
                                    String result = name + " removed";
                                    if (query.size() > 0)
                                        result += " + " + query.size() + " job(s) deleted";
                                    Toast.makeText(holder.itemView.getContext(),
                                            result, Toast.LENGTH_SHORT).show();
                                });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }

        private String getStr(Map<String, Object> map, String key) {
            Object val = map.get(key);
            return val == null ? "" : String.valueOf(val);
        }

        @Override public int getItemCount() { return data.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvEmail, tvPhone, tvGovernorate, tvDetail, tvRating, tvDescription;
            Button btnWarn, btnRemove;

            VH(@NonNull View v) {
                super(v);
                tvName        = v.findViewById(R.id.tvUserName);
                tvEmail       = v.findViewById(R.id.tvUserEmail);
                tvPhone       = v.findViewById(R.id.tvUserPhone);
                tvGovernorate = v.findViewById(R.id.tvUserGovernorate);
                tvDetail      = v.findViewById(R.id.tvUserDetail);
                tvRating      = v.findViewById(R.id.tvUserRating);
                tvDescription = v.findViewById(R.id.tvUserDescription);
                btnWarn       = v.findViewById(R.id.btnWarnUser);
                btnRemove     = v.findViewById(R.id.btnRemoveUser);
            }
        }
    }
}