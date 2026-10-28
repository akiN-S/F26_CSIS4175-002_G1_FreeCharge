package com.example.f26_csis4175_002_g1_freecharge.ui;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentTest2Binding;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Test2Fragment extends BaseFragment<FragmentTest2Binding> {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        setupFragment(inflater, container, "Test2"); // Setting navigation, tool bar, binding

        /* ----- Beginning of loading example ----- */
        // Show loading and hide it after 3 seconds
        showLoading();
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.schedule(() -> {
            hideLoading();
            scheduler.shutdown(); //
        }, 3, TimeUnit.SECONDS);
        /* ------ End of loading example ----- */

        return getBinding().getRoot();
    }

    @NonNull
    @Override
    protected FragmentTest2Binding createBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentTest2Binding.inflate(inflater, container, false);
    }
}