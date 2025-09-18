package com.lacerna.konsi;

import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class AidPackDetailsFragment extends Fragment {

    private static final String ARG_AID_PACK = "aidPack";
    private static final String TAG = "AidPackDetailsFragment";

    private AidPack aidPack;

    private ImageView imageViewDetailAidPackPhoto;
    private TextView textViewDetailAidTitle;
    private TextView textViewDetailAidType;
    private TextView textViewDetailQuantityAvailable;
    private TextView textViewDetailDonor;
    private Button buttonDetailAction;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String currentUserRole;
    private String currentUserId;

    public AidPackDetailsFragment() {
        // Required empty public constructor
    }

    public static AidPackDetailsFragment newInstance(AidPack aidPack) {
        AidPackDetailsFragment fragment = new AidPackDetailsFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_AID_PACK, aidPack);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            aidPack = (AidPack) getArguments().getSerializable(ARG_AID_PACK);
        }
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_aid_pack_details, container, false);

        imageViewDetailAidPackPhoto = view.findViewById(R.id.imageViewDetailAidPackPhoto);
        textViewDetailAidTitle = view.findViewById(R.id.textViewDetailAidTitle);
        textViewDetailAidType = view.findViewById(R.id.textViewDetailAidType);
        textViewDetailQuantityAvailable = view.findViewById(R.id.textViewDetailQuantityAvailable);
        textViewDetailDonor = view.findViewById(R.id.textViewDetailDonor);
        buttonDetailAction = view.findViewById(R.id.buttonDetailAction);

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (aidPack != null) {
            // Load image using Glide
            if (aidPack.getAidPackImageUrl() != null && !aidPack.getAidPackImageUrl().isEmpty()) {
                Glide.with(this)
                        .load(aidPack.getAidPackImageUrl())
                        .placeholder(R.drawable.ic_placeholder_aid_pack)
                        .error(R.drawable.ic_placeholder_aid_pack)
                        .into(imageViewDetailAidPackPhoto);
            } else {
                imageViewDetailAidPackPhoto.setImageResource(R.drawable.ic_placeholder_aid_pack);
            }

            textViewDetailAidTitle.setText(aidPack.getAidTitle());
            textViewDetailAidType.setText("Type: " + aidPack.getAidType());
            String availableText = "Available: " + (aidPack.getTotalPacks() - aidPack.getClaimedPacks()) + " of " + aidPack.getTotalPacks() + " Packs";
            textViewDetailQuantityAvailable.setText(availableText);

            // Fetch Donor's Name
            fetchDonorName(aidPack.getDonorId());

            // Determine user role and show/hide/configure action button
            FirebaseUser currentUser = mAuth.getCurrentUser();
            if (currentUser != null) {
                currentUserId = currentUser.getUid();
                db.collection("users").document(currentUserId).get()
                        .addOnSuccessListener(documentSnapshot -> {
                            if (documentSnapshot.exists()) {
                                currentUserRole = documentSnapshot.getString("role"); // Assuming "role" field exists
                                if ("resident".equalsIgnoreCase(currentUserRole)) {
                                    buttonDetailAction.setVisibility(View.VISIBLE);
                                    // --- NEW LOGIC: Check if already claimed by this user or if packs are exhausted ---
                                    db.collection("claims")
                                            // The uniqueClaimId for the specific claim needs to match exactly how it's saved.
                                            // Ensure this is consistent with claimAidPack() where uniqueClaimId is aidPack.getId() + "_" + currentUserId
                                            .document(aidPack.getId() + "_" + currentUserId) // Direct document check for uniqueness
                                            .get()
                                            .addOnSuccessListener(claimDocSnapshot -> {
                                                if (claimDocSnapshot.exists()) { // If the document exists, it means it's already claimed by this user
                                                    // User has already claimed this pack
                                                    buttonDetailAction.setText("ALREADY CLAIMED");
                                                    buttonDetailAction.setEnabled(false);
                                                    buttonDetailAction.setBackgroundTintList(getContext().getColorStateList(android.R.color.darker_gray));
                                                } else if (aidPack.getTotalPacks() - aidPack.getClaimedPacks() <= 0) {
                                                    // No packs left to claim
                                                    buttonDetailAction.setText("ALL PACKS CLAIMED");
                                                    buttonDetailAction.setEnabled(false);
                                                    buttonDetailAction.setBackgroundTintList(getContext().getColorStateList(android.R.color.darker_gray));
                                                } else {
                                                    // Packs available and not yet claimed by this user
                                                    buttonDetailAction.setText("CLAIM AID PACK");
                                                    buttonDetailAction.setEnabled(true);
                                                    buttonDetailAction.setBackgroundTintList(getContext().getColorStateList(R.color.colorPrimary));
                                                    setupClaimButton(); // Only set up listener if callable
                                                }
                                            })
                                            .addOnFailureListener(e -> {
                                                Log.e(TAG, "Error checking existing claims: " + e.getMessage());
                                                Toast.makeText(getContext(), "Error checking claim status. Please try again.", Toast.LENGTH_LONG).show();
                                                buttonDetailAction.setVisibility(View.GONE); // Hide button on error
                                            });
                                    // --- END NEW LOGIC ---

                                } else if ("donor".equalsIgnoreCase(currentUserRole)) {
                                    if (aidPack.getDonorId().equals(currentUserId)) {
                                        buttonDetailAction.setVisibility(View.VISIBLE);
                                        buttonDetailAction.setText("VIEW CLAIMS");
                                        buttonDetailAction.setBackgroundTintList(getContext().getColorStateList(R.color.colorAccent));
                                        setupDonorActionButton();
                                    } else {
                                        buttonDetailAction.setVisibility(View.GONE);
                                    }
                                } else {
                                    buttonDetailAction.setVisibility(View.GONE);
                                }
                            } else {
                                Log.w(TAG, "User document not found for ID: " + currentUserId);
                                buttonDetailAction.setVisibility(View.GONE);
                            }
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error fetching user role: " + e.getMessage());
                            buttonDetailAction.setVisibility(View.GONE);
                        });
            } else {
                Log.d(TAG, "No user logged in, hiding action button.");
                buttonDetailAction.setVisibility(View.GONE);
            }

        } else {
            Toast.makeText(getContext(), "Aid Pack details not found.", Toast.LENGTH_SHORT).show();
            if (getActivity() != null) {
                getActivity().getSupportFragmentManager().popBackStack();
            }
        }
    }

    private void fetchDonorName(String donorId) {
        db.collection("users").document(donorId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        // *** CHANGE THIS LINE: Use "organizationName" for donors ***
                        String donorName = documentSnapshot.getString("organizationName");

                        // You could also add a fallback for "fullName" if you expect
                        // some donors to be individuals with a name instead of an organization.
                        // For example:
                        // if (donorName == null || donorName.isEmpty()) {
                        //     donorName = documentSnapshot.getString("fullName");
                        // }

                        if (donorName != null && !donorName.isEmpty()) { // Also check if it's not empty
                            textViewDetailDonor.setText("Donated by: " + donorName);
                        } else {
                            textViewDetailDonor.setText("Donated by: Unknown Donor");
                        }
                    } else {
                        textViewDetailDonor.setText("Donated by: Donor Not Found");
                    }
                })
                .addOnFailureListener(e -> {
                    textViewDetailDonor.setText("Donated by: Error loading donor info");
                    Log.e(TAG, "Error fetching donor info: " + e.getMessage());
                });
    }

    private void setupClaimButton() {
        buttonDetailAction.setOnClickListener(v -> {
            // This check is a final failsafe, but the UI state should largely prevent
            // reaching here if conditions aren't met.
            if (aidPack.getTotalPacks() - aidPack.getClaimedPacks() > 0) {
                buttonDetailAction.setEnabled(false);
                buttonDetailAction.setText("CLAIMING...");
                claimAidPack();
            } else {
                Toast.makeText(getContext(), "All packs of this aid have been claimed!", Toast.LENGTH_SHORT).show();
                buttonDetailAction.setEnabled(false);
                buttonDetailAction.setText("ALL PACKS CLAIMED");
            }
        });
    }

    private void setupDonorActionButton() {
        buttonDetailAction.setOnClickListener(v -> {
            if (getActivity() != null && aidPack != null && aidPack.getId() != null) {
                DonorSpecificAidPackClaimsFragment claimsFragment =
                        DonorSpecificAidPackClaimsFragment.newInstance(aidPack.getId(), aidPack.getAidTitle());

                getActivity().getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, claimsFragment) // Replace with your main fragment container ID
                        .addToBackStack(null) // Allows going back to AidPackDetailsFragment
                        .commit();
            } else {
                Toast.makeText(getContext(), "Error: Cannot view claims for this aid pack.", Toast.LENGTH_SHORT).show();
            }
        });
    }



    private void claimAidPack() {
        if (aidPack == null || currentUserId == null) {
            Toast.makeText(getContext(), "Error: Aid Pack details or User ID missing for claiming.", Toast.LENGTH_SHORT).show();
            buttonDetailAction.setEnabled(true);
            buttonDetailAction.setText("CLAIM AID PACK");
            return;
        }

        DocumentReference aidPackRef = db.collection("aidPacks").document(aidPack.getId());

        // Use a Firestore Transaction for atomic updates and robust checks
        db.runTransaction(transaction -> {
            // 1. Get the current state of the aid pack
            DocumentSnapshot aidPackSnapshot = transaction.get(aidPackRef);
            AidPack currentAidPackState = aidPackSnapshot.toObject(AidPack.class);

            if (currentAidPackState == null) {
                throw new FirebaseFirestoreException("Aid pack not found!",
                        FirebaseFirestoreException.Code.ABORTED);
            }

            // Create a unique document ID for each user's claim on a specific aid pack
            // Format: aidPackId_residentId
            String uniqueClaimId = aidPack.getId() + "_" + currentUserId;
            DocumentReference specificClaimRef = db.collection("claims").document(uniqueClaimId);
            DocumentSnapshot existingClaimSnapshot = transaction.get(specificClaimRef);

            if (existingClaimSnapshot.exists()) {
                throw new FirebaseFirestoreException("You have already claimed this aid pack!",
                        FirebaseFirestoreException.Code.ABORTED);
            }


            int availablePacks = currentAidPackState.getTotalPacks() - currentAidPackState.getClaimedPacks();

            if (availablePacks > 0) {
                // Increment claimedPacks count
                transaction.update(aidPackRef, "claimedPacks", FieldValue.increment(1));

                // Record the claim in a separate "claims" collection
                Map<String, Object> claimData = new HashMap<>();
                claimData.put("aidPackId", aidPack.getId());
                claimData.put("residentId", currentUserId);
                claimData.put("donorId", aidPack.getDonorId());
                claimData.put("claimDate", FieldValue.serverTimestamp());
                claimData.put("aidTitle", aidPack.getAidTitle());
                claimData.put("aidType", aidPack.getAidType());
                claimData.put("status", "pending_pickup"); // Add a status for future tracking

                // Set the claim using the unique ID
                transaction.set(specificClaimRef, claimData);

                return null; // Transaction successful
            } else {
                throw new FirebaseFirestoreException("No packs available to claim!",
                        FirebaseFirestoreException.Code.ABORTED);
            }
        }).addOnSuccessListener(aVoid -> {
            Log.d(TAG, "Transaction successful! Aid pack claimed and record created.");
            Toast.makeText(getContext(), "Aid Pack Claimed Successfully!", Toast.LENGTH_SHORT).show();

            // Update local UI based on successful claim
            aidPack.setClaimedPacks(aidPack.getClaimedPacks() + 1);
            String availableText = "Available: " + (aidPack.getTotalPacks() - aidPack.getClaimedPacks()) + " of " + aidPack.getTotalPacks() + " Packs";
            textViewDetailQuantityAvailable.setText(availableText);

            // Re-evaluate button state
            if (aidPack.getTotalPacks() - aidPack.getClaimedPacks() <= 0) {
                buttonDetailAction.setEnabled(false);
                buttonDetailAction.setText("ALL PACKS CLAIMED");
                buttonDetailAction.setBackgroundTintList(getContext().getColorStateList(android.R.color.darker_gray));
            } else {
                buttonDetailAction.setEnabled(false); // User has claimed THIS pack, so disable it
                buttonDetailAction.setText("ALREADY CLAIMED");
                buttonDetailAction.setBackgroundTintList(getContext().getColorStateList(android.R.color.darker_gray));
            }
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Transaction failed: " + e.getMessage());
            if (e instanceof FirebaseFirestoreException && ((FirebaseFirestoreException) e).getCode() == FirebaseFirestoreException.Code.ABORTED) {
                Toast.makeText(getContext(), e.getMessage(), Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(getContext(), "Failed to claim aid pack: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
            buttonDetailAction.setEnabled(true);
            buttonDetailAction.setText("CLAIM AID PACK");
            buttonDetailAction.setBackgroundTintList(getContext().getColorStateList(R.color.colorPrimary));
        });
    }
}