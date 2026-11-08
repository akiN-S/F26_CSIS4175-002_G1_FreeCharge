package com.example.f26_csis4175_002_g1_freecharge.ui.auth;

import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.AuthRepository;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentRegisterBinding;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;

public class RegisterFragment extends BaseFragment<FragmentRegisterBinding> {
    private final AuthRepository authRepository = new AuthRepository();

    @NonNull
    @Override
    protected FragmentRegisterBinding createBinding(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentRegisterBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setAppBarTitle(getString(R.string.title_register));
        getBinding().btnRegister.setOnClickListener(v -> register());
    }

    private void register() {
        FragmentRegisterBinding binding = getBinding();
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString();
        String confirmation = binding.etConfirmPassword.getText().toString();

        binding.etEmail.setError(null);
        binding.etPassword.setError(null);
        binding.etConfirmPassword.setError(null);

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.setError(getString(R.string.error_email));
            binding.etEmail.requestFocus();
            return;
        }
        if (password.length() < 6) {
            binding.etPassword.setError(getString(R.string.error_password_length));
            binding.etPassword.requestFocus();
            return;
        }
        if (!password.equals(confirmation)) {
            binding.etConfirmPassword.setError(getString(R.string.error_password_mismatch));
            binding.etConfirmPassword.requestFocus();
            return;
        }

        binding.btnRegister.setEnabled(false);
        showLoading();

        // new concept of LifecycleOwner
        // Capture this view's lifecycle owner. The callback must not update
        // a destroyed view or a newer view created after rotation.
        LifecycleOwner viewOwner = getViewLifecycleOwner();
        authRepository.register(email, password).addOnCompleteListener(task -> {
            // Ignore results for a destroyed view, including after rotation.
            if (viewOwner.getLifecycle().getCurrentState() == Lifecycle.State.DESTROYED) {
                return;
            }
            hideLoading();
            binding.btnRegister.setEnabled(true);
            if (task.isSuccessful()) {
                binding.etPassword.setText("");
                binding.etConfirmPassword.setText("");
                showToast(R.string.msg_registration_success);
                navController.navigate(R.id.action_registerFragment_to_modeSelectionFragment);
            } else {
                showToast(R.string.error_registration_failed);
            }
        });
    }
}
