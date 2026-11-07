package com.example.f26_csis4175_002_g1_freecharge.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentWelcomeBinding;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;

public class WelcomeFragment extends BaseFragment<FragmentWelcomeBinding> {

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
        setAppBarTitle(getString(R.string.title_welcome));
        getBinding().buttonLogin.setOnClickListener(v ->
                navController.navigate(R.id.action_welcomeFragment_to_loginFragment));
        getBinding().buttonRegister.setOnClickListener(v ->
                navController.navigate(R.id.action_welcomeFragment_to_registerFragment));
    }
}
