package com.example.pocketly;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class TransactionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int VIEW_HEADER = 0;
    private static final int VIEW_ITEM = 1;

    public interface Listener {
        void onTransactionClick(Transaction transaction);
    }

    private static class Row {
        String dayLabel;
        long dayTotal;
        Transaction transaction;
    }

    private final List<Row> rows = new ArrayList<>();
    private final Listener listener;

    public TransactionAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<Transaction> list, boolean groupByDay) {
        rows.clear();
        Row header = null;
        String lastDate = null;
        for (Transaction t : list) {
            if (groupByDay && !t.date.equals(lastDate)) {
                header = new Row();
                header.dayLabel = dayLabel(t.date);
                rows.add(header);
                lastDate = t.date;
            }
            if (header != null) {
                header.dayTotal += t.signedAmount();
            }
            Row row = new Row();
            row.transaction = t;
            rows.add(row);
        }
        notifyDataSetChanged();
    }

    private static String dayLabel(String isoDate) {
        return HomeRepository.formatDateLabel(isoDate);
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).dayLabel != null ? VIEW_HEADER : VIEW_ITEM;
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == VIEW_HEADER) {
            return new HeaderHolder(inflater.inflate(R.layout.item_transaction_header, parent, false));
        }
        return new ItemHolder(inflater.inflate(R.layout.item_transaction, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Row row = rows.get(position);

        if (holder instanceof HeaderHolder) {
            HeaderHolder h = (HeaderHolder) holder;
            h.tvDayLabel.setText(row.dayLabel);
            h.tvDayTotal.setText(Money.formatSigned(row.dayTotal));
            h.tvDayTotal.setTextColor(h.itemView.getContext().getColor(
                    row.dayTotal >= 0 ? R.color.success_300 : R.color.error_300));
            return;
        }

        ItemHolder h = (ItemHolder) holder;
        Transaction t = row.transaction;

        int color = CategoryRepository.parseColor(t.categoryColor);
        h.ivCategoryIcon.setImageResource(CategoryRepository.getIconResId(t.categoryIcon));
        h.ivCategoryIcon.setImageTintList(ColorStateList.valueOf(color));
        h.ivCategoryIcon.setBackgroundTintList(
                ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 38)));

        h.tvCategoryName.setText(t.categoryName);

        String subtitle = t.walletName;
        if (t.note != null && !t.note.trim().isEmpty()) {
            subtitle = t.note.trim() + " · " + t.walletName;
        }
        h.tvSubtitle.setText(subtitle);

        h.tvAmount.setText(Money.formatSigned(t.signedAmount()));
        h.tvAmount.setTextColor(h.itemView.getContext().getColor(
                t.isIncome() ? R.color.success_300 : R.color.error_300));

        boolean hasImage = t.imagePath != null && !t.imagePath.isEmpty();
        h.tvHasReceipt.setVisibility(hasImage ? View.VISIBLE : View.GONE);

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onTransactionClick(t);
        });
    }

    static class HeaderHolder extends RecyclerView.ViewHolder {
        final TextView tvDayLabel;
        final TextView tvDayTotal;

        HeaderHolder(@NonNull View itemView) {
            super(itemView);
            tvDayLabel = itemView.findViewById(R.id.tvDayLabel);
            tvDayTotal = itemView.findViewById(R.id.tvDayTotal);
        }
    }

    static class ItemHolder extends RecyclerView.ViewHolder {
        final ImageView ivCategoryIcon;
        final TextView tvCategoryName;
        final TextView tvSubtitle;
        final TextView tvAmount;
        final TextView tvHasReceipt;

        ItemHolder(@NonNull View itemView) {
            super(itemView);
            ivCategoryIcon = itemView.findViewById(R.id.ivCategoryIcon);
            tvCategoryName = itemView.findViewById(R.id.tvCategoryName);
            tvSubtitle = itemView.findViewById(R.id.tvSubtitle);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvHasReceipt = itemView.findViewById(R.id.tvHasReceipt);
        }
    }
}
