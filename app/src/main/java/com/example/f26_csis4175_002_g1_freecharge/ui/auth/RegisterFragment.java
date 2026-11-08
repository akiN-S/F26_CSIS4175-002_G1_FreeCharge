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
        getBinding().buttonRegister.setOnClickListener(v -> register());
    }

    private void register() {
        FragmentRegisterBinding binding = getBinding();
        String email = binding.editEmail.getText().toString().trim();
        String password = binding.editPassword.getText().toString();
        String confirmation = binding.editConfirmPassword.getText().toString();

        binding.editEmail.setError(null);
        binding.editPassword.setError(null);
        binding.editConfirmPassword.setError(null);

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.editEmail.setError(getString(R.string.error_email));
            binding.editEmail.requestFocus();
            return;
        }
        if (password.length() < 6) {
            binding.editPassword.setError(getString(R.string.error_password_length));
            binding.editPassword.requestFocus();
            return;
        }
        if (!password.equals(confirmation)) {
            binding.editConfirmPassword.setError(getString(R.string.error_password_mismatch));
            binding.editConfirmPassword.requestFocus();
            return;
        }

        binding.buttonRegister.setEnabled(false);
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
            binding.buttonRegister.setEnabled(true);
            if (task.isSuccessful()) {
                binding.editPassword.setText("");
                binding.editConfirmPassword.setText("");
                showToast(R.string.msg_registration_success);
                navController.navigate(R.id.action_registerFragment_to_modeSelectionFragment);
            } else {
                showToast(R.string.error_registration_failed);
            }
        });
    }
}
