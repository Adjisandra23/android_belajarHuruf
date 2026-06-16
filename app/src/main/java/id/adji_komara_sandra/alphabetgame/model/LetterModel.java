package id.adji_komara_sandra.alphabetgame.model;

/**
 * Model untuk merepresentasikan satu huruf dalam game.
 * Menyimpan karakter huruf, posisi asal, dan status huruf.
 */
public class LetterModel {

    private char letter;          // Karakter huruf, misal 'M', 'A', 'K'
    private int originalIndex;    // Index posisi asli di area huruf bawah
    private boolean isPlaced;     // Apakah huruf sudah ditempatkan di slot
    private int placedSlotIndex;  // Index slot tempat huruf ini ditempatkan (-1 jika belum)

    public LetterModel(char letter, int originalIndex) {
        this.letter = letter;
        this.originalIndex = originalIndex;
        this.isPlaced = false;
        this.placedSlotIndex = -1;
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public char getLetter() {
        return letter;
    }

    public int getOriginalIndex() {
        return originalIndex;
    }

    public boolean isPlaced() {
        return isPlaced;
    }

    public int getPlacedSlotIndex() {
        return placedSlotIndex;
    }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void setPlaced(boolean placed) {
        isPlaced = placed;
    }

    public void setPlacedSlotIndex(int placedSlotIndex) {
        this.placedSlotIndex = placedSlotIndex;
    }

    /**
     * Reset huruf ke kondisi belum ditempatkan.
     * Dipanggil saat huruf dikembalikan ke posisi semula karena salah.
     */
    public void reset() {
        this.isPlaced = false;
        this.placedSlotIndex = -1;
    }

    @Override
    public String toString() {
        return "LetterModel{" +
                "letter=" + letter +
                ", originalIndex=" + originalIndex +
                ", isPlaced=" + isPlaced +
                ", placedSlotIndex=" + placedSlotIndex +
                '}';
    }
}
