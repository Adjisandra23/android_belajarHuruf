package id.adji_komara_sandra.alphabetgame;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import id.adji_komara_sandra.alphabetgame.manager.LevelManager;
import id.adji_komara_sandra.alphabetgame.manager.ProgressManager;
import id.adji_komara_sandra.alphabetgame.model.CategoryModel;
import id.adji_komara_sandra.alphabetgame.model.LevelModel;

import java.util.List;

public class CategoryActivity extends AppCompatActivity {

    // Warna tema per kategori
    private static final int[] CARD_COLORS = {
            0xFFE8F4FD, 0xFFFFF3E0, 0xFFE8F5E9, 0xFFFCE4EC,
            0xFFF3E5F5, 0xFFE0F7FA,
    };
    private static final int[] EMOJI_BG_COLORS = {
            0xFFBBDEFB, 0xFFFFCC80, 0xFFA5D6A7, 0xFFF48FB1,
            0xFFCE93D8, 0xFF80DEEA,
    };
    private static final int[] PROGRESS_BAR_COLORS = {
            0xFF4D96FF, 0xFFFF9F43, 0xFF6BCB77, 0xFFFF6B6B,
            0xFFA29BFE, 0xFF48DBFB,
    };

    // Warna tombol level
    private static final int COLOR_COMPLETED = 0xFF4ADE80; // hijau
    private static final int COLOR_ACTIVE    = 0xFF4D96FF; // biru
    private static final int COLOR_LOCKED    = 0xFFD1D5DB; // abu-abu

    private LevelManager    levelManager;
    private ProgressManager progressManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category);
        levelManager    = new LevelManager(this);
        progressManager = new ProgressManager(this);
        buildCategoryList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh tampilan setiap kembali dari game (progress mungkin bertambah)
        LinearLayout layout = findViewById(R.id.layout_categories);
        layout.removeAllViews();
        buildCategoryList();
    }

    // ── Build UI ──────────────────────────────────────────────────────────────

    private void buildCategoryList() {
        LinearLayout        layout     = findViewById(R.id.layout_categories);
        List<CategoryModel> categories = levelManager.getCategories();

        for (int i = 0; i < categories.size(); i++) {
            CategoryModel cat   = categories.get(i);
            int           idx   = i % CARD_COLORS.length;
            String        catKey = cat.getCategory();
            int           total  = cat.getTotalLevels();
            int           completed = progressManager.getHighestCompletedIndex(catKey) + 1;
            // completed = jumlah level yang sudah selesai (1-based count)

            View cardView = getLayoutInflater().inflate(
                    R.layout.item_category, layout, false);

            // Warna kartu
            ((CardView) cardView).setCardBackgroundColor(CARD_COLORS[idx]);

            // Emoji kategori
            TextView tvEmoji = cardView.findViewById(R.id.tv_category_emoji);
            tvEmoji.setText(cat.getCategoryEmoji());
            tvEmoji.setBackgroundColor(EMOJI_BG_COLORS[idx]);

            // Nama kategori
            TextView tvName = cardView.findViewById(R.id.tv_category_name);
            tvName.setText(cat.getCategoryLabel());

            // Teks progress "3 / 10 selesai"
            TextView tvProgressText = cardView.findViewById(R.id.tv_category_progress_text);
            tvProgressText.setText(completed + " / " + total + " selesai");

            // Progress bar
            View progressFill = cardView.findViewById(R.id.progress_bar_fill);
            float pct = total > 0 ? (float) completed / total : 0f;
            // Set lebar bar setelah layout selesai
            progressFill.post(() -> {
                int parentWidth = ((View) progressFill.getParent()).getWidth();
                ViewGroup.LayoutParams lp = progressFill.getLayoutParams();
                lp.width = (int)(parentWidth * pct);
                progressFill.setLayoutParams(lp);
                progressFill.setBackgroundColor(PROGRESS_BAR_COLORS[idx]);
            });

            // Grid tombol level
            LinearLayout levelGrid = cardView.findViewById(R.id.layout_level_grid);
            buildLevelGrid(levelGrid, cat, catKey, idx);

            layout.addView(cardView);
        }
    }

    /**
     * Buat tombol level kecil di dalam kartu kategori.
     * Setiap baris maksimal 5 tombol.
     */
    private void buildLevelGrid(LinearLayout grid, CategoryModel cat,
                                String catKey, int colorIdx) {
        List<LevelModel> levels  = cat.getLevels();
        int              total   = levels.size();
        int              perRow  = 5;
        int              rowCount = (int) Math.ceil((double) total / perRow);

        grid.setOrientation(LinearLayout.VERTICAL);

        int lvlIdx = 0;
        for (int row = 0; row < rowCount; row++) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.setMargins(0, 0, 0, 0);
            rowLayout.setLayoutParams(rowLp);

            int inRow = Math.min(perRow, total - row * perRow);
            for (int col = 0; col < inRow; col++) {
                LevelModel level      = levels.get(lvlIdx);
                boolean    completed  = progressManager.isLevelCompleted(catKey, lvlIdx);
                boolean    unlocked   = progressManager.isLevelUnlocked(catKey, lvlIdx);
                final int  finalIdx   = lvlIdx;

                View btnView = getLayoutInflater().inflate(
                        R.layout.item_level_button, rowLayout, false);

                TextView tvNum  = btnView.findViewById(R.id.tv_level_num);
                TextView tvLock = btnView.findViewById(R.id.tv_lock_icon);

                if (completed) {
                    // ✓ Selesai — hijau dengan centang
                    tvNum.setText("✓");
                    tvNum.setBackgroundColor(COLOR_COMPLETED);
                    tvNum.setTextColor(0xFFFFFFFF);
                    tvLock.setVisibility(View.GONE);
                } else if (unlocked) {
                    // ▶ Aktif — biru dengan nomor level
                    tvNum.setText(String.valueOf(level.getLevel()));
                    tvNum.setBackgroundColor(COLOR_ACTIVE);
                    tvNum.setTextColor(0xFFFFFFFF);
                    tvLock.setVisibility(View.GONE);
                } else {
                    // 🔒 Terkunci — abu-abu dengan ikon kunci
                    tvNum.setText("");
                    tvNum.setBackgroundColor(COLOR_LOCKED);
                    tvLock.setVisibility(View.VISIBLE);
                }

                // Klik tombol level
                btnView.setOnClickListener(v -> {
                    if (!progressManager.isLevelUnlocked(catKey, finalIdx)) {
                        // Terkunci — tampilkan pesan
                        Toast.makeText(this,
                                "🔒 Selesaikan level sebelumnya dulu!",
                                Toast.LENGTH_SHORT).show();
                        // Animasi guncang tombol
                        shakeView(btnView);
                        return;
                    }
                    // Buka game dengan kategori + level index yang dipilih
                    Intent intent = new Intent(this, MainActivity.class);
                    intent.putExtra("category", catKey);
                    intent.putExtra("level_index", finalIdx);
                    startActivity(intent);
                });

                rowLayout.addView(btnView);
                lvlIdx++;
            }
            grid.addView(rowLayout);
        }
    }

    /**
     * Animasi guncang pada tombol level terkunci.
     */
    private void shakeView(View view) {
        view.animate()
                .translationX(-10f).setDuration(60)
                .withEndAction(() -> view.animate()
                        .translationX(10f).setDuration(60)
                        .withEndAction(() -> view.animate()
                                .translationX(-8f).setDuration(50)
                                .withEndAction(() -> view.animate()
                                        .translationX(0f).setDuration(50).start())
                                .start())
                        .start())
                .start();
    }
}