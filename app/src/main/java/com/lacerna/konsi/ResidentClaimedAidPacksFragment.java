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
import com.google.firebase.firestore.FieldPath; // <--- ADD THIS IMPORT
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class ResidentClaimedAidPacksFragment extends Fragment implements AidPackAdapter.OnItemClickListener {

    private static final String TAG = "ClaimedPacksFragment";

    private RecyclerView recyclerViewClaimedAidPacks;
    private AidPackAdapter aidPackAdapter;
    private List<AidPack> claimedAidPackList;
    private ProgressBar progressBar;
    private TextView textViewNoClaims;
    private TextView textViewTitle;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private FirebaseUser currentUser;

    public ResidentClaimedAidPacksFragment() {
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
        View view = inflater.inflate(R.layout.fragment_resident_claimed_aid_packs, container, false);

        textViewTitle = view.findViewById(R.id.textViewTitle);
        recyclerViewClaimedAidPacks = view.findViewById(R.id.recyclerViewClaimedAidPacks);
        progressBar = view.findViewById(R.id.progressBar);
        textViewNoClaims = view.findViewById(R.id.textViewNoClaims);

        recyclerViewClaimedAidPacks.setLayoutManager(new LinearLayoutManager(getContext()));
        claimedAidPackList = new ArrayList<>();
        aidPackAdapter = new AidPackAdapter(claimedAidPackList);
        aidPackAdapter.setOnItemClickListener(this);
        recyclerViewClaimedAidPacks.setAdapter(aidPackAdapter);
        Log.d(TAG, "onCreateView: UI components initialized.");

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "onViewCreated: Calling fetchClaimedAidPacks().");
        //fetchClaimedAidPacks();
    }

    private void fetchClaimedAidPacks() {
        progressBar.setVisibility(View.VISIBLE);
        textViewNoClaims.setVisibility(View.GONE);
        claimedAidPackList.clear(); // Clear the list before fetching new data

        if (currentUser == null) {
            Log.e(TAG, "fetchClaimedAidPacks: No user logged in. Cannot fetch claimed aid packs.");
            Toast.makeText(getContext(), "Please log in to view your claimed packs.", Toast.LENGTH_LONG).show();
            progressBar.setVisibility(View.GONE);
            aidPackAdapter.updateAidPacks(claimedAidPackList); // Update adapter with empty list
            textViewNoClaims.setVisibility(View.VISIBLE);
            return;
        }

        Log.d(TAG, "fetchClaimedAidPacks: User logged in: " + currentUser.getUid() + ". Fetching claims...");

        List<String> claimedAidPackIds = new ArrayList<>();

        // First, fetch all claim documents for the current user
        db.collection("claims")
                .whereEqualTo("residentId", currentUser.getUid())
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots.isEmpty()) {
                        Log.d(TAG, "No claims found for resident: " + currentUser.getUid());
                        progressBar.setVisibility(View.GONE);
                        aidPackAdapter.updateAidPacks(new ArrayList<>());
                        textViewNoClaims.setVisibility(View.VISIBLE);
                        return;
                    }

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        String aidPackId = document.getString("aidPackId");
                        if (aidPackId != null) {
                            claimedAidPackIds.add(aidPackId);
                            Log.d(TAG, "Found claimed aidPackId: " + aidPackId + " from claim " + document.getId());
                        }
                    }

                    // Now, fetch the actual AidPack details using the collected IDs
                    if (!claimedAidPackIds.isEmpty()) {
                        Log.d(TAG, "Fetching " + claimedAidPackIds.size() + " aid packs by IDs using FieldPath.documentId().");
                        db.collection("aidPacks")
                                // CHANGE THIS LINE:
                                .whereIn(FieldPath.documentId(), claimedAidPackIds) // <--- CORRECTED QUERY
                                .get()
                                .addOnSuccessListener(aidPackQuerySnapshots -> {
                                    if (aidPackQuerySnapshots.isEmpty()) {
                                        Log.d(TAG, "No aid packs found matching claimed IDs using FieldPath.documentId().");
                                        progressBar.setVisibility(View.GONE);
                                        aidPackAdapter.updateAidPacks(new ArrayList<>());
                                        textViewNoClaims.setVisibility(View.VISIBLE);
                                        return;
                                    }

                                    for (QueryDocumentSnapshot doc : aidPackQuerySnapshots) {
                                        AidPack aidPack = doc.toObject(AidPack.class);
                                        if (aidPack != null) {
                                            aidPack.setId(doc.getId()); // Set the document ID for the AidPack object
                                            claimedAidPackList.add(aidPack);
                                            Log.d(TAG, "Added claimed pack: " + aidPack.getAidTitle() + " (Doc ID: " + aidPack.getId() + ")");
                                        } else {
                                            Log.w(TAG, "Claimed aid pack doc " + doc.getId() + " converted to null.");
                                        }
                                    }
                                    aidPackAdapter.updateAidPacks(claimedAidPackList);
                                    progressBar.setVisibility(View.GONE);
                                    Log.d(TAG, "Displaying " + claimedAidPackList.size() + " claimed items.");

                                    if (claimedAidPackList.isEmpty()) {
                                        textViewNoClaims.setVisibility(View.VISIBLE);
                                    } else {
                                        textViewNoClaims.setVisibility(View.GONE);
                                    }

                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Error fetching claimed aid pack details: " + e.getMessage(), e);
                                    Toast.makeText(getContext(), "Error loading claimed pack details.", Toast.LENGTH_SHORT).show();
                                    progressBar.setVisibility(View.GONE);
                                    textViewNoClaims.setVisibility(View.VISIBLE);
                                });
                    } else {
                        Log.d(TAG, "No claimedAidPackIds to query aidPacks with.");
                        progressBar.setVisibility(View.GONE);
                        aidPackAdapter.updateAidPacks(new ArrayList<>());
                        textViewNoClaims.setVisibility(View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching claims: " + e.getMessage(), e);
                    Toast.makeText(getContext(), "Error loading your claims.", Toast.LENGTH_SHORT).show();
                    progressBar.setVisibility(View.GONE);
                    textViewNoClaims.setVisibility(View.VISIBLE);
                });
    }

    @Override
    public void onItemClick(AidPack aidPack) {
        if (getActivity() != null) {
            // Consider if you want to allow clicking into details for claimed items,
            // or maybe show a different view. For now, it opens the same details.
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
        Log.d(TAG, "onResume: Fragment is resuming. Re-fetching claimed aid packs.");
        fetchClaimedAidPacks();
    }
}