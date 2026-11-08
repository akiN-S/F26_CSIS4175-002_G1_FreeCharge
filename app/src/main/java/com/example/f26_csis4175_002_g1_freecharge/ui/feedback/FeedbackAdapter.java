package com.example.f26_csis4175_002_g1_freecharge.ui.feedback;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.RecyclerView;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.databinding.ItemFeedbackBinding;
import com.example.f26_csis4175_002_g1_freecharge.model.OutletFeedback;

import java.util.ArrayList;
import java.util.List;

public class FeedbackAdapter extends RecyclerView.Adapter<FeedbackAdapter.ViewHolder> {
    public interface ReviewListener {
        void onReview(@NonNull FeedbackItem item,
                      @NonNull OutletFeedback.ReviewStatus status);
    }

    private final ReviewListener listener;
    private final List<FeedbackItem> items = new ArrayList<>();

    public FeedbackAdapter(@NonNull ReviewListener listener) {
        this.listener = listener;
    }

    public void setItems(@NonNull List<FeedbackItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemFeedbackBinding binding = ItemFeedbackBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemFeedbackBinding binding;
        private final ReviewListener listener;

        ViewHolder(@NonNull ItemFeedbackBinding binding, @NonNull ReviewListener listener) {
            super(binding.getRoot());
            this.binding = binding;
            this.listener = listener;
        }

        void bind(@NonNull FeedbackItem item) {
            binding.tvFeedbackLocationName.setText(item.getLocationName());
            binding.tvFeedbackType.setText(getTypeLabel(item.getType()));
            binding.tvFeedbackComment.setText(item.getComment());
            boolean hasComment = item.getComment() != null
                    && !item.getComment().trim().isEmpty();
            binding.tvFeedbackComment.setVisibility(hasComment ? View.VISIBLE : View.GONE);

            binding.btnFeedbackResolve.setEnabled(!item.isUpdating());
            binding.btnFeedbackDismiss.setEnabled(!item.isUpdating());
            binding.btnFeedbackResolve.setOnClickListener(v ->
                    listener.onReview(item, OutletFeedback.ReviewStatus.RESOLVED));
            binding.btnFeedbackDismiss.setOnClickListener(v ->
                    listener.onReview(item, OutletFeedback.ReviewStatus.DISMISSED));
        }

        @StringRes
        private int getTypeLabel(@Nullable OutletFeedback.Type type) {
            if (type == null) return R.string.feedback_type_unknown;
            switch (type) {
                case WORKING: return R.string.feedback_type_working;
                case NOT_WORKING: return R.string.feedback_type_not_working;
                case OUTLET_REMOVED: return R.string.feedback_type_removed;
                case WRONG_INFORMATION: return R.string.feedback_type_wrong_information;
                default: return R.string.feedback_type_unknown;
            }
        }

    }
}
