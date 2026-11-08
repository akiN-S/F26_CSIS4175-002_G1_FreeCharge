package com.example.f26_csis4175_002_g1_freecharge.ui.contributor;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentContributorDashboardBinding;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentTest2Binding;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;


public class ContributorDashboardFragment extends BaseFragment<FragmentContributorDashboardBinding> {

    @NonNull
    @Override
    protected FragmentContributorDashboardBinding createBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentContributorDashboardBinding.inflate(inflater, container, false);
    }


    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState); // Not necessary at this moment. We may add something in the super onViewCreated.

        if (requireLogin() == null) {
            return;
        }
        setAppBarTitle(getString(R.string.contributor_dashboard_title));
        getBinding().buttonFeedback.setOnClickListener(v -> {
            if (requireLogin() == null) return;
            navController.navigate(
                    R.id.action_contributorDashboardFragment_to_feedbackManagementFragment);
        });

    }
}
