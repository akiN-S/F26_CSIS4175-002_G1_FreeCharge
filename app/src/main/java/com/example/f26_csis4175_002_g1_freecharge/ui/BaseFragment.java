package com.example.f26_csis4175_002_g1_freecharge.ui;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.annotation.CallSuper;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.viewbinding.ViewBinding;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.progressindicator.CircularProgressIndicator;

public abstract class BaseFragment <BindingT extends ViewBinding> extends Fragment {
    private BindingT binding;
    protected NavController navController;
    private MaterialToolbar toolbar;
    private Dialog loadingDialog;

    /*Todo loginCheck*/

    /*
     * onCreateView
     * final: the extended class can't override this, so the setup below always runs exactly once per view creation.
     * Write fragment-specific view logic in onViewCreated() instead.
     */
    @Nullable
    @Override
    public final View onCreateView(@NonNull LayoutInflater inflater,
                                   @Nullable ViewGroup container,
                                   @Nullable Bundle savedInstanceState) {
        binding = createBinding(inflater, container);
        navController = NavHostFragment.findNavController(this);
        toolbar = requireActivity().findViewById(R.id.toolbar);
        return binding.getRoot();
    }


    /*
     * onDestroyView
     * @CallSuper: Android Studio warns if the extended class overrides this without calling super.
     */
    @CallSuper
    @Override
    public void onDestroyView() {
        hideLoading(); // close the loading dialog before the view is destroyed
        toolbar = null; // Release view references to prevent memory leaks
        binding = null;
        super.onDestroyView();
    }

    /*
     * ViewBinding
     * */
    // Generics type BindingT can't use static methods such as BindingT.inflate, therefore it has to be implemented in the extended class.
    @NonNull
    protected abstract BindingT createBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container);

    // Only call between onViewCreated and onDestroyView.
    @NonNull
    protected BindingT getBinding() {
        if (binding == null) {
            throw new IllegalStateException("Binding is only available while the view exists");
        }
        return binding;
    }


    /*
     * App bar
     * Call from onViewCreated or after data is loaded (e.g. in an observer callback).
     */
    protected void setAppBarTitle(String title) {
        if (toolbar != null) {
            toolbar.setTitle(title);
        }
    }


    /*
     * Messaging
     */
    protected void showToast(@NonNull String message) {
        Context context = getContext();
        if (context != null) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
        }
    }

    protected void showToast(@StringRes int resId) {
        if (!isAdded()) return; // If the fragment is not attached to an Activity, then return
        showToast(getString(resId));
    }


    /*
     * Loading
     */
    protected void showLoading() {
        // If the fragment is not attached to an Activity || if loading is being shown, then return
        if (!isAdded() || (loadingDialog != null && loadingDialog.isShowing())) return;

        CircularProgressIndicator indicator = new CircularProgressIndicator(requireContext());
        indicator.setIndeterminate(true); // spins continuously

        Dialog dialog = new Dialog(requireContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(indicator);
        dialog.setCancelable(false); // block back button
        dialog.setCanceledOnTouchOutside(false); // block taps on the screen

        Window window = dialog.getWindow();
        if (window != null) {
            // Enable dimming of everything behind this dialog
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.5f);
        }
        dialog.show();
        loadingDialog = dialog;
    }

    protected void hideLoading() {
        if (loadingDialog != null) {
            loadingDialog.dismiss();
            loadingDialog = null;
        }
    }



    /*
     * Check login status.
     */
    @Nullable
    protected String requireLogin() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(requireContext(), getString(R.string.msg_needToLogin), Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).navigate(R.id.action_global_welcomeFragment);
            return null;
        }
        return user.getUid();
    }

}