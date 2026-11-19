package com.example.f26_csis4175_002_g1_freecharge.ui.finder;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.f26_csis4175_002_g1_freecharge.R;
import com.example.f26_csis4175_002_g1_freecharge.databinding.ItemLocationBinding;
import com.example.f26_csis4175_002_g1_freecharge.model.ChargingLocation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class LocationAdapter extends RecyclerView.Adapter<LocationAdapter.ViewHolder> {
    public interface FavoriteListener {
        void onToggle(@NonNull String locationId);
    }

    public interface LocationListener {
        void onOpen(@NonNull String locationId);
    }

    private final FavoriteListener favoriteListener;
    private final LocationListener locationListener;
    private final List<ChargingLocation> items = new ArrayList<>();
    private final Set<String> favoriteIds = new HashSet<>();

    public LocationAdapter(@NonNull FavoriteListener favoriteListener,
                           @NonNull LocationListener locationListener) {
        this.favoriteListener = favoriteListener;
        this.locationListener = locationListener;
    }

    /** Replaces the displayed locations and refreshes their favourite stars. */
    public void setItems(@NonNull List<ChargingLocation> newItems,
                             @NonNull Set<String> newFavoriteIds) {
        items.clear();
        items.addAll(newItems);
        favoriteIds.clear();
        favoriteIds.addAll(newFavoriteIds);
        notifyDataSetChanged();
    }


    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemLocationBinding binding = ItemLocationBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding, favoriteListener, locationListener);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ChargingLocation item = items.get(position);
        holder.bind(item, favoriteIds.contains(item.getId()));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemLocationBinding binding;
        private final FavoriteListener listener;

        private final LocationListener locationListener;

        ViewHolder(@NonNull ItemLocationBinding binding, @NonNull FavoriteListener listener,
                   @NonNull LocationListener locationListener) {
            super(binding.getRoot());
            this.binding = binding;
            this.listener = listener;
            this.locationListener = locationListener;
        }

        void bind(@NonNull ChargingLocation item, boolean favorite) {
            binding.getRoot().setOnClickListener(v -> locationListener.onOpen(item.getId()));
            binding.tvName.setText(item.getPlaceName());
            binding.tvAddress.setText(item.getAddress());
            binding.tvNeighbourhood.setText(item.getNeighbourhood());
            binding.tvSeat.setText(item.getHasSeat()
                    ? R.string.finder_seat_yes : R.string.finder_seat_no);
            binding.tvAvailability.setText(item.isAvailable()
                    ? R.string.finder_available : R.string.finder_unavailable);
            binding.btnFavorite.setText(favorite
                    ? R.string.finder_star_on : R.string.finder_star_off);
            binding.btnFavorite.setContentDescription(binding.getRoot().getContext().getString(
                    favorite ? R.string.finder_remove_favorite : R.string.finder_add_favorite,
                    item.getPlaceName()));
            binding.btnFavorite.setOnClickListener(v -> listener.onToggle(item.getId()));
        }
    }
}
