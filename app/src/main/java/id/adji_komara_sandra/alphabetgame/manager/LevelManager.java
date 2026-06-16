package id.adji_komara_sandra.alphabetgame.manager;

import android.content.Context;
import android.util.Log;

import id.adji_komara_sandra.alphabetgame.model.CategoryModel;
import id.adji_komara_sandra.alphabetgame.model.LevelModel;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class LevelManager {

    private static final String TAG        = "LevelManager";
    private static final String WORDS_FILE = "words.json";

    private List<LevelModel>    levels;
    private List<CategoryModel> categories;
    private int                 currentLevelIndex = 0;
    private String              selectedCategory  = null;
    private Context             context;

    public LevelManager(Context context) {
        this.context    = context;
        this.levels     = new ArrayList<>();
        this.categories = new ArrayList<>();
        loadCategories();
    }

    // ── Pilih kategori ────────────────────────────────────────────────────────

    public void selectCategory(String categoryKey) {
        selectedCategory  = categoryKey;
        currentLevelIndex = 0;
        levels.clear();
        for (CategoryModel cat : categories) {
            if (cat.getCategory().equals(categoryKey)) {
                levels.addAll(cat.getLevels());
                break;
            }
        }
        Log.d(TAG, "Kategori: " + categoryKey + ", total: " + levels.size());
    }

    /**
     * Set level awal berdasarkan index (0-based).
     * Dipanggil dari MainActivity saat menerima extra "start_level_index".
     */
    public void setStartLevelIndex(int index) {
        if (index >= 0 && index < levels.size()) {
            currentLevelIndex = index;
            Log.d(TAG, "Start dari index: " + index + " → level " + (index + 1));
        }
    }

    // ── Navigation ────────────────────────────────────────────────────────────

    public LevelModel getCurrentLevel() {
        if (levels.isEmpty() || currentLevelIndex >= levels.size()) return null;
        return levels.get(currentLevelIndex);
    }

    public boolean moveToNextLevel() {
        if (currentLevelIndex < levels.size() - 1) {
            currentLevelIndex++;
            return true;
        }
        return false;
    }

    public void resetToFirstLevel()      { currentLevelIndex = 0; }
    public boolean hasNextLevel()        { return currentLevelIndex < levels.size() - 1; }
    public int getCurrentLevelNumber()   {
        LevelModel cur = getCurrentLevel();
        return cur != null ? cur.getLevel() : 1;
    }
    public int getTotalLevels()          { return levels.size(); }
    public String getSelectedCategory()  { return selectedCategory; }
    /**
     * Lompat langsung ke level index tertentu.
     * Dipanggil saat user memilih level dari CategoryActivity.
     */
    public void jumpToLevel(int index) {
        if (index >= 0 && index < levels.size()) {
            currentLevelIndex = index;
        }
    }

    /**
     * Dapatkan index level saat ini (0-based).
     * Digunakan oleh ProgressManager untuk menyimpan progress.
     */
    public int getCurrentLevelIndex() {
        return currentLevelIndex;
    }

    public List<CategoryModel> getCategories() { return categories; }

    // ── Load JSON ─────────────────────────────────────────────────────────────

    private void loadCategories() {
        try {
            String json = readJson();
            if (json == null) { loadDefault(); return; }

            JSONArray arr = new JSONArray(json);
            categories.clear();

            for (int i = 0; i < arr.length(); i++) {
                JSONObject catObj    = arr.getJSONObject(i);
                String category      = catObj.getString("category");
                String categoryLabel = catObj.getString("category_label");
                String categoryEmoji = catObj.getString("category_emoji");
                JSONArray levelsArr  = catObj.getJSONArray("levels");

                List<LevelModel> lvls = new ArrayList<>();
                for (int j = 0; j < levelsArr.length(); j++) {
                    JSONObject lv = levelsArr.getJSONObject(j);
                    lvls.add(new LevelModel(
                            lv.getInt("level"),
                            lv.getString("word").toUpperCase(),
                            lv.getString("emoji"),
                            category
                    ));
                }
                categories.add(new CategoryModel(category, categoryLabel, categoryEmoji, lvls));
            }

            if (!categories.isEmpty()) selectCategory(categories.get(0).getCategory());

        } catch (Exception e) {
            Log.e(TAG, "Error: " + e.getMessage());
            loadDefault();
        }
    }

    private String readJson() {
        try {
            InputStream is  = context.getAssets().open(WORDS_FILE);
            byte[]      buf = new byte[is.available()];
            is.read(buf);
            is.close();
            return new String(buf, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    private void loadDefault() {
        categories.clear();
        List<LevelModel> lvls = new ArrayList<>();
        lvls.add(new LevelModel(1, "MAKAN",   "🍚", "default"));
        lvls.add(new LevelModel(2, "MINUM",   "🥛", "default"));
        lvls.add(new LevelModel(3, "BUKU",    "📚", "default"));
        lvls.add(new LevelModel(4, "RUMAH",   "🏠", "default"));
        lvls.add(new LevelModel(5, "SEKOLAH", "🏫", "default"));
        categories.add(new CategoryModel("default", "Umum", "⭐", lvls));
        selectCategory("default");
    }
}