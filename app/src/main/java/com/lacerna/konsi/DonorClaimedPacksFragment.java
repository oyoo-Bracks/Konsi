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

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
// import com.google.firebase.Timestamp; // REMOVED if no other Timestamps are used in this class
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
// import com.google.firebase.firestore.FieldPath; // REMOVED as users collection is no longer queried
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
// import java.util.HashSet; // REMOVED as unique resident IDs are no longer gathered
import java.util.List;
import java.util.Map;
// import java.util.Set; // REMOVED

public class DonorClaimedPacksFragment extends Fragment {

    private static final String TAG = "DonorClaimedPacksFrag";

    private RecyclerView recyclerView;
    private ClaimedPacksAdapter adapter;
    private List<ClaimDetails> claimDetailsList;
    private ProgressBar progressBar;
    private TextView textViewNoClaimedPacks;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private FirebaseUser currentUser;

    public DonorClaimedPacksFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();
        claimDetailsList = new ArrayList<>();
        adapter = new ClaimedPacksAdapter(claimDetailsList);
        Log.d(TAG, "onCreate: Fragment created.");
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_donor_claimed_packs, container, false);

        recyclerView = view.findViewById(R.id.recyclerViewClaimedPacks);
        progressBar = view.findViewById(R.id.progressBarClaimedPacks);
        textViewNoClaimedPacks = view.findViewById(R.id.textViewNoClaimedPacks);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);
        Log.d(TAG, "onCreateView: UI components initialized.");

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "onViewCreated: Calling fetchFullyClaimedPacksAndClaimants().");
        fetchFullyClaimedPacksAndClaimants();
    }

    private void fetchFullyClaimedPacksAndClaimants() { // Keeping method name for now
        progressBar.setVisibility(View.VISIBLE);
        textViewNoClaimedPacks.setVisibility(View.GONE);
        claimDetailsList.clear(); // Clear existing data
        adapter.updateClaimedPacks(new ArrayList<>()); // Clear adapter display immediately

        if (currentUser == null) {
            Log.e(TAG, "fetchFullyClaimedPacksAndClaimants: No donor logged in.");
            Toast.makeText(getContext(), "Please log in to view claimed packs.", Toast.LENGTH_LONG).show();
            progressBar.setVisibility(View.GONE);
            textViewNoClaimedPacks.setText("Please log in to view claimed packs.");
            textViewNoClaimedPacks.setVisibility(View.VISIBLE);
            return;
        }

        String currentDonorId = currentUser.getUid();
        Log.d(TAG, "Fetching fully claimed packs for donor: " + currentDonorId);

        // 1. Fetch all aid packs created by the current donor
        db.collection("aidPacks")
                .whereEqualTo("donorId", currentDonorId)
                .get()
                .addOnSuccessListener(aidPacksSnapshot -> {
                    List<String> fullyClaimedAidPackIds = new ArrayList<>();
                    Map<String, AidPack> fullyClaimedAidPacksMap = new HashMap<>(); // Store actual AidPack objects

                    for (QueryDocumentSnapshot doc : aidPacksSnapshot) {
                        AidPack aidPack = doc.toObject(AidPack.class);
                        if (aidPack != null) {
                            aidPack.setId(doc.getId());
                            if (aidPack.getClaimedPacks() >= aidPack.getTotalPacks() && aidPack.getTotalPacks() > 0) {
                                fullyClaimedAidPackIds.add(aidPack.getId());
                                fullyClaimedAidPacksMap.put(aidPack.getId(), aidPack);
                                Log.d(TAG, "Found fully claimed aid pack: " + aidPack.getAidTitle() + " (ID: " + aidPack.getId() + ")");
                            } else {
                                Log.d(TAG, "Aid pack not fully claimed or totalPacks is 0: " + aidPack.getAidTitle() + " (ID: " + aidPack.getId() + "), Claimed: " + aidPack.getClaimedPacks() + ", Total: " + aidPack.getTotalPacks());
                            }
                        }
                    }

                    if (fullyClaimedAidPackIds.isEmpty()) {
                        Log.d(TAG, "No fully claimed aid packs found for this donor.");
                        progressBar.setVisibility(View.GONE);
                        textViewNoClaimedPacks.setText("No aid packs have been fully claimed yet.");
                        textViewNoClaimedPacks.setVisibility(View.VISIBLE);
                        adapter.updateClaimedPacks(new ArrayList<>()); // Clear adapter
                        return;
                    }

                    // 2. For each fully claimed aid pack, fetch its claims
                    List<Task<QuerySnapshot>> claimTasks = new ArrayList<>();
                    for (String aidPackId : fullyClaimedAidPackIds) {
                        claimTasks.add(db.collection("claims")
                                .whereEqualTo("aidPackId", aidPackId)
                                .get());
                        Log.d(TAG, "Initiating claims query for aidPackId: " + aidPackId);
                    }

                    // Wait for all claim fetching tasks to complete
                    Tasks.whenAllSuccess(claimTasks)
                            .addOnSuccessListener(results -> {
                                List<ClaimDetails> tempClaimDetails = new ArrayList<>();

                                Log.d(TAG, "Claims fetching tasks completed. Processing results.");
                                for (Object result : results) {
                                    QuerySnapshot claimSnapshot = (QuerySnapshot) result;
                                    Log.d(TAG, "Processing claim snapshot with " + claimSnapshot.size() + " documents.");
                                    for (QueryDocumentSnapshot claimDoc : claimSnapshot) {
                                        Log.d(TAG, "Processing claim document ID: " + claimDoc.getId() + ", Data: " + claimDoc.getData());
                                        String aidPackId = claimDoc.getString("aidPackId");
                                        // String residentId = claimDoc.getString("residentId"); // REMOVED
                                        Long claimedQuantityLong = claimDoc.getLong("claimedQuantity");
                                        // Timestamp claimTimestamp = claimDoc.getTimestamp("timestamp"); // REMOVED earlier

                                        int claimedQuantity = (claimedQuantityLong != null) ? claimedQuantityLong.intValue() : 0;

                                        Log.d(TAG, "Claim details extracted: aidPackId=" + aidPackId + ", claimedQuantity=" + claimedQuantity);


                                        if (aidPackId != null) { // Condition simplified
                                            AidPack associatedAidPack = fullyClaimedAidPacksMap.get(aidPackId);
                                            if (associatedAidPack != null) {
                                                ClaimDetails cd = new ClaimDetails(
                                                        aidPackId,
                                                        associatedAidPack.getAidTitle(),
                                                        claimedQuantity // Only pass relevant data
                                                );
                                                tempClaimDetails.add(cd);
                                            }
                                        } else {
                                            Log.w(TAG, "Skipping claim document due to missing aidPackId: " + claimDoc.getId());
                                        }
                                    }
                                }
                                Log.d(TAG, "Finished processing all claim snapshots. Total tempClaimDetails size: " + tempClaimDetails.size());

                                // No more resident ID fetching or name mapping needed!

                                claimDetailsList.addAll(tempClaimDetails);
                                adapter.updateClaimedPacks(claimDetailsList);
                                progressBar.setVisibility(View.GONE);

                                if (claimDetailsList.isEmpty()) {
                                    textViewNoClaimedPacks.setText("No claims recorded for your fully claimed aid packs.");
                                    textViewNoClaimedPacks.setVisibility(View.VISIBLE);
                                } else {
                                    textViewNoClaimedPacks.setVisibility(View.GONE);
                                }
                                Log.d(TAG, "Successfully fetched and displayed " + claimDetailsList.size() + " claim details.");

                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Error fetching claims for fully claimed packs: " + e.getMessage(), e);
                                Toast.makeText(getContext(), "Error loading claims.", Toast.LENGTH_SHORT).show();
                                progressBar.setVisibility(View.GONE);
                                textViewNoClaimedPacks.setText("Error loading claims.");
                                textViewNoClaimedPacks.setVisibility(View.VISIBLE);
                            });

                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching donor's aid packs: " + e.getMessage(), e);
                    Toast.makeText(getContext(), "Error loading aid packs.", Toast.LENGTH_SHORT).show();
                    progressBar.setVisibility(View.GONE);
                    textViewNoClaimedPacks.setText("Error loading aid packs.");
                    textViewNoClaimedPacks.setVisibility(View.VISIBLE);
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume: Fragment is resuming. Re-fetching data.");
        fetchFullyClaimedPacksAndClaimants();
    }
}