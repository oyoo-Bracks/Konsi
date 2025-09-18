package com.lacerna.konsi;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;

import java.util.ArrayList; // <--- Make sure this is imported
import java.util.List;

public class AidPackAdapter extends RecyclerView.Adapter<AidPackAdapter.ViewHolder> {

    // --- CRITICAL CHANGE: Initialize adapter's internal list as a NEW ArrayList instance
    private List<AidPack> aidPackList = new ArrayList<>(); // <--- MODIFIED: Private list for adapter's data

    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(AidPack aidPack);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    // Constructor: Now takes the initial list data and COPIES it into its own internal list
    public AidPackAdapter(List<AidPack> initialAidPackList) { // Parameter name changed for clarity
        // <--- MODIFIED: Copy the initial list data into the adapter's own list
        if (initialAidPackList != null) {
            this.aidPackList.addAll(initialAidPackList); // Add all elements to the adapter's NEW ArrayList
        }
    }

    // This method now clears the adapter's internal list and adds the NEW data provided by the fragment
    public void updateAidPacks(List<AidPack> newAidPackList) {
        this.aidPackList.clear(); // Clears the adapter's *own* list
        if (newAidPackList != null) {
            this.aidPackList.addAll(newAidPackList); // Adds data from the fragment's (new) list
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_aid_pack, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AidPack aidPack = aidPackList.get(position); // Access the adapter's internal list

        holder.textViewAidTitle.setText(aidPack.getAidTitle());
        holder.textViewAidType.setText(aidPack.getAidType());

        int availablePacks = aidPack.getTotalPacks() - aidPack.getClaimedPacks();
        String quantityText = "Available: " + availablePacks + " of " + aidPack.getTotalPacks() + " Packs";
        holder.textViewQuantity.setText(quantityText);

        // Reset all styling to default in case a view is recycled
        holder.itemView.setAlpha(1.0f);
        holder.itemView.setBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), android.R.color.white));
        holder.textViewAidTitle.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), android.R.color.black));
        holder.textViewAidType.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), android.R.color.darker_gray));
        holder.textViewQuantity.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), android.R.color.black));

        if (aidPack.getAidPackImageUrl() != null && !aidPack.getAidPackImageUrl().isEmpty()) {
            Glide.with(holder.imageViewAidPackPhoto.getContext())
                    .load(aidPack.getAidPackImageUrl())
                    .placeholder(R.drawable.ic_image_placeholder)
                    .error(R.drawable.ic_image_placeholder)
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .into(holder.imageViewAidPackPhoto);
        } else {
            holder.imageViewAidPackPhoto.setImageResource(R.drawable.ic_image_placeholder);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(aidPack);
            }
        });
    }

    @Override
    public int getItemCount() {
        return aidPackList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textViewAidTitle;
        TextView textViewAidType;
        TextView textViewQuantity;
        ImageView imageViewAidPackPhoto;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewAidTitle = itemView.findViewById(R.id.textViewAidTitle);
            textViewAidType = itemView.findViewById(R.id.textViewAidType);
            textViewQuantity = itemView.findViewById(R.id.textViewProgressRatio);
            imageViewAidPackPhoto = itemView.findViewById(R.id.imageViewAidPhoto);
        }
    }
}