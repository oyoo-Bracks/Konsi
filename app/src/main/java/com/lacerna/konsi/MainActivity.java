package com.lacerna.konsi; // Ensure this matches your package name

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;

public class MainActivity extends AppCompatActivity {

    private Button buttonResident, buttonDonor;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Firebase Auth and Firestore instances
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Get references to the buttons in the layout
        buttonResident = findViewById(R.id.buttonResident);
        buttonDonor = findViewById(R.id.buttonDonor);

        // Set click listeners for the buttons
        buttonResident.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Start the ResidentAuthActivity when "I'm a Resident" is clicked
                startActivity(new Intent(MainActivity.this, ResidentAuthActivity.class));
            }
        });

        buttonDonor.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Start the DonorAuthActivity when "I'm a Donor" is clicked
                startActivity(new Intent(MainActivity.this, DonorAuthActivity.class));
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Check if a user is already signed in (from a previous session)
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            // If a user is logged in, fetch their userType from Firestore
            String userId = currentUser.getUid();
            db.collection("users").document(userId).get()
                    .addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                        @Override
                        public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                            if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                                // Document exists, get the userType
                                String role = task.getResult().getString("role");
                                if (role != null) {
                                    Toast.makeText(MainActivity.this, "Welcome back!", Toast.LENGTH_SHORT).show();
                                    // Redirect based on user type
                                    if ("resident".equals(role)) {
                                        // For Residents, navigate to HomeActivity (which will eventually contain the drawer)
                                        startActivity(new Intent(MainActivity.this, HomeActivity.class));
                                    } else if ("donor".equals(role)) {
                                        // For Donors, navigate to HomeActivity for now.
                                        // We will create a separate DonorDashboardActivity later.
                                        startActivity(new Intent(MainActivity.this, HomeActivity.class));
                                    }
                                    finish(); // Close MainActivity so user can't go back to welcome screen
                                } else {
                                    // userType field missing in Firestore, implies data inconsistency
                                    Toast.makeText(MainActivity.this, "User type not found. Please log in again.", Toast.LENGTH_LONG).show();
                                    mAuth.signOut(); // Log out the user
                                }
                            } else {
                                // User document does not exist or fetch failed, implying incomplete registration
                                Toast.makeText(MainActivity.this, "Failed to load user data. Please log in again.", Toast.LENGTH_LONG).show();
                                mAuth.signOut(); // Log out the user
                            }
                        }
                    });
        }
    }
}