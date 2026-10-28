package com.example.f26_csis4175_002_g1_freecharge;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;
import com.google.android.material.appbar.MaterialToolbar;

import com.example.f26_csis4175_002_g1_freecharge.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {
    ActivityMainBinding binding;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
//        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        /*
        * Navigation
        * */
        /*
        // Get the NavHostFragment (the fragment that hosts all screens in nav_graph)
        NavHostFragment navHostFragment = binding.containerMain.getFragment();

        // Get the NavController that handles navigation between fragments
        NavController navController = navHostFragment.getNavController();

        // Connect the toolbar to navigation (auto title, back arrow, up action)
        NavigationUI.setupWithNavController(binding.toolbar, navController);
        */




    }
}