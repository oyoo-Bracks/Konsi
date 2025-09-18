package com.lacerna.konsi;

import android.net.Uri;
import android.os.Bundle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID; // For generating unique IDs for images

public class AddDonationFragment extends Fragment {

    private EditText editTextAidTitle;
    private Spinner spinnerAidType;
    private ImageView imageViewAidPackPhotoPreview;
    private Button buttonSelectPhoto;
    private EditText editTextQuantity;
    private Button buttonSubmitDonation;

    private Uri selectedImageUri;
    private ActivityResultLauncher<String> pickMediaLauncher;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseStorage storage;

    private static final String TAG = "AddDonationFragment";

    public AddDonationFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        pickMediaLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                selectedImageUri = uri;
                Glide.with(this)
                        .load(selectedImageUri)
                        .into(imageViewAidPackPhotoPreview);
            } else {
                Toast.makeText(getContext(), "No image selected.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add_donation, container, false);

        editTextAidTitle = view.findViewById(R.id.editTextAidTitle);
        spinnerAidType = view.findViewById(R.id.spinnerAidType);
        imageViewAidPackPhotoPreview = view.findViewById(R.id.imageViewAidPackPhotoPreview);
        buttonSelectPhoto = view.findViewById(R.id.buttonSelectPhoto);
        editTextQuantity = view.findViewById(R.id.editTextQuantity);
        buttonSubmitDonation = view.findViewById(R.id.buttonSubmitDonation);

        // Populate Spinner with array from strings.xml
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                getContext(),
                R.array.aid_types_array, // Your string array resource
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerAidType.setAdapter(adapter);

        buttonSelectPhoto.setOnClickListener(v -> pickMediaLauncher.launch("image/*"));

        // --- NEW: Set OnClickListener for Submit button ---
        buttonSubmitDonation.setOnClickListener(v -> submitDonation());
        // --- END NEW ---

        return view;
    }

    private void submitDonation() {
        // 1. Validate Form Inputs
        String aidTitle = editTextAidTitle.getText().toString().trim();
        String aidType = spinnerAidType.getSelectedItem().toString();
        String quantityStr = editTextQuantity.getText().toString().trim();

        if (aidTitle.isEmpty()) {
            editTextAidTitle.setError("Aid Title is required.");
            editTextAidTitle.requestFocus();
            return;
        }
        if (quantityStr.isEmpty()) {
            editTextQuantity.setError("Quantity is required.");
            editTextQuantity.requestFocus();
            return;
        }

        int totalPacks;
        try {
            totalPacks = Integer.parseInt(quantityStr);
            if (totalPacks <= 0) {
                editTextQuantity.setError("Quantity must be greater than 0.");
                editTextQuantity.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            editTextQuantity.setError("Invalid quantity.");
            editTextQuantity.requestFocus();
            return;
        }

        if (selectedImageUri == null) {
            Toast.makeText(getContext(), "Please select an image for the aid pack.", Toast.LENGTH_LONG).show();
            return;
        }

        // Get current user (donor) ID
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(getContext(), "You must be logged in to make a donation.", Toast.LENGTH_SHORT).show();
            // Navigate back to login or handle appropriately
            return;
        }
        String donorId = currentUser.getUid();


        // Disable button and show progress (optional, but good UX)
        buttonSubmitDonation.setEnabled(false);
        buttonSubmitDonation.setText("Submitting...");
        Toast.makeText(getContext(), "Uploading image...", Toast.LENGTH_SHORT).show();


        // 2. Upload Image to Firebase Storage
        String imageFileName = "aid_packs/" + UUID.randomUUID().toString() + ".jpg";
        StorageReference imageRef = storage.getReference().child(imageFileName);

        imageRef.putFile(selectedImageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    imageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        String imageUrl = uri.toString();
                        Log.d(TAG, "Image uploaded successfully: " + imageUrl);
                        Toast.makeText(getContext(), "Image uploaded. Saving details...", Toast.LENGTH_SHORT).show();

                        // 3. Save Aid Pack details to Firestore
                        Map<String, Object> aidPack = new HashMap<>();
                        aidPack.put("aidTitle", aidTitle);
                        aidPack.put("aidType", aidType);
                        aidPack.put("totalPacks", totalPacks);
                        aidPack.put("claimedPacks", 0); // Initially 0 claimed
                        aidPack.put("aidPackImageUrl", imageUrl); // Use the correct field name for your AidPack model
                        aidPack.put("donorId", donorId);
                        // Optional: add timestamp
                        aidPack.put("timestamp", com.google.firebase.firestore.FieldValue.serverTimestamp());


                        db.collection("aidPacks")
                                .add(aidPack)
                                .addOnSuccessListener(documentReference -> {
                                    Log.d(TAG, "Aid Pack added with ID: " + documentReference.getId());
                                    Toast.makeText(getContext(), "Donation submitted successfully!", Toast.LENGTH_LONG).show();

                                    // Navigate back to Donor Dashboard or clear form
                                    if (getActivity() != null) {
                                        getActivity().getSupportFragmentManager().popBackStack(); // Go back to previous fragment
                                        if (getActivity() instanceof HomeActivity) {
                                            ((HomeActivity) getActivity()).setTitle("Donor Dashboard");
                                        }
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Error adding aid pack", e);
                                    Toast.makeText(getContext(), "Error saving donation: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                    buttonSubmitDonation.setEnabled(true);
                                    buttonSubmitDonation.setText("Submit Donation");
                                });

                    }).addOnFailureListener(e -> {
                        Log.e(TAG, "Failed to get download URL", e);
                        Toast.makeText(getContext(), "Failed to get image URL: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        buttonSubmitDonation.setEnabled(true);
                        buttonSubmitDonation.setText("Submit Donation");
                    });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Image upload failed", e);
                    Toast.makeText(getContext(), "Image upload failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    buttonSubmitDonation.setEnabled(true);
                    buttonSubmitDonation.setText("Submit Donation");
                });
    }
}