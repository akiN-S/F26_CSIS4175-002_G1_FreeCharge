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

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        setupFragment(inflater, container, "Test1"); // Setting navigation, tool bar, binding

        getBinding().btnMoveNextFragment.setOnClickListener(v->{
            navController.navigate(R.id.action_testFragment1_to_testFragment2);
        });

        return getBinding().getRoot();
    }

    /*
    * Implementation for the abstract method to create the binding
    * */
    @NonNull
    @Override
    protected FragmentTest1Binding createBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentTest1Binding.inflate(inflater, container, false);
    }
}