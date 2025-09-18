package com.lacerna.konsi;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView; // Import ImageView
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.bumptech.glide.Glide; // Import Glide
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;

public class HomeActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private Toolbar toolbar;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    // Add a field to store the current user's role
    private String currentUserRole;

    // Declare the ImageView for the user profile picture in the header
    private ImageView navHeaderUserProfileImage; // Added

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.nav_view);
        toolbar = findViewById(R.id.toolbar);

        setSupportActionBar(toolbar);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar,
                R.string.navigation_drawer_open,
                R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        navigationView.setNavigationItemSelectedListener(this);

        // Get reference to the header ImageView
        View headerView = navigationView.getHeaderView(0);
        navHeaderUserProfileImage = headerView.findViewById(R.id.imageViewUserProfile); // Initialize the ImageView

        updateNavHeader(); // This method will now also control menu item visibility and load profile pic

        if (savedInstanceState == null) {
            FirebaseUser currentUser = mAuth.getCurrentUser();
            if (currentUser != null) {
                String userId = currentUser.getUid();
                db.collection("users").document(userId).get()
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                                DocumentSnapshot document = task.getResult();
                                // Store the role in the member variable
                                currentUserRole = document.getString("role");

                                Fragment initialFragment = null;
                                String initialTitle = "";
                                int initialCheckedItem = -1;

                                if ("resident".equals(currentUserRole)) { // Use currentUserRole
                                    initialFragment = new ResidentDashboardFragment();
                                    initialTitle = "Resident Dashboard";
                                    initialCheckedItem = R.id.nav_home;
                                } else if ("donor".equals(currentUserRole)) { // Use currentUserRole
                                    initialFragment = new DonorDashboardFragment();
                                    initialTitle = "Donor Dashboard";
                                    initialCheckedItem = R.id.nav_home;
                                } else {
                                    initialFragment = new HomeFragment();
                                    initialTitle = "Home";
                                    initialCheckedItem = R.id.nav_home;
                                    Toast.makeText(HomeActivity.this, "Unknown user type, loading generic home.", Toast.LENGTH_SHORT).show();
                                }

                                if (initialFragment != null) {
                                    replaceFragment(initialFragment);
                                    navigationView.setCheckedItem(initialCheckedItem);
                                    setTitle(initialTitle);
                                }
                            } else {
                                // Fallback if user data not found
                                replaceFragment(new HomeFragment());
                                navigationView.setCheckedItem(R.id.nav_home);
                                setTitle("Home");
                                Toast.makeText(HomeActivity.this, "User data not found, loading generic home.", Toast.LENGTH_SHORT).show();
                            }
                        });
            } else {
                // Fallback if no user logged in
                replaceFragment(new HomeFragment());
                navigationView.setCheckedItem(R.id.nav_home);
                setTitle("Home");
                Toast.makeText(HomeActivity.this, "No user logged in, showing generic home.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // --- Handle Navigation Item Clicks ---
    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        Fragment selectedFragment = null;
        String title = "";

        if (id == R.id.nav_home) {
            FirebaseUser currentUser = mAuth.getCurrentUser();
            if (currentUser != null) {
                String userId = currentUser.getUid();
                db.collection("users").document(userId).get()
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                                DocumentSnapshot document = task.getResult();
                                String userType = document.getString("role"); // Use userType for this specific check
                                if ("resident".equals(userType)) {
                                    replaceFragment(new ResidentDashboardFragment());
                                    setTitle("Resident Dashboard");
                                } else if ("donor".equals(userType)) {
                                    replaceFragment(new DonorDashboardFragment());
                                    setTitle("Donor Dashboard");
                                } else {
                                    replaceFragment(new HomeFragment());
                                    setTitle("Home");
                                }
                                drawerLayout.closeDrawer(GravityCompat.START);
                            } else {
                                Toast.makeText(HomeActivity.this, "Error loading user type.", Toast.LENGTH_SHORT).show();
                                replaceFragment(new HomeFragment());
                                setTitle("Home");
                                drawerLayout.closeDrawer(GravityCompat.START);
                            }
                        });
            } else {
                replaceFragment(new HomeFragment());
                setTitle("Home");
                drawerLayout.closeDrawer(GravityCompat.START);
            }
            return true;
        } else if (id == R.id.nav_my_claimed_packs) {
            // *** ADD THIS CHECK FOR SAFETY ***
            if (currentUserRole == null || !"resident".equals(currentUserRole)) {
                Toast.makeText(this, "This feature is for residents only.", Toast.LENGTH_SHORT).show();
                drawerLayout.closeDrawer(GravityCompat.START);
                return true; // Indicate that the event was handled, but navigation prevented
            }
            selectedFragment = new ResidentClaimedAidPacksFragment();
            title = "My Claimed Packs";
        } else if (id == R.id.nav_profile) {
            selectedFragment = new ProfileFragment();
            title = "Profile";
        } else if (id == R.id.nav_about) {
            selectedFragment = new AboutFragment();
            title = "About";

            title = "Privacy Policy";
        } else if (id == R.id.nav_settings) {
            selectedFragment = new SettingsFragment();
            title = "Settings";
        } else if (id == R.id.nav_logout) {
            logoutUser();
            return true;
        }
        // Handle new donor specific menu items here if you have them, e.g.:
        // else if (id == R.id.nav_add_donation) {
        //     if (currentUserRole == null || !"donor".equals(currentUserRole)) {
        //         Toast.makeText(this, "This feature is for donors only.", Toast.LENGTH_SHORT).show();
        //         drawerLayout.closeDrawer(GravityCompat.START);
        //         return true;
        //     }
        //     selectedFragment = new AddDonationFragment();
        //     title = "Add New Donation";
        // } else if (id == R.id.nav_view_my_donations) {
        //     if (currentUserRole == null || !"donor".equals(currentUserRole)) {
        //         Toast.makeText(this, "This feature is for donors only.", Toast.LENGTH_SHORT).show();
        //         drawerLayout.closeDrawer(GravityCompat.START);
        //         return true;
        //     }
        //     selectedFragment = new DonorDonationHistoryFragment(); // Assuming you renamed this
        //     title = "My Donation History";
        // }


        if (selectedFragment != null) {
            replaceFragment(selectedFragment);
            setTitle(title);
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        }
        return false;
    }

    private void replaceFragment(Fragment fragment) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();
        fragmentTransaction.replace(R.id.fragment_container, fragment);
        fragmentTransaction.commit();
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }

    private void logoutUser() {
        mAuth.signOut();
        Toast.makeText(this, "Logged out successfully.", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(HomeActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // --- Update Navigation Header with User Info AND control menu item visibility ---
    private void updateNavHeader() {
        View headerView = navigationView.getHeaderView(0);
        final TextView navUserName = headerView.findViewById(R.id.textViewUserName);
        final TextView navUserEmail = headerView.findViewById(R.id.textViewUserEmail);
        // navHeaderUserProfileImage is already initialized in onCreate

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            String userId = currentUser.getUid();
            db.collection("users").document(userId).get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                            DocumentSnapshot document = task.getResult();
                            currentUserRole = document.getString("role");

                            String profileImageUrl = document.getString("profileImageUrl"); // Get profile image URL

                            if ("resident".equals(currentUserRole)) {
                                String name = document.getString("name");
                                if (name != null) {
                                    navUserName.setText(name);
                                } else {
                                    navUserName.setText("Resident User");
                                }
                            } else if ("donor".equals(currentUserRole)) {
                                String organizationName = document.getString("organizationName");
                                if (organizationName != null) {
                                    navUserName.setText(organizationName);
                                } else {
                                    navUserName.setText("Donor User");
                                }
                            }
                            navUserEmail.setText(currentUser.getEmail());

                            // Load profile image using Glide
                            if (profileImageUrl != null && !profileImageUrl.isEmpty()) {
                                Glide.with(this)
                                        .load(profileImageUrl)
                                        .placeholder(R.mipmap.ic_launcher_round) // Placeholder while loading
                                        .error(R.drawable.ic_default_user_image) // Fallback if error (create this drawable!)
                                        .into(navHeaderUserProfileImage);
                            } else {
                                // If no profile image URL, show the default placeholder
                                navHeaderUserProfileImage.setImageResource(R.mipmap.ic_launcher_round);
                            }


                            // Control menu item visibility based on role
                            Menu menu = navigationView.getMenu();
                            MenuItem myClaimsItem = menu.findItem(R.id.nav_my_claimed_packs);
                            // Add other role-specific menu items here if needed

                            if (myClaimsItem != null) {
                                if ("resident".equals(currentUserRole)) {
                                    myClaimsItem.setVisible(true);
                                } else {
                                    myClaimsItem.setVisible(false);
                                }
                            }
                            // Example for donor items (uncomment and adapt if you have them)
                            // MenuItem addDonationItem = menu.findItem(R.id.nav_add_donation);
                            // MenuItem viewDonationsItem = menu.findItem(R.id.nav_view_my_donations);
                            // if (addDonationItem != null && viewDonationsItem != null) {
                            //     if ("donor".equals(currentUserRole)) {
                            //         addDonationItem.setVisible(true);
                            //         viewDonationsItem.setVisible(true);
                            //     } else {
                            //         addDonationItem.setVisible(false);
                            //         viewDonationsItem.setVisible(false);
                            //     }
                            // }


                        } else {
                            // User data not found in Firestore
                            navUserName.setText("Guest User");
                            navUserEmail.setText("No email found");
                            navHeaderUserProfileImage.setImageResource(R.mipmap.ic_launcher_round); // Default image
                            Toast.makeText(this, "Failed to load user data from Firestore.", Toast.LENGTH_SHORT).show();

                            // Hide role-specific items if user data isn't found
                            Menu menu = navigationView.getMenu();
                            MenuItem myClaimsItem = menu.findItem(R.id.nav_my_claimed_packs);
                            if (myClaimsItem != null) {
                                myClaimsItem.setVisible(false);
                            }
                        }
                    });
        } else {
            // No user logged in
            navUserName.setText("Guest");
            navUserEmail.setText("N/A");
            navHeaderUserProfileImage.setImageResource(R.mipmap.ic_launcher_round); // Default image
            // If no user, hide role-specific items
            Menu menu = navigationView.getMenu();
            MenuItem myClaimsItem = menu.findItem(R.id.nav_my_claimed_packs);
            if (myClaimsItem != null) {
                myClaimsItem.setVisible(false);
            }
        }
    }
}