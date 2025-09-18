package com.lacerna.konsi;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ClaimDisplayAdapter extends RecyclerView.Adapter<ClaimDisplayAdapter.ClaimViewHolder> {

    private List<Map<String, Object>> claimList;
    private FirebaseFirestore db;
    private SimpleDateFormat dateFormat;

    public ClaimDisplayAdapter(List<Map<String, Object>> claimList, FirebaseFirestore db) {
        this.claimList = claimList;
        this.db = db;
        this.dateFormat = new SimpleDateFormat("MMM dd, yyyy hh:mm a", Locale.getDefault());
    }

    @NonNull
    @Override
    public ClaimViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_claim_display, parent, false);
        return new ClaimViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ClaimViewHolder holder, int position) {
        Map<String, Object> claim = claimList.get(position);

        String residentId = (String) claim.get("residentId");
        String status = (String) claim.get("status");
        Timestamp claimTimestamp = (Timestamp) claim.get("claimDate");

        // Set status and date
        holder.textViewClaimStatus.setText("Status: " + (status != null ? status : "N/A"));
        if (claimTimestamp != null) {
            holder.textViewClaimDate.setText("Claimed on: " + dateFormat.format(claimTimestamp.toDate()));
        } else {
            holder.textViewClaimDate.setText("Claimed on: N/A");
        }

        // Fetch resident name from users collection
        if (residentId != null) {
            holder.textViewResidentName.setText("Resident: Loading..."); // Placeholder
            db.collection("users").document(residentId).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String residentName = documentSnapshot.getString("name"); // Assuming resident name is in "name" field
                            if (residentName != null && !residentName.isEmpty()) {
                                holder.textViewResidentName.setText("Resident: " + residentName);
                            } else {
                                holder.textViewResidentName.setText("Resident: Unknown Name (ID: " + residentId + ")");
                            }
                        } else {
                            holder.textViewResidentName.setText("Resident: Not Found (ID: " + residentId + ")");
                        }
                    })
                    .addOnFailureListener(e -> {
                        holder.textViewResidentName.setText("Resident: Error loading name (ID: " + residentId + ")");
                    });
        } else {
            holder.textViewResidentName.setText("Resident: N/A (No ID)");
        }
    }

    @Override
    public int getItemCount() {
        return claimList.size();
    }

    public static class ClaimViewHolder extends RecyclerView.ViewHolder {
        TextView textViewResidentName;
        TextView textViewClaimDate;
        TextView textViewClaimStatus;

        public ClaimViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewResidentName = itemView.findViewById(R.id.textViewClaimResidentName);
            textViewClaimDate = itemView.findViewById(R.id.textViewClaimDate);
            textViewClaimStatus = itemView.findViewById(R.id.textViewClaimStatus);
        }
    }
}