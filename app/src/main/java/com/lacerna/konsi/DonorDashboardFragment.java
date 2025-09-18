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
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class DonorDashboardFragment extends Fragment implements AidPackAdapter.OnItemClickListener {

    private RecyclerView recyclerView;
    private AidPackAdapter aidPackAdapter;
    private List<AidPack> aidPackList;
    private Button buttonAddDonation;
    private Button buttonViewClaimedPacks; // NEW: Declare the new button
    private ProgressBar progressBar;
    private TextView textViewNoAidPacks;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private static final String TAG = "DonorDashboard";

    public DonorDashboardFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        aidPackList = new ArrayList<>();
        aidPackAdapter = new AidPackAdapter(aidPackList);
        aidPackAdapter.setOnItemClickListener(this); // Set the click listener
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_donor_dashboard, container, false);

        recyclerView = view.findViewById(R.id.recyclerViewDonorAidPacks);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(aidPackAdapter);

        buttonAddDonation = view.findViewById(R.id.buttonAddDonation);
        buttonViewClaimedPacks = view.findViewById(R.id.buttonViewClaimedPacks); // NEW: Initialize the new button
        progressBar = view.findViewById(R.id.progressBarDonorDashboard);
        textViewNoAidPacks = view.findViewById(R.id.textViewDonorNoAidPacks);


        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        fetchMyDonatedAidPacks();

        buttonAddDonation.setOnClickListener(v -> {
            if (getActivity() != null) {
                getActivity().getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, new AddDonationFragment())
                        .addToBackStack(null)
                        .commit();
                if (getActivity() instanceof HomeActivity) {
                    ((HomeActivity) getActivity()).setTitle("Add New Donation");
                }
            }
        });

        // NEW: Set OnClickListener for the new button
        buttonViewClaimedPacks.setOnClickListener(v -> {
            if (getActivity() != null) {
                getActivity().getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, new DonorClaimedPacksFragment()) // Navigate to the new fragment
                        .addToBackStack(null)
                        .commit();
                if (getActivity() instanceof HomeActivity) {
                    ((HomeActivity) getActivity()).setTitle("Fully Claimed Packs"); // Set title for the new page
                }
            }
        });
    }

    private void fetchMyDonatedAidPacks() {
        progressBar.setVisibility(View.VISIBLE);
        textViewNoAidPacks.setVisibility(View.GONE);
        aidPackList.clear();

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            String currentDonorId = currentUser.getUid();
            db.collection("aidPacks")
                    .whereEqualTo("donorId", currentDonorId) // Filter by current donor's ID
                    .get() // Get all documents matching the query
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            List<AidPack> fetchedPacks = new ArrayList<>();
                            for (QueryDocumentSnapshot document : task.getResult()) {
                                // Convert each document to an AidPack object
                                AidPack aidPack = document.toObject(AidPack.class);
                                aidPack.setId(document.getId()); // Set the Firestore document ID

                                // Filter out fully claimed packs
                                if (aidPack.getClaimedPacks() < aidPack.getTotalPacks()) {
                                    fetchedPacks.add(aidPack);
                                }
                            }
                            // Update the adapter with the new list of aid packs
                            aidPackAdapter.updateAidPacks(fetchedPacks);
                            progressBar.setVisibility(View.GONE);


                            if (fetchedPacks.isEmpty()) {
                                textViewNoAidPacks.setVisibility(View.VISIBLE);
                                // Check if the donor has created packs but they are all claimed, or if they have created none
                                if (task.getResult().isEmpty()) {
                                    textViewNoAidPacks.setText("You haven't donated any aid packs yet.");
                                } else {
                                    textViewNoAidPacks.setText("All your donated aid packs have been claimed.");
                                }

                            }
                        } else {
                            Log.e(TAG, "Error getting donor aid packs: ", task.getException());
                            Toast.makeText(getContext(), "Error loading your aid packs.", Toast.LENGTH_SHORT).show();
                            progressBar.setVisibility(View.GONE);
                            textViewNoAidPacks.setVisibility(View.VISIBLE);
                            textViewNoAidPacks.setText("Error loading your aid packs.");
                        }
                    });
        } else {
            Toast.makeText(getContext(), "User not logged in.", Toast.LENGTH_SHORT).show();
            // Consider navigating to login if this happens when it shouldn't
        }
    }

    // --- AidPackAdapter.OnItemClickListener Implementation ---
    @Override
    public void onItemClick(AidPack aidPack) {
        if (getActivity() != null) {
            // Navigate to AidPackDetailsFragment, passing the aidPack object
            getActivity().getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, AidPackDetailsFragment.newInstance(aidPack))
                    .addToBackStack(null) // Allows going back
                    .commit();
            if (getActivity() instanceof HomeActivity) {
                ((HomeActivity) getActivity()).setTitle("Aid Pack Details");
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh data whenever the fragment becomes visible again
        Log.d(TAG, "onResume: Donor Dashboard is resuming. Re-fetching data.");
        fetchMyDonatedAidPacks();
    }
}