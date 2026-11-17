package com.example.f26_csis4175_002_g1_freecharge.ui;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.TextView;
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
import com.google.android.material.color.MaterialColors;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.util.HashMap;
import java.util.Map;

public abstract class BaseFragment <BindingT extends ViewBinding> extends Fragment {
    private BindingT binding;
    protected NavController navController;
    private MaterialToolbar toolbar;
    private Dialog loadingDialog;

    private static final long SKELETON_PULSE_DURATION_MS = 800L;
    private static final float SKELETON_MIN_ALPHA = 0.4f;
    // Original look of each view while it shows a skeleton, restored by hideSkeleton()
    private final Map<View, SkeletonState> skeletonStates = new HashMap<>();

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
        skeletonStates.clear(); // the views are being destroyed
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
     * Skeleton
     * Turns a view into a pulsing grey box while its data is loading. No XML changes are needed.
     * The view fills the parent's width while loading and returns to its XML width afterwards.
     * Unlike showLoading(), the rest of the screen stays usable.
     * Intended for TextViews and simple views (not buttons or cards).
     */
    protected void showSkeleton(@NonNull View view) {
        if (skeletonStates.containsKey(view)) return; // already showing

        ColorStateList textColors = null;
        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            textColors = textView.getTextColors();
            textView.setTextColor(Color.TRANSPARENT); // keep the text size, hide the text
        }
        ViewGroup.LayoutParams params = view.getLayoutParams();
        int originalWidth = params != null ? params.width : ViewGroup.LayoutParams.WRAP_CONTENT;
        skeletonStates.put(view,
                new SkeletonState(view.getBackground(), textColors, originalWidth));

        GradientDrawable box = new GradientDrawable();
        box.setColor(MaterialColors.getColor(view, com.google.android.material.R.attr.colorSurfaceVariant));
        box.setCornerRadius(getResources().getDimension(R.dimen.corner_radius_small));
        view.setBackground(box);
        if (params != null) {
            params.width = ViewGroup.LayoutParams.MATCH_PARENT; // fill the parent while loading
            view.setLayoutParams(params);
        }

        AlphaAnimation pulse = new AlphaAnimation(1f, SKELETON_MIN_ALPHA);
        pulse.setDuration(SKELETON_PULSE_DURATION_MS);
        pulse.setRepeatMode(Animation.REVERSE);
        pulse.setRepeatCount(Animation.INFINITE);
        view.startAnimation(pulse);
    }

    protected void hideSkeleton(@NonNull View view) {
        SkeletonState state = skeletonStates.remove(view);
        if (state == null) return; // not showing

        view.clearAnimation();
        view.setBackground(state.background);
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params != null) {
            params.width = state.layoutWidth; // back to the width from the XML
            view.setLayoutParams(params);
        }
        if (state.textColors != null && view instanceof TextView) {
            ((TextView) view).setTextColor(state.textColors);
        }
    }

    private static final class SkeletonState {
        @Nullable final Drawable background;
        @Nullable final ColorStateList textColors; // null when the view is not a TextView
        final int layoutWidth;

        SkeletonState(@Nullable Drawable background, @Nullable ColorStateList textColors, int layoutWidth) {
            this.background = background;
            this.textColors = textColors;
            this.layoutWidth = layoutWidth;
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