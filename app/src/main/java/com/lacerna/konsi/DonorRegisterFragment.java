package com.lacerna.konsi; // Ensure this matches your package name

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class DonorRegisterFragment extends Fragment {

    private EditText editTextEmail, editTextPassword, editTextOrganizationName;
    private Button buttonRegister;
    private TextView textViewLoginPrompt;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    public DonorRegisterFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_donor_register, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        editTextEmail = view.findViewById(R.id.editTextRegisterEmail);
        editTextPassword = view.findViewById(R.id.editTextRegisterPassword);
        editTextOrganizationName = view.findViewById(R.id.editTextRegisterOrgName); // Corrected ID
        buttonRegister = view.findViewById(R.id.buttonRegister);
        textViewLoginPrompt = view.findViewById(R.id.textViewLoginPrompt);

        buttonRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                registerDonor();
            }
        });

        textViewLoginPrompt.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (getActivity() instanceof DonorAuthActivity) {
                    ((DonorAuthActivity) getActivity()).showLoginFragment();
                }
            }
        });
    }

    private void registerDonor() {
        String email = editTextEmail.getText().toString().trim();
        String password = editTextPassword.getText().toString().trim();
        final String organizationName = editTextOrganizationName.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            editTextEmail.setError("Email is required.");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            editTextPassword.setError("Password is required.");
            return;
        }
        if (password.length() < 6) {
            editTextPassword.setError("Password must be at least 6 characters.");
            return;
        }
        if (TextUtils.isEmpty(organizationName)) {
            editTextOrganizationName.setError("Organization name is required.");
            return;
        }

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(requireActivity(), new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            FirebaseUser user = mAuth.getCurrentUser();
                            if (user != null) {
                                String userId = user.getUid();
                                Map<String, Object> userData = new HashMap<>();
                                userData.put("email", email);
                                userData.put("role", "donor");
                                userData.put("organizationName", organizationName);
                                userData.put("profileImageUrl", null);

                                db.collection("users").document(userId)
                                        .set(userData)
                                        .addOnCompleteListener(new OnCompleteListener<Void>() {
                                            @Override
                                            public void onComplete(@NonNull Task<Void> task) {
                                                if (task.isSuccessful()) {
                                                    Toast.makeText(getContext(), "Donor registration successful! Please log in.", Toast.LENGTH_LONG).show(); // Longer toast
                                                    // *** REDIRECT TO LOGIN FRAGMENT INSTEAD OF HOMEACTIVITY ***
                                                    if (getActivity() instanceof DonorAuthActivity) {
                                                        ((DonorAuthActivity) getActivity()).showLoginFragment();
                                                    }
                                                    // DO NOT finish the activity here
                                                } else {
                                                    Toast.makeText(getContext(), "Error saving user data: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                                                    user.delete();
                                                }
                                            }
                                        });
                            }
                        } else {
                            Toast.makeText(getContext(), "Authentication failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }
}