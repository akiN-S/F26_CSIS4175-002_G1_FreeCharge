package com.example.f26_csis4175_002_g1_freecharge.ui;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentTest1Binding;

public class Test1Fragment extends BaseFragment<FragmentTest1Binding> {
    /*
     * Implementation for the abstract method to create the binding
     * */
    @NonNull
    @Override
    protected FragmentTest1Binding createBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentTest1Binding.inflate(inflater, container, false);
    }


    /*
     * The final onCreateView() method is automatically run in BaseFragment to set binding, navigation, toolbar.
     */


    /*
     * Fragment-specific view logic (binding, navController, toolbar are ready here)
     */
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState); // Not necessary at this moment. We may add something in the super onViewCreated.

        setAppBarTitle("Test 1");

        getBinding().btnMoveNextFragment.setOnClickListener(v -> {
            navController.navigate(R.id.action_testFragment1_to_testFragment2);
        });

        getBinding().btnAkito.setOnClickListener(v -> {
            navController.navigate(R.id.action_testFragment1_to_contributorDashboardFragment);
        });
    }

}