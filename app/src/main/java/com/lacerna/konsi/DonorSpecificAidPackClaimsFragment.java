package com.lacerna.konsi;

import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class DonorSpecificAidPackClaimsFragment extends Fragment {

    private static final String ARG_AID_PACK_ID = "aidPackId";
    private static final String ARG_AID_PACK_TITLE = "aidPackTitle"; // Optional, for display
    private static final String TAG = "DonorClaimsFragment";

    private String aidPackId;
    private String aidPackTitle;

    private RecyclerView recyclerViewClaims;
    private ProgressBar progressBar;
    private TextView textViewNoClaims;
    private TextView textViewAidPackTitleHeader;

    private FirebaseFirestore db;
    private ClaimDisplayAdapter adapter;
    private List<Map<String, Object>> claimList; // Using Map for direct claim data, can be changed to a custom Claim POJO

    public DonorSpecificAidPackClaimsFragment() {
        // Required empty public constructor
    }

    public static DonorSpecificAidPackClaimsFragment newInstance(String aidPackId, String aidPackTitle) {
        DonorSpecificAidPackClaimsFragment fragment = new DonorSpecificAidPackClaimsFragment();
        Bundle args = new Bundle();
        args.putString(ARG_AID_PACK_ID, aidPackId);
        args.putString(ARG_AID_PACK_TITLE, aidPackTitle);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            aidPackId = getArguments().getString(ARG_AID_PACK_ID);
            aidPackTitle = getArguments().getString(ARG_AID_PACK_TITLE);
        }
        db = FirebaseFirestore.getInstance();
        Log.d(TAG, "onCreate: Fragment created for Aid Pack ID: " + aidPackId);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_donor_specific_aid_pack_claims, container, false);

        recyclerViewClaims = view.findViewById(R.id.recyclerViewDonorAidPackClaims);
        progressBar = view.findViewById(R.id.progressBarDonorClaims);
        textViewNoClaims = view.findViewById(R.id.textViewDonorNoClaims);
        textViewAidPackTitleHeader = view.findViewById(R.id.textViewDonorAidPackTitleHeader); // New TextView for title

        recyclerViewClaims.setLayoutManager(new LinearLayoutManager(getContext()));
        claimList = new ArrayList<>();
        adapter = new ClaimDisplayAdapter(claimList, db); // Pass db to adapter for fetching resident names
        recyclerViewClaims.setAdapter(adapter);

        Log.d(TAG, "onCreateView: UI components initialized.");
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (aidPackTitle != null) {
            textViewAidPackTitleHeader.setText("Claims for: " + aidPackTitle);
        } else {
            textViewAidPackTitleHeader.setText("Claims");
        }

        if (aidPackId != null && !aidPackId.isEmpty()) {
            Log.d(TAG, "onViewCreated: Fetching claims for aidPackId: " + aidPackId);
            fetchClaimsForAidPack(aidPackId);
        } else {
            Log.e(TAG, "onViewCreated: Aid Pack ID is null or empty. Cannot fetch claims.");
            Toast.makeText(getContext(), "Error: Aid Pack ID missing.", Toast.LENGTH_SHORT).show();
            progressBar.setVisibility(View.GONE);
            textViewNoClaims.setText("Error: Aid Pack ID missing.");
            textViewNoClaims.setVisibility(View.VISIBLE);
        }
    }

    private void fetchClaimsForAidPack(String id) {
        progressBar.setVisibility(View.VISIBLE);
        textViewNoClaims.setVisibility(View.GONE);
        claimList.clear(); // Clear existing data

        db.collection("claims")
                .whereEqualTo("aidPackId", id) // Query claims by the specific aidPackId
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    progressBar.setVisibility(View.GONE);
                    if (queryDocumentSnapshots.isEmpty()) {
                        Log.d(TAG, "No claims found for aidPackId: " + id);
                        textViewNoClaims.setText("No claims for this aid pack yet.");
                        textViewNoClaims.setVisibility(View.VISIBLE);
                    } else {
                        Log.d(TAG, "Found " + queryDocumentSnapshots.size() + " claims for aidPackId: " + id);
                        for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                            Map<String, Object> claimData = document.getData();
                            claimList.add(claimData);
                        }
                        adapter.notifyDataSetChanged(); // Notify adapter to update RecyclerView
                        textViewNoClaims.setVisibility(View.GONE);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching claims for aidPackId " + id + ": " + e.getMessage(), e);
                    Toast.makeText(getContext(), "Error loading claims: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    progressBar.setVisibility(View.GONE);
                    textViewNoClaims.setText("Error loading claims.");
                    textViewNoClaims.setVisibility(View.VISIBLE);
                });
    }
}