package com.example.f26_csis4175_002_g1_freecharge.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentModeSelectionBinding;

public class ModeSelectionFragment extends BaseFragment<FragmentModeSelectionBinding> {
    @NonNull
    @Override
    protected FragmentModeSelectionBinding createBinding(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentModeSelectionBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (requireLogin() == null) {
            return;
        }
        setAppBarTitle(getString(R.string.title_mode_selection));
        getBinding().buttonContributor.setOnClickListener(v -> {
            if (requireLogin() == null) {
                return;
            }
            navController.navigate(
                    R.id.action_modeSelectionFragment_to_contributorDashboardFragment);
        });
    }
}
