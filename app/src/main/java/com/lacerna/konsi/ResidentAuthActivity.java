package com.lacerna.konsi; // Ensure this matches your package name

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import android.os.Bundle;

public class ResidentAuthActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_resident_auth); // This now only contains the fragment container

        // Display the login fragment by default when the activity starts
        if (savedInstanceState == null) {
            showLoginFragment();
        }
    }

    // Method to switch to the Login Fragment
    public void showLoginFragment() {
        replaceFragment(new ResidentLoginFragment());
    }

    // Method to switch to the Register Fragment
    public void showRegisterFragment() {
        replaceFragment(new ResidentRegisterFragment());
    }

    // Helper method to replace fragments
    private void replaceFragment(Fragment fragment) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();
        fragmentTransaction.replace(R.id.fragment_container, fragment);
        // Optionally add to back stack if you want users to navigate back to previous auth form
        // fragmentTransaction.addToBackStack(null);
        fragmentTransaction.commit();
    }
}