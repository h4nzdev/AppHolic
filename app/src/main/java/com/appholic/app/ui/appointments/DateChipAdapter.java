package com.appholic.app.ui.appointments;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.appholic.app.R;
import com.appholic.app.databinding.ItemDateChipBinding;
import com.appholic.app.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class DateChipAdapter extends RecyclerView.Adapter<DateChipAdapter.DateViewHolder> {

    public interface OnDateClickListener {
        void onDateClick(long dateMillis);
    }

    public interface DotProvider {
        boolean hasDot(long dateMillis);
    }

    public interface EnabledProvider {
        boolean isEnabled(long dateMillis);
    }

    private final List<Long> dates = new ArrayList<>();
    private final OnDateClickListener listener;
    private final DotProvider dotProvider;
    private EnabledProvider enabledProvider;
    private long selectedDateMillis = -1L;

    public DateChipAdapter(List<Long> dates, OnDateClickListener listener, DotProvider dotProvider) {
        this.dates.addAll(dates);
        this.listener = listener;
        this.dotProvider = dotProvider;
    }

    public void setEnabledProvider(EnabledProvider enabledProvider) {
        this.enabledProvider = enabledProvider;
        notifyDataSetChanged();
    }

    public void setSelectedDateMillis(long selectedDateMillis) {
        this.selectedDateMillis = selectedDateMillis;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DateViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemDateChipBinding binding = ItemDateChipBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new DateViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull DateViewHolder holder, int position) {
        long dateMillis = dates.get(position);
        boolean isEnabled = enabledProvider == null || enabledProvider.isEnabled(dateMillis);
        boolean isSelected = isEnabled && selectedDateMillis != -1L
                && DateUtils.isSameDay(dateMillis, selectedDateMillis);
        boolean showDot = dotProvider != null && dotProvider.hasDot(dateMillis);
        holder.bind(dateMillis, isSelected, showDot, isEnabled);
    }

    @Override
    public int getItemCount() {
        return dates.size();
    }

    class DateViewHolder extends RecyclerView.ViewHolder {
        private final ItemDateChipBinding binding;

        DateViewHolder(ItemDateChipBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(long dateMillis, boolean isSelected, boolean showDot, boolean isEnabled) {
            Context context = binding.getRoot().getContext();
            binding.tvDateDay.setText(DateUtils.formatDayLabel(dateMillis));
            binding.tvDateNumber.setText(DateUtils.formatDayNumber(dateMillis));
            binding.tvDateMonth.setText(DateUtils.formatMonth(dateMillis));
            binding.dotDateIndicator.setVisibility(showDot ? View.VISIBLE : View.INVISIBLE);

            binding.cardDate.setEnabled(isEnabled);
            binding.cardDate.setAlpha(isEnabled ? 1.0f : 0.4f);

            if (!isEnabled) {
                binding.cardDate.setCardBackgroundColor(
                        ContextCompat.getColor(context, R.color.badge_cancelled_bg));
                binding.cardDate.setStrokeColor(
                        ContextCompat.getColor(context, R.color.border_slate));
                int secondary = ContextCompat.getColor(context, R.color.text_secondary);
                binding.tvDateDay.setTextColor(secondary);
                binding.tvDateNumber.setTextColor(secondary);
                binding.tvDateMonth.setTextColor(secondary);
            } else if (isSelected) {
                binding.cardDate.setCardBackgroundColor(
                        ContextCompat.getColor(context, R.color.brand_teal));
                binding.cardDate.setStrokeColor(
                        ContextCompat.getColor(context, R.color.brand_teal));
                int white = ContextCompat.getColor(context, R.color.white);
                binding.tvDateDay.setTextColor(white);
                binding.tvDateNumber.setTextColor(white);
                binding.tvDateMonth.setTextColor(white);
            } else {
                binding.cardDate.setCardBackgroundColor(
                        ContextCompat.getColor(context, R.color.surface_card));
                binding.cardDate.setStrokeColor(
                        ContextCompat.getColor(context, R.color.border_slate));
                int secondary = ContextCompat.getColor(context, R.color.text_secondary);
                int primary = ContextCompat.getColor(context, R.color.text_primary);
                binding.tvDateDay.setTextColor(secondary);
                binding.tvDateNumber.setTextColor(primary);
                binding.tvDateMonth.setTextColor(secondary);
            }

            binding.cardDate.setOnClickListener(v -> {
                if (isEnabled && listener != null) {
                    listener.onDateClick(dateMillis);
                }
            });
        }
    }
}
