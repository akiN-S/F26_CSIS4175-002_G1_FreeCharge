package com.example.f26_csis4175_002_g1_freecharge.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.NavOptions;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.AuthRepository;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentWelcomeBinding;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;

public class WelcomeFragment extends BaseFragment<FragmentWelcomeBinding> {
    private final AuthRepository authRepository = new AuthRepository();

    @NonNull
    @Override
    protected FragmentWelcomeBinding createBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container) {
        return FragmentWelcomeBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // skip login if user is already logged in
        if (authRepository.getCurrentUser() != null) {
            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.welcomeFragment, true)
                    .build();
            navController.navigate(R.id.modeSelectionFragment, null, options);
            return;
        }
        setAppBarTitle(getString(R.string.title_welcome));
        getBinding().btnLogin.setOnClickListener(v ->
                navController.navigate(R.id.action_welcomeFragment_to_loginFragment));
        getBinding().btnRegister.setOnClickListener(v ->
                navController.navigate(R.id.action_welcomeFragment_to_registerFragment));
    }
}
