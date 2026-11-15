package com.example.f26_csis4175_002_g1_freecharge.ui.feedback;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.Lifecycle;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.FeedbackRepository;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentSubmitFeedbackBinding;
import com.example.f26_csis4175_002_g1_freecharge.model.OutletFeedback;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;

public class SubmitFeedbackFragment
        extends BaseFragment<FragmentSubmitFeedbackBinding> {

    private final FeedbackRepository repository = new FeedbackRepository();

    // Matches the order of feedback_type_options in strings.xml.
    private final OutletFeedback.Type[] feedbackTypes = {
            OutletFeedback.Type.WORKING,
            OutletFeedback.Type.NOT_WORKING,
            OutletFeedback.Type.OUTLET_REMOVED,
            OutletFeedback.Type.WRONG_INFORMATION
    };

    private String locationId;

    @NonNull
    @Override
    protected FragmentSubmitFeedbackBinding createBinding(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentSubmitFeedbackBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (requireLogin() == null) {
            return;
        }

        setAppBarTitle(getString(R.string.title_submit_feedback));
        Bundle arguments = getArguments();
        locationId = arguments == null ? null : arguments.getString("locationId");

        if (locationId == null
                || locationId.trim().isEmpty()
                || locationId.contains("/")) {
            getBinding().btnSubmit.setEnabled(false);
            showToast(R.string.feedback_missing_location);
            return;
        }

        if (savedInstanceState == null && arguments != null) {
            String selectedType = arguments.getString("feedbackType");
            for (int i = 0; i < feedbackTypes.length; i++) {
                if (feedbackTypes[i].name().equals(selectedType)) {
                    getBinding().spFeedbackType.setSelection(i);
                    break;
                }
            }
        }
        if (arguments != null && arguments.getBoolean("sampleMode")) {
            getBinding().tvSampleNotice.setVisibility(View.VISIBLE);
        }
        getBinding().btnSubmit.setOnClickListener(v -> submitFeedback());
    }

    private void submitFeedback() {
        if (requireLogin() == null) {
            return;
        }

        if (getArguments() != null && getArguments().getBoolean("sampleMode")) {
            showToast(R.string.feedback_sample_success);
            navController.popBackStack();
            return;
        }

        int selectedPosition = getBinding().spFeedbackType.getSelectedItemPosition();
        OutletFeedback.Type type = feedbackTypes[selectedPosition];
        String comment = getBinding().etComment.getText().toString().trim();
        Lifecycle viewLifecycle = getViewLifecycleOwner().getLifecycle();

        getBinding().btnSubmit.setEnabled(false);
        showLoading();

        // Submit feedback to the server.
        // The repository reads the location and sets owner, name, PENDING and server time.
        repository.submitFeedback(locationId, type, comment)
                .addOnCompleteListener(task -> {
                    // Ignore results for a view that has already been destroyed.
                    if (viewLifecycle.getCurrentState() == Lifecycle.State.DESTROYED) {
                        return;
                    }

                    hideLoading();
                    getBinding().btnSubmit.setEnabled(true);

                    if (task.isSuccessful()) {
                        showToast(R.string.feedback_submit_success);
                        navController.popBackStack();
                    } else {
                        showToast(R.string.feedback_submit_failed);
                    }
                });
    }
}
