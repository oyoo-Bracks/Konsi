package com.lacerna.konsi;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ClaimedPacksAdapter extends RecyclerView.Adapter<ClaimedPacksAdapter.ClaimViewHolder> {

    private List<ClaimDetails> claimDetailsList;

    public ClaimedPacksAdapter(List<ClaimDetails> claimDetailsList) {
        this.claimDetailsList = claimDetailsList;
    }

    public void updateClaimedPacks(List<ClaimDetails> newClaimDetailsList) {
        this.claimDetailsList = newClaimDetailsList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ClaimViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_claimed_aid_pack_detail, parent, false);
        return new ClaimViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ClaimViewHolder holder, int position) {
        ClaimDetails currentClaim = claimDetailsList.get(position);

        holder.textViewClaimedPackTitle.setText("Aid Pack: " + currentClaim.getAidPackTitle());
        // REMOVED: holder.textViewClaimedBy.setText("Claimed by: " + currentClaim.getResidentName());
        // Assuming textViewClaimDate was already removed as per your previous request

        if (currentClaim.getClaimedQuantity() > 0) {
            holder.textViewClaimQuantity.setText("Quantity claimed: " + currentClaim.getClaimedQuantity());
            holder.textViewClaimQuantity.setVisibility(View.VISIBLE);
        } else {
            holder.textViewClaimQuantity.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return claimDetailsList.size();
    }

    public static class ClaimViewHolder extends RecyclerView.ViewHolder {
        TextView textViewClaimedPackTitle;
        // TextView textViewClaimedBy; // REMOVED
        // TextView textViewClaimDate; // Assuming this was already removed
        TextView textViewClaimQuantity;

        public ClaimViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewClaimedPackTitle = itemView.findViewById(R.id.textViewClaimedPackTitle);
            // textViewClaimedBy = itemView.findViewById(R.id.textViewClaimedBy); // REMOVED
            // textViewClaimDate = itemView.findViewById(R.id.textViewClaimDate); // Assuming this was already removed
            textViewClaimQuantity = itemView.findViewById(R.id.textViewClaimQuantity);
        }
    }
}