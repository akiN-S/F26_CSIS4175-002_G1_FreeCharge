package com.example.f26_csis4175_002_g1_freecharge.ui;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentTest2Binding;

public class Test2Fragment extends BaseFragment<FragmentTest2Binding> {

    @NonNull
    @Override
    protected FragmentTest2Binding createBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentTest2Binding.inflate(inflater, container, false);
    }


    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState); // Not necessary at this moment. We may add something in the super onViewCreated.

        setAppBarTitle("Test 2");

        /* ----- Beginning of loading example ----- */
        showLoading();
        view.postDelayed(this::hideLoading, 3000);
        /* ------ End of loading example ----- */
    }
}