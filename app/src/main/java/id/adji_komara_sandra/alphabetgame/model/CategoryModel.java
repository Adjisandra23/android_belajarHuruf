package id.adji_komara_sandra.alphabetgame.model;

import java.util.List;

public class CategoryModel {
    private String          category;
    private String          categoryLabel;
    private String          categoryEmoji;
    private List<LevelModel> levels;

    public CategoryModel(String category, String categoryLabel,
                         String categoryEmoji, List<LevelModel> levels) {
        this.category      = category;
        this.categoryLabel = categoryLabel;
        this.categoryEmoji = categoryEmoji;
        this.levels        = levels;
    }

    public String           getCategory()      { return category; }
    public String           getCategoryLabel() { return categoryLabel; }
    public String           getCategoryEmoji() { return categoryEmoji; }
    public List<LevelModel> getLevels()        { return levels; }
    public int              getTotalLevels()   { return levels != null ? levels.size() : 0; }
}