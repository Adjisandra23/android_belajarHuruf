package id.adji_komara_sandra.alphabetgame.manager;

import android.graphics.Rect;
import android.view.View;
import android.util.Log;

import java.util.List;

/**
 * Manager untuk mengelola deteksi tabrakan (collision detection) antara
 * huruf yang di-drag dengan slot-slot yang tersedia.
 *
 * Logika:
 * - Saat huruf dilepas, cek apakah posisi huruf berada di atas slot manapun
 * - Jika ya, kembalikan index slot tersebut
 * - Validasi huruf: cek apakah huruf cocok dengan huruf yang dibutuhkan slot tersebut
 *
 * Catatan penting:
 * - Validasi berdasarkan HURUF, bukan ID objek
 * - Kata "MAKAN" memiliki 2 huruf A → huruf A manapun bisa masuk ke slot A manapun
 */
public class CollisionManager {

    private static final String TAG = "CollisionManager";

    // Persentase overlap minimum agar dianggap berhasil masuk slot
    // 0.3 = 30% area huruf harus overlap dengan slot
    private static final float OVERLAP_THRESHOLD = 0.3f;

    /**
     * Deteksi apakah view huruf yang sedang di-drag berada di atas salah satu slot.
     *
     * @param draggingView View huruf yang sedang di-drag
     * @param slotViews List of slot views
     * @return index slot yang berhasil di-drop (-1 jika tidak ada)
     */
    public int findTargetSlot(View draggingView, List<View> slotViews) {
        if (draggingView == null || slotViews == null || slotViews.isEmpty()) {
            return -1;
        }

        Rect dragRect = getViewRectOnScreen(draggingView);

        int bestSlotIndex = -1;
        float bestOverlapArea = 0f;

        for (int i = 0; i < slotViews.size(); i++) {
            View slotView = slotViews.get(i);
            if (slotView == null) continue;

            Rect slotRect = getViewRectOnScreen(slotView);

            // Hitung area overlap antara huruf dan slot
            float overlapArea = calculateOverlapArea(dragRect, slotRect);
            float dragArea = dragRect.width() * dragRect.height();

            if (dragArea <= 0) continue;

            float overlapRatio = overlapArea / dragArea;

            Log.d(TAG, "Slot " + i + " overlap ratio: " + overlapRatio);

            // Pilih slot dengan overlap terbesar yang melebihi threshold
            if (overlapRatio >= OVERLAP_THRESHOLD && overlapArea > bestOverlapArea) {
                bestOverlapArea = overlapArea;
                bestSlotIndex = i;
            }
        }

        if (bestSlotIndex >= 0) {
            Log.d(TAG, "Target slot ditemukan: index " + bestSlotIndex);
        } else {
            Log.d(TAG, "Tidak ada target slot yang cocok");
        }

        return bestSlotIndex;
    }

    /**
     * Validasi apakah huruf yang di-drag cocok dengan huruf yang dibutuhkan slot.
     *
     * PENTING: Validasi berdasarkan KARAKTER HURUF, bukan ID objek.
     * Ini berarti kata "MAKAN" dengan 2 huruf A:
     * - Huruf A pertama bisa masuk ke slot ke-2 (A) atau slot ke-4 (A)
     * - Huruf A mana pun bisa mengisi slot A mana pun
     *
     * @param droppedLetter huruf yang di-drop (char, misal 'M')
     * @param slotIndex index slot target
     * @param targetWord kata target (misal "MAKAN")
     * @param filledSlots array boolean, true jika slot sudah terisi
     * @return true jika huruf cocok dan slot masih kosong
     */
    public boolean isValidDrop(char droppedLetter, int slotIndex,
                                String targetWord, boolean[] filledSlots) {
        if (targetWord == null || slotIndex < 0 || slotIndex >= targetWord.length()) {
            return false;
        }

        // Cek apakah slot sudah terisi
        if (filledSlots != null && filledSlots[slotIndex]) {
            Log.d(TAG, "Slot " + slotIndex + " sudah terisi");
            return false;
        }

        // Cek apakah huruf yang di-drop cocok dengan huruf target di slot ini
        char targetLetter = targetWord.charAt(slotIndex);
        boolean isMatch = (droppedLetter == targetLetter);

        Log.d(TAG, "Validasi: dropped='" + droppedLetter +
                "' target='" + targetLetter +
                "' slot=" + slotIndex +
                " match=" + isMatch);

        return isMatch;
    }

    /**
     * Cek apakah semua slot sudah terisi dengan benar.
     *
     * @param filledSlots array boolean status slot
     * @return true jika semua slot terisi
     */
    public boolean isWordComplete(boolean[] filledSlots) {
        if (filledSlots == null || filledSlots.length == 0) return false;

        for (boolean filled : filledSlots) {
            if (!filled) return false;
        }
        return true;
    }

    /**
     * Mendapatkan Rect posisi absolut view di layar.
     * Menggunakan getLocationOnScreen agar konsisten meski ada scrolling.
     */
    private Rect getViewRectOnScreen(View view) {
        int[] location = new int[2];
        view.getLocationOnScreen(location);
        return new Rect(
                location[0],
                location[1],
                location[0] + view.getWidth(),
                location[1] + view.getHeight()
        );
    }

    /**
     * Hitung luas area overlap antara dua Rect.
     *
     * @return luas area overlap dalam piksel kuadrat (0 jika tidak overlap)
     */
    private float calculateOverlapArea(Rect rect1, Rect rect2) {
        int overlapLeft = Math.max(rect1.left, rect2.left);
        int overlapTop = Math.max(rect1.top, rect2.top);
        int overlapRight = Math.min(rect1.right, rect2.right);
        int overlapBottom = Math.min(rect1.bottom, rect2.bottom);

        int overlapWidth = overlapRight - overlapLeft;
        int overlapHeight = overlapBottom - overlapTop;

        if (overlapWidth <= 0 || overlapHeight <= 0) {
            return 0f;
        }

        return overlapWidth * overlapHeight;
    }
}
