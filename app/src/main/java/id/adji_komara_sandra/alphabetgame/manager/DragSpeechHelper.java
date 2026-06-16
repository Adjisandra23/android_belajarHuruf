package id.adji_komara_sandra.alphabetgame.manager;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

/**
 * Helper untuk mengelola TTS berulang saat huruf sedang di-drag.
 *
 * Saat anak menyeret huruf, nama huruf tersebut akan diucapkan setiap 1 detik
 * secara berulang hingga drag selesai. Ini membantu anak mengasosiasikan
 * simbol huruf dengan bunyinya.
 *
 * Cara pakai:
 *   helper.startDragSpeech('M');   // saat drag dimulai
 *   helper.stopDragSpeech();       // saat drag selesai
 */
public class DragSpeechHelper {

    private static final String TAG = "DragSpeechHelper";
    private static final long SPEECH_INTERVAL_MS = 1000L; // Ucapkan setiap 1 detik

    private Handler handler;
    private Runnable speechRunnable;
    private TTSManager ttsManager;
    private char currentLetter;
    private boolean isRunning = false;

    public DragSpeechHelper(TTSManager ttsManager) {
        this.ttsManager = ttsManager;
        this.handler = new Handler(Looper.getMainLooper());
    }

    /**
     * Mulai mengucapkan huruf secara berulang setiap 1 detik.
     *
     * @param letter huruf yang sedang di-drag
     */
    public void startDragSpeech(char letter) {
        // Hentikan speech sebelumnya jika ada
        stopDragSpeech();

        this.currentLetter = letter;
        this.isRunning = true;

        Log.d(TAG, "Mulai drag speech untuk huruf: " + letter);

        // Ucapkan langsung pertama kali
        ttsManager.speakLetterDuring(letter);

        // Buat runnable yang berulang setiap 1 detik
        speechRunnable = new Runnable() {
            @Override
            public void run() {
                if (isRunning) {
                    ttsManager.speakLetterDuring(currentLetter);
                    // Jadwalkan pengulangan berikutnya
                    handler.postDelayed(this, SPEECH_INTERVAL_MS);
                }
            }
        };

        // Mulai pengulangan pertama setelah 1 detik
        handler.postDelayed(speechRunnable, SPEECH_INTERVAL_MS);
    }

    /**
     * Hentikan pengulangan TTS.
     * Dipanggil saat drag selesai (dilepas ke slot atau dikembalikan).
     */
    public void stopDragSpeech() {
        isRunning = false;
        if (speechRunnable != null) {
            handler.removeCallbacks(speechRunnable);
            speechRunnable = null;
            Log.d(TAG, "Drag speech dihentikan");
        }
        // Hentikan TTS yang mungkin masih berjalan
        if (ttsManager != null) {
            ttsManager.stop();
        }
    }

    /**
     * Cek apakah drag speech sedang aktif.
     */
    public boolean isRunning() {
        return isRunning;
    }

    /**
     * Bersihkan resource. Panggil di onDestroy().
     */
    public void cleanup() {
        stopDragSpeech();
        handler.removeCallbacksAndMessages(null);
    }
}
