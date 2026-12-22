package com.example.pocketly;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.ColorUtils;

public class TransactionDetailActivity extends AppCompatActivity {
    private TransactionRepository repository;
    private int userId;
    private int transactionId;
    private Transaction transaction;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_detail);

        repository = new TransactionRepository(this);
        userId = CategoryRepository.resolveUserId(this);
        transactionId = getIntent().getIntExtra(TransactionEditActivity.EXTRA_TRANSACTION_ID, -1);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnEdit).setOnClickListener(v -> {
            Intent intent = new Intent(this, TransactionEditActivity.class);
            intent.putExtra(TransactionEditActivity.EXTRA_TRANSACTION_ID, transactionId);
            startActivity(intent);
        });

        findViewById(R.id.btnDelete).setOnClickListener(v -> confirmDelete());
    }

    @Override
    protected void onResume() {
        super.onResume();
        transaction = repository.getById(transactionId, userId);
        if (transaction == null) {
            Toast.makeText(this, R.string.tx_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        showTransaction();
    }

    private void showTransaction() {
        ImageView ivIcon = findViewById(R.id.ivCategoryIcon);
        int color = CategoryRepository.parseColor(transaction.categoryColor);
        ivIcon.setImageResource(CategoryRepository.getIconResId(transaction.categoryIcon));
        ivIcon.setImageTintList(ColorStateList.valueOf(color));
        ivIcon.setBackgroundTintList(ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 38)));

        TextView tvAmount = findViewById(R.id.tvAmount);
        tvAmount.setText(Money.formatSigned(transaction.signedAmount()));
        tvAmount.setTextColor(getColor(transaction.isIncome() ? R.color.success_300 : R.color.error_300));

        ((TextView) findViewById(R.id.tvCategoryName)).setText(transaction.categoryName);
        ((TextView) findViewById(R.id.tvType)).setText(transaction.isIncome()
                ? R.string.tx_type_income : R.string.tx_type_expense);
        ((TextView) findViewById(R.id.tvWallet)).setText(transaction.walletName);
        ((TextView) findViewById(R.id.tvDate)).setText(
                TransactionEditActivity.toDisplayDate(transaction.date));

        TextView tvNote = findViewById(R.id.tvNote);
        if (transaction.note == null || transaction.note.trim().isEmpty()) {
            tvNote.setText(R.string.tx_no_note);
        } else {
            tvNote.setText(transaction.note);
        }

        TextView tvReceiptLabel = findViewById(R.id.tvReceiptLabel);
        ImageView ivReceipt = findViewById(R.id.ivReceipt);
        Bitmap bitmap = TransactionEditActivity.loadBitmap(transaction.imagePath, 800);
        if (bitmap == null) {
            tvReceiptLabel.setVisibility(View.GONE);
            ivReceipt.setVisibility(View.GONE);
        } else {
            tvReceiptLabel.setVisibility(View.VISIBLE);
            ivReceipt.setVisibility(View.VISIBLE);
            ivReceipt.setImageBitmap(bitmap);
            ivReceipt.setOnClickListener(v ->
                    TransactionEditActivity.showFullImage(this, transaction.imagePath));
        }
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.tx_delete)
                .setMessage(getString(R.string.tx_delete_confirm,
                        Money.format(transaction.amount), transaction.categoryName))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.tx_delete, (dialog, which) -> {
                    repository.delete(transactionId, userId);
                    Toast.makeText(this, R.string.tx_deleted, Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                })
                .show();
    }
}
