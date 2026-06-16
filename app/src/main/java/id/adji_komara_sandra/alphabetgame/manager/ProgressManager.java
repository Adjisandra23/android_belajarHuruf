package id.adji_komara_sandra.alphabetgame.manager;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Manager untuk menyimpan dan membaca progress level per kategori.
 * Menggunakan SharedPreferences — data tersimpan permanen di HP.
 *
 * Format key: "progress_{category}" → value: int (index level tertinggi yang sudah selesai)
 * Contoh: "progress_hewan" = 3 → level 1,2,3 sudah selesai, level 4 sedang aktif
 */
public class ProgressManager {

    private static final String PREF_NAME = "alphabet_game_progress";
    private final SharedPreferences prefs;

    public ProgressManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Tandai level tertentu sudah selesai.
     * @param category  key kategori, misal "hewan"
     * @param levelIndex index level yang selesai (0-based)
     */
    public void markLevelComplete(String category, int levelIndex) {
        int current = getHighestCompletedIndex(category);
        if (levelIndex > current) {
            prefs.edit().putInt("progress_" + category, levelIndex).apply();
        }
    }

    /**
     * Dapatkan index level tertinggi yang sudah selesai (0-based).
     * -1 berarti belum ada level yang selesai sama sekali.
     */
    public int getHighestCompletedIndex(String category) {
        return prefs.getInt("progress_" + category, -1);
    }

    /**
     * Cek apakah level tertentu sudah selesai.
     * @param category   key kategori
     * @param levelIndex index level (0-based)
     */
    public boolean isLevelCompleted(String category, int levelIndex) {
        return levelIndex <= getHighestCompletedIndex(category);
    }

    /**
     * Cek apakah level tertentu bisa dimainkan.
     * Level 0 (pertama) selalu bisa dimainkan.
     * Level berikutnya hanya bisa jika level sebelumnya sudah selesai.
     */
    public boolean isLevelUnlocked(String category, int levelIndex) {
        if (levelIndex == 0) return true;
        return levelIndex <= getHighestCompletedIndex(category) + 1;
    }

    /**
     * Dapatkan index level aktif (level yang sedang bisa dimainkan).
     * = index tertinggi yang sudah selesai + 1, tapi tidak melebihi total level.
     */
    public int getActiveLevelIndex(String category, int totalLevels) {
        int completed = getHighestCompletedIndex(category);
        int active    = completed + 1;
        return Math.min(active, totalLevels - 1);
    }

    /**
     * Reset progress kategori tertentu (untuk debug / fitur reset).
     */
    public void resetCategory(String category) {
        prefs.edit().remove("progress_" + category).apply();
    }

    /**
     * Reset semua progress.
     */
    public void resetAll() {
        prefs.edit().clear().apply();
    }
}
