package com.lacerna.konsi; // Ensure this matches your package name

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide; // For image loading
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.UUID; // For generating unique file names for uploaded images

public class ProfileFragment extends Fragment {

    private ImageView imageViewProfilePic;
    private TextView textViewDisplayName, textViewDisplayEmail;
    private Button buttonChangeProfilePic;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private StorageReference storageReference;

    // ActivityResultLauncher for picking an image from gallery
    private ActivityResultLauncher<Intent> pickImageLauncher;
    // ActivityResultLauncher for requesting permissions
    private ActivityResultLauncher<String> requestPermissionLauncher;


    public ProfileFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Initialize Firebase instances
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        storageReference = storage.getReference();

        // Initialize the ActivityResultLauncher for picking images
        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Uri imageUri = result.getData().getData();
                        if (imageUri != null) {
                            uploadImageToFirebaseStorage(imageUri);
                        } else {
                            Toast.makeText(getContext(), "Could not get image URI.", Toast.LENGTH_SHORT).show();
                        }
                    }
                });

        // Initialize the ActivityResultLauncher for requesting permissions
        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        // Permission granted, proceed to pick image
                        openImageChooser();
                    } else {
                        Toast.makeText(getContext(), "Permission denied. Cannot pick image.", Toast.LENGTH_LONG).show();
                    }
                });
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Initialize UI elements
        imageViewProfilePic = view.findViewById(R.id.imageViewProfilePic);
        textViewDisplayName = view.findViewById(R.id.textViewDisplayName);
        textViewDisplayEmail = view.findViewById(R.id.textViewDisplayEmail);
        buttonChangeProfilePic = view.findViewById(R.id.buttonChangeProfilePic);

        // Load user profile data when the view is created
        loadUserProfile();

        // Set up click listener for changing profile picture
        buttonChangeProfilePic.setOnClickListener(v -> requestPermissionsAndPickImage());
    }

    // --- Core Methods ---

    private void loadUserProfile() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            String userId = currentUser.getUid();
            String userEmail = currentUser.getEmail();

            // Set email directly as it's available from FirebaseAuth
            textViewDisplayEmail.setText(userEmail);

            // Fetch other user data from Firestore
            db.collection("users").document(userId).get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                            DocumentSnapshot document = task.getResult();
                            // *** CHANGE 1: Use "role" field name consistent with HomeActivity ***
                            String userRole = document.getString("role");
                            String profileImageUrl = document.getString("profileImageUrl");

                            // Set display name based on user role
                            // *** CHANGE 2: Use equalsIgnoreCase for robust comparison of role ***
                            if ("resident".equalsIgnoreCase(userRole)) {
                                String name = document.getString("name"); // Assuming resident name is in "name" field
                                textViewDisplayName.setText(name != null ? name : "Resident User");
                            } else if ("donor".equalsIgnoreCase(userRole)) {
                                String organizationName = document.getString("organizationName"); // Assuming donor name is in "organizationName" field
                                textViewDisplayName.setText(organizationName != null ? organizationName : "Donor Organization");
                            } else {
                                // Fallback for unknown or unset roles
                                textViewDisplayName.setText("Unknown User Type");
                                Toast.makeText(getContext(), "User role not recognized or set.", Toast.LENGTH_SHORT).show();
                            }

                            // Load profile picture using Glide
                            if (profileImageUrl != null && !profileImageUrl.isEmpty()) {
                                Glide.with(this)
                                        .load(profileImageUrl)
                                        .placeholder(R.drawable.ic_default_profile_pic) // Show default while loading
                                        .error(R.drawable.ic_default_profile_pic)     // Show default if error
                                        .into(imageViewProfilePic);
                            } else {
                                // If no profile picture, show default
                                imageViewProfilePic.setImageResource(R.drawable.ic_default_profile_pic);
                            }

                        } else {
                            Toast.makeText(getContext(), "Failed to load user data from Firestore.", Toast.LENGTH_SHORT).show();
                            textViewDisplayName.setText("User Data Not Found"); // More specific message
                        }
                    });
        } else {
            // User is not logged in (shouldn't happen if launched from HomeActivity)
            textViewDisplayName.setText("Not Logged In");
            textViewDisplayEmail.setText("");
            imageViewProfilePic.setImageResource(R.drawable.ic_default_profile_pic);
            Toast.makeText(getContext(), "No user logged in.", Toast.LENGTH_SHORT).show();
        }
    }

    private void requestPermissionsAndPickImage() {
        String permission;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { // Android 13+
            permission = Manifest.permission.READ_MEDIA_IMAGES;
        } else { // Android 12 and below
            permission = Manifest.permission.READ_EXTERNAL_STORAGE;
        }

        if (ContextCompat.checkSelfPermission(getContext(), permission) == PackageManager.PERMISSION_GRANTED) {
            // Permission already granted, proceed to pick image
            openImageChooser();
        } else {
            // Request permission
            requestPermissionLauncher.launch(permission);
        }
    }

    private void openImageChooser() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        pickImageLauncher.launch(intent);
    }

    private void uploadImageToFirebaseStorage(Uri imageUri) {
        if (imageUri != null) {
            Toast.makeText(getContext(), "Uploading image...", Toast.LENGTH_SHORT).show();

            // Create a unique file name for the image
            // Ensure currentUser is not null here, though it should be guarded by previous checks
            FirebaseUser user = mAuth.getCurrentUser();
            if (user == null) {
                Toast.makeText(getContext(), "Error: User not logged in for upload.", Toast.LENGTH_SHORT).show();
                return;
            }
            String fileName = "profile_pics/" + user.getUid() + "/" + UUID.randomUUID().toString();
            StorageReference fileRef = storageReference.child(fileName);

            fileRef.putFile(imageUri)
                    .addOnSuccessListener(taskSnapshot -> {
                        // Get the download URL
                        fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                            String downloadUrl = uri.toString();
                            // Save the download URL to Firestore
                            saveProfileImageUrlToFirestore(downloadUrl);
                            // Update ImageView immediately
                            Glide.with(this)
                                    .load(downloadUrl)
                                    .placeholder(R.drawable.ic_default_profile_pic)
                                    .error(R.drawable.ic_default_profile_pic)
                                    .into(imageViewProfilePic);
                            Toast.makeText(getContext(), "Profile picture updated!", Toast.LENGTH_SHORT).show();
                        }).addOnFailureListener(e -> {
                            Toast.makeText(getContext(), "Failed to get download URL: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        });
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(getContext(), "Upload failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        }
    }

    private void saveProfileImageUrlToFirestore(String imageUrl) {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            String userId = currentUser.getUid();
            db.collection("users").document(userId)
                    .update("profileImageUrl", imageUrl)
                    .addOnSuccessListener(aVoid -> {
                        // Successfully updated Firestore (Toast already shown by upload logic)
                        // Consider refreshing the profile here if needed, though Glide already updates the image.
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(getContext(), "Error saving image URL to profile: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        }
    }
}