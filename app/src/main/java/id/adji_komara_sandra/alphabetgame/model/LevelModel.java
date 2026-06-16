package id.adji_komara_sandra.alphabetgame.model;

public class LevelModel {
    private int    level;
    private String word;
    private String emoji;
    private String category;

    public LevelModel(int level, String word, String emoji, String category) {
        this.level    = level;
        this.word     = word != null ? word.toUpperCase() : "";
        this.emoji    = emoji != null ? emoji : "⭐";
        this.category = category != null ? category : "";
    }

    public int    getLevel()      { return level; }
    public String getWord()       { return word; }
    public String getEmoji()      { return emoji; }
    public String getCategory()   { return category; }
    public int    getWordLength() { return word.length(); }
    public char   getLetterAt(int i) {
        return (i >= 0 && i < word.length()) ? word.charAt(i) : ' ';
    }
}