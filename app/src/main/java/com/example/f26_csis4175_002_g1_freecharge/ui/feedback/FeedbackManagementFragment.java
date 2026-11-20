package com.example.f26_csis4175_002_g1_freecharge.ui.feedback;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.data.firebase.FeedbackRepository;
import com.example.f26_csis4175_002_g1_freecharge.databinding.FragmentFeedbackManagementBinding;
import com.example.f26_csis4175_002_g1_freecharge.model.OutletFeedback;
import com.example.f26_csis4175_002_g1_freecharge.ui.BaseFragment;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FeedbackManagementFragment
        extends BaseFragment<FragmentFeedbackManagementBinding> {
    private final FeedbackRepository repository = new FeedbackRepository();
    private final Set<String> updatingIds = new HashSet<>();
    private FeedbackAdapter adapter;
    private ListenerRegistration feedbackListener;
    private QuerySnapshot latestSnapshot;

    @NonNull
    @Override
    protected FragmentFeedbackManagementBinding createBinding(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentFeedbackManagementBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String ownerUid = requireLogin();
        if (ownerUid == null) return;

        setAppBarTitle(getString(R.string.title_feedback_management));
        adapter = new FeedbackAdapter(this::updateStatus);
        getBinding().rvFeedback.setLayoutManager(
                new LinearLayoutManager(requireContext()));
        getBinding().rvFeedback.setAdapter(adapter);

        observePendingFeedback(ownerUid);
    }

    private void observePendingFeedback(@NonNull String ownerUid) {
        Lifecycle viewLifecycle = getViewLifecycleOwner().getLifecycle();
        showLoading();
        feedbackListener = repository.observePendingFeedback(ownerUid, (snapshot, error) -> {
            if (viewLifecycle.getCurrentState() == Lifecycle.State.DESTROYED) return;
            hideLoading();
            if (error != null) {
                getBinding().tvEmpty.setText(R.string.feedback_load_failed);
                getBinding().tvEmpty.setVisibility(View.VISIBLE);
                showToast(R.string.feedback_load_failed);
                return;
            }
            if (snapshot != null) {
                latestSnapshot = snapshot;
                displayFeedback(snapshot);
            }
        });
    }

    private void displayFeedback(@NonNull QuerySnapshot snapshot) {
        List<FeedbackItem> items = createFeedbackItems(snapshot);
        adapter.setItems(items);
        getBinding().tvEmpty.setText(R.string.feedback_no_pending);
        getBinding().tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @NonNull
    private List<FeedbackItem> createFeedbackItems(@NonNull QuerySnapshot snapshot) {
        List<FeedbackItem> items = new ArrayList<>();
        for (DocumentSnapshot document : snapshot.getDocuments()) {
            OutletFeedback feedback = document.toObject(OutletFeedback.class);
            DocumentReference locationRef = document.getReference().getParent().getParent();
            if (feedback != null && locationRef != null) {
                String key = locationRef.getId() + "/" + document.getId();
                items.add(new FeedbackItem(locationRef.getId(), document.getId(),
                        feedback, updatingIds.contains(key)));
            }
        }
        return items;
    }

    private void updateStatus(@NonNull FeedbackItem item,
                              @NonNull OutletFeedback.ReviewStatus status) {
        if (requireLogin() == null || !updatingIds.add(item.getKey())) return;
        displayFeedback(latestSnapshot);
        Lifecycle viewLifecycle = getViewLifecycleOwner().getLifecycle();

        repository.updateReviewStatus(item.getLocationId(), item.getFeedbackId(), status)
                .addOnCompleteListener(task -> {
                    if (viewLifecycle.getCurrentState() == Lifecycle.State.DESTROYED) return;
                    updatingIds.remove(item.getKey());
                    displayFeedback(latestSnapshot);
                    showToast(task.isSuccessful()
                            ? R.string.feedback_review_success
                            : R.string.feedback_review_failed);
                    // Successful reviews disappear through the pending-feedback listener.
                });
    }

    @Override
    public void onDestroyView() {
        if (feedbackListener != null) {
            feedbackListener.remove();
            feedbackListener = null;
        }
        getBinding().rvFeedback.setAdapter(null);
        adapter = null;
        latestSnapshot = null;
        updatingIds.clear();
        super.onDestroyView();
    }
}
