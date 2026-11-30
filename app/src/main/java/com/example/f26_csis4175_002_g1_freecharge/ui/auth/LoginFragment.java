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
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentLoginBinding;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;

public class LoginFragment extends BaseFragment<FragmentLoginBinding> {
    private final AuthRepository authRepository = new AuthRepository();

    @NonNull
    @Override
    protected FragmentLoginBinding createBinding(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentLoginBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setAppBarTitle(getString(R.string.title_login));
        getBinding().btnLogin.setOnClickListener(v -> signIn());
    }

    private void signIn() {
        FragmentLoginBinding binding = getBinding();
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString();
        binding.etEmail.setError(null);
        binding.etPassword.setError(null);

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.setError(getString(R.string.error_email));
            binding.etEmail.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            binding.etPassword.setError(getString(R.string.error_password_required));
            binding.etPassword.requestFocus();
            return;
        }

        binding.btnLogin.setEnabled(false);
        showLoading();
        LifecycleOwner viewOwner = getViewLifecycleOwner();
        authRepository.signIn(email, password).addOnCompleteListener(task -> {
            // Ignore results belonging to a destroyed view.
            if (viewOwner.getLifecycle().getCurrentState() == Lifecycle.State.DESTROYED) {
                return;
            }
            hideLoading();
            binding.btnLogin.setEnabled(true);
            if (task.isSuccessful()) {
                binding.etPassword.setText("");
                showToast(R.string.msg_login_success);
                navController.navigate(R.id.action_loginFragment_to_modeSelectionFragment);
            } else {
                showToast(R.string.error_login_failed);
            }
        });
    }
}
