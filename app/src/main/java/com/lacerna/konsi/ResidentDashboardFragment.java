package com.lacerna.konsi;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class ResidentDashboardFragment extends Fragment implements AidPackAdapter.OnItemClickListener {

    private static final String TAG = "ResidentDashboardFrag";

    private RecyclerView recyclerViewAidPacks;
    private AidPackAdapter aidPackAdapter;
    private List<AidPack> aidPackList;
    private ProgressBar progressBar;
    private TextView textViewNoAidPacks;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private FirebaseUser currentUser;

    public ResidentDashboardFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();
        Log.d(TAG, "onCreate: Fragment created. Current user: " + (currentUser != null ? currentUser.getUid() : "null"));
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_resident_dashboard, container, false);

        recyclerViewAidPacks = view.findViewById(R.id.recyclerViewAidPacks);
        progressBar = view.findViewById(R.id.progressBar);
        textViewNoAidPacks = view.findViewById(R.id.textViewNoAidPacks);

        recyclerViewAidPacks.setLayoutManager(new LinearLayoutManager(getContext()));
        aidPackList = new ArrayList<>();
        aidPackAdapter = new AidPackAdapter(aidPackList);
        aidPackAdapter.setOnItemClickListener(this);
        recyclerViewAidPacks.setAdapter(aidPackAdapter);
        Log.d(TAG, "onCreateView: UI components initialized.");

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Log.d(TAG, "onViewCreated: Calling fetchAidPacks()."); // You can keep this log for clarity

    }

    private void fetchAidPacks() {
        progressBar.setVisibility(View.VISIBLE);
        textViewNoAidPacks.setVisibility(View.GONE);
        Log.d(TAG, "fetchAidPacks: aidPackList cleared. Size: " + aidPackList.size()); // This log will now always show 0


        if (currentUser == null) {
            Log.e(TAG, "fetchAidPacks: No user logged in. Cannot fetch aid packs.");
            Toast.makeText(getContext(), "Please log in to view available packs.", Toast.LENGTH_LONG).show();
            progressBar.setVisibility(View.GONE);
            textViewNoAidPacks.setText("Please log in to view available packs.");
            textViewNoAidPacks.setVisibility(View.VISIBLE);
            return;
        }

        aidPackList.clear(); // Clear the list before fetching new data

        // First, fetch all claims by the current user
        db.collection("claims")
                .whereEqualTo("residentId", currentUser.getUid())
                .get()
                .addOnSuccessListener(claimedPacksSnapshot -> {
                    List<String> claimedAidPackIds = new ArrayList<>();
                    for (QueryDocumentSnapshot document : claimedPacksSnapshot) {
                        String aidPackId = document.getString("aidPackId");
                        if (aidPackId != null) {
                            claimedAidPackIds.add(aidPackId);
                            Log.d(TAG, "Claimed Aid Pack ID: " + aidPackId);
                        }
                    }
                    Log.d(TAG, "Fetched " + claimedAidPackIds.size() + " claimed packs by current user.");

                    // Now, fetch all available aid packs that have totalPacks > 0
                    db.collection("aidPacks")
                            .whereGreaterThan("totalPacks", 0)
                            .get()
                            .addOnSuccessListener(aidPacksSnapshot -> {
                                List<AidPack> filteredAidPacks = new ArrayList<>();
                                Log.d(TAG, "Total aid packs from Firestore query: " + aidPacksSnapshot.size());

                                if (!aidPacksSnapshot.isEmpty()) {
                                    for (QueryDocumentSnapshot doc : aidPacksSnapshot) {
                                        AidPack aidPack = doc.toObject(AidPack.class);
                                        if (aidPack != null) {
                                            aidPack.setId(doc.getId());

                                            boolean isClaimedByUser = claimedAidPackIds.contains(aidPack.getId());
                                            int availableQuantity = aidPack.getTotalPacks() - aidPack.getClaimedPacks();

                                            if (!isClaimedByUser && availableQuantity > 0) {
                                                filteredAidPacks.add(aidPack);
                                                Log.d(TAG, "Added to filteredAidPacks: ID: " + aidPack.getId() + ", Title: " + aidPack.getAidTitle());
                                            } else {
                                                String reason = "";
                                                if (isClaimedByUser) reason = "Claimed by current user";
                                                else if (availableQuantity <= 0) reason = "No packs available";
                                                Log.d(TAG, "FILTERED OUT: " + aidPack.getAidTitle() + " (Reason: " + reason + ")");
                                            }
                                        }
                                    }
                                }
                                Log.d(TAG, "filteredAidPacks size before adding to aidPackList: " + filteredAidPacks.size());
                                for (AidPack pack : filteredAidPacks) {
                                    Log.d(TAG, "Final filtered pack ID: " + pack.getId() + ", Title: " + pack.getAidTitle());
                                }


                                aidPackList.addAll(filteredAidPacks);
                                Log.d(TAG, "aidPackList size AFTER adding filteredAidPacks: " + aidPackList.size());
                                aidPackAdapter.updateAidPacks(aidPackList);
                                progressBar.setVisibility(View.GONE);

                                if (aidPackList.isEmpty()) {
                                    textViewNoAidPacks.setText("No available aid packs yet.");
                                    textViewNoAidPacks.setVisibility(View.VISIBLE);
                                    Log.d(TAG, "Dashboard updated. Displaying 0 items. Showing 'No available aid packs yet'.");
                                } else {
                                    textViewNoAidPacks.setVisibility(View.GONE);
                                    Log.d(TAG, "Dashboard updated. Displaying " + aidPackList.size() + " items.");
                                }

                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Error fetching aid packs: " + e.getMessage(), e);
                                Toast.makeText(getContext(), "Error loading aid packs.", Toast.LENGTH_SHORT).show();
                                progressBar.setVisibility(View.GONE);
                                textViewNoAidPacks.setText("Error loading aid packs.");
                                textViewNoAidPacks.setVisibility(View.VISIBLE);
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching claimed packs for filtering: " + e.getMessage(), e);
                    Toast.makeText(getContext(), "Error preparing dashboard. Please try again.", Toast.LENGTH_SHORT).show();
                    progressBar.setVisibility(View.GONE);
                    textViewNoAidPacks.setText("Error loading dashboard.");
                    textViewNoAidPacks.setVisibility(View.VISIBLE);
                });
    }

    @Override
    public void onItemClick(AidPack aidPack) {
        if (getActivity() != null) {
            AidPackDetailsFragment detailsFragment = AidPackDetailsFragment.newInstance(aidPack);
            getActivity().getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, detailsFragment)
                    .addToBackStack(null)
                    .commit();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume: Fragment is resuming. Re-fetching aid packs.");
        fetchAidPacks(); // <--- KEEP THIS CALL
    }
}