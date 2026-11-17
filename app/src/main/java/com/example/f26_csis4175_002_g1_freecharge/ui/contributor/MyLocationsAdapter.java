package com.example.f26_csis4175_002_g1_freecharge.ui.contributor;

import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.databinding.ItemMyLocationBinding;
import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * RecyclerView adapter for the contributor's own locations (MyLocationsFragment).
 * Kept separate from the Finder's LocationAdapter (DESIGN.md 11.4).
 *
 * ListAdapter + DiffUtil re-binds only the rows that changed in each Firestore snapshot.
 */
public class MyLocationsAdapter
        extends ListAdapter<ChargingLocation, MyLocationsAdapter.ViewHolder> {

    // Payload for "only the pending-report count changed", so the whole row is not re-bound.
    private static final Object PAYLOAD_PENDING_COUNT = new Object();

    /** Row button callbacks. Implemented by MyLocationsFragment. */
    public interface OnLocationActionListener {
        void onEditClick(@NonNull ChargingLocation location);

        void onDeleteClick(@NonNull ChargingLocation location);
    }

    @NonNull
    private final OnLocationActionListener listener;

    // locationId -> number of PENDING feedback documents
    @NonNull
    private Map<String, Integer> pendingCounts = Collections.emptyMap();

    public MyLocationsAdapter(@NonNull OnLocationActionListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    /** Replaces the pending-report counts and refreshes only that label in each row. */
    public void setPendingCounts(@NonNull Map<String, Integer> counts) {
        pendingCounts = new HashMap<>(counts);
        notifyItemRangeChanged(0, getItemCount(), PAYLOAD_PENDING_COUNT);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMyLocationBinding binding = ItemMyLocationBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ChargingLocation location = getItem(position);
        holder.bind(location, pendingCountFor(location));
    }

    // Called with payloads from setPendingCounts(); falls back to a full bind otherwise.
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        if (payloads.contains(PAYLOAD_PENDING_COUNT)) {
            holder.bindPendingCount(pendingCountFor(getItem(position)));
        } else {
            super.onBindViewHolder(holder, position, payloads);
        }
    }

    private int pendingCountFor(@NonNull ChargingLocation location) {
        Integer count = pendingCounts.get(location.getId());
        return count == null ? 0 : count;
    }

    /*
     * ViewHolder
     */
    static class ViewHolder extends RecyclerView.ViewHolder {
        @NonNull
        private final ItemMyLocationBinding binding;
        @NonNull
        private final OnLocationActionListener listener;

        ViewHolder(@NonNull ItemMyLocationBinding binding,
                   @NonNull OnLocationActionListener listener) {
            super(binding.getRoot());
            this.binding = binding;
            this.listener = listener;
        }

        void bind(@NonNull ChargingLocation location, int pendingCount) {
            binding.tvPlaceName.setText(location.getPlaceName());
            binding.tvAddress.setText(location.getAddress());
            binding.tvStatus.setText(location.isAvailable()
                    ? R.string.contributor_status_available
                    : R.string.contributor_status_unavailable);
            bindPendingCount(pendingCount);

            // Set on every bind so the listeners always receive the current item.
            binding.btnEdit.setOnClickListener(v -> listener.onEditClick(location));
            binding.btnDelete.setOnClickListener(v -> listener.onDeleteClick(location));
        }

        void bindPendingCount(int pendingCount) {
            if (pendingCount == 0) {
                // English plurals have no "zero" form, so 0 uses its own string.
                binding.tvPendingReports.setText(R.string.contributor_no_pending_reports);
            } else {
                Resources res = binding.getRoot().getResources();
                binding.tvPendingReports.setText(res.getQuantityString(
                        R.plurals.contributor_pending_reports_count, pendingCount, pendingCount));
            }
        }
    }

    /*
     * DiffUtil
     */
    private static final DiffUtil.ItemCallback<ChargingLocation> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<ChargingLocation>() {
                @Override
                public boolean areItemsTheSame(@NonNull ChargingLocation oldItem,
                                               @NonNull ChargingLocation newItem) {
                    return Objects.equals(oldItem.getId(), newItem.getId());
                }

                // Compare only the fields this row displays.
                @Override
                public boolean areContentsTheSame(@NonNull ChargingLocation oldItem,
                                                  @NonNull ChargingLocation newItem) {
                    return Objects.equals(oldItem.getPlaceName(), newItem.getPlaceName())
                            && Objects.equals(oldItem.getAddress(), newItem.getAddress())
                            && oldItem.isAvailable() == newItem.isAvailable();
                }
            };
}