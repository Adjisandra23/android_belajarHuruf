package id.adji_komara_sandra.alphabetgame.manager;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;

import java.util.Locale;

/**
 * Manager untuk mengelola Android Text-To-Speech.
 * Menggunakan TTS bawaan Android — gratis, tanpa API eksternal.
 *
 * Fitur:
 * - Ucapkan satu huruf saat disentuh
 * - Ucapkan konfirmasi "Benar, ini huruf X" saat berhasil dipasang
 * - Ucapkan pujian "Hebat! Kamu berhasil menyusun kata X" saat kata selesai
 * - Stop TTS yang sedang berjalan sebelum memulai yang baru
 */
public class TTSManager {

    private static final String TAG = "TTSManager";

    private TextToSpeech tts;
    private boolean isReady = false;
    private Context context;

    // Callback saat TTS siap digunakan
    public interface OnTTSReadyListener {
        void onReady();
        void onError(String message);
    }

    public TTSManager(Context context, OnTTSReadyListener listener) {
        this.context = context;

        tts = new TextToSpeech(context, status -> {
            if (status == TextToSpeech.SUCCESS) {
                // Coba set bahasa Indonesia terlebih dahulu
                int result = tts.setLanguage(new Locale("id", "ID"));

                if (result == TextToSpeech.LANG_MISSING_DATA
                        || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    // Fallback ke bahasa Inggris jika Indonesia tidak tersedia
                    Log.w(TAG, "Bahasa Indonesia tidak tersedia, fallback ke English");
                    tts.setLanguage(Locale.ENGLISH);
                }

                // Set pitch dan speech rate agar terdengar lebih ramah anak
                tts.setSpeechRate(0.85f);   // Sedikit lebih lambat agar jelas
                tts.setPitch(1.1f);          // Sedikit lebih tinggi agar ceria

                isReady = true;
                Log.d(TAG, "TTS siap digunakan");

                if (listener != null) {
                    listener.onReady();
                }
            } else {
                Log.e(TAG, "Inisialisasi TTS gagal dengan status: " + status);
                if (listener != null) {
                    listener.onError("TTS tidak dapat diinisialisasi");
                }
            }
        });
    }

    // ── Public Methods ────────────────────────────────────────────────────────

    /**
     * Ucapkan nama huruf saat huruf disentuh.
     * Contoh: speakLetter('M') → mengucapkan "M"
     */
    public void speakLetter(char letter) {
        if (!isReady) return;
        String utterance = String.valueOf(letter);
        speak(utterance, TextToSpeech.QUEUE_FLUSH, "letter_touch");
    }

    /**
     * Ucapkan konfirmasi saat huruf berhasil ditempatkan di slot yang benar.
     * Contoh: speakCorrect('M') → mengucapkan "Benar, ini huruf M"
     */
    public void speakCorrect(char letter) {
        if (!isReady) return;
        String utterance = "Benar, ini huruf " + letter;
        speak(utterance, TextToSpeech.QUEUE_FLUSH, "letter_correct");
    }

    /**
     * Ucapkan pujian saat seluruh kata berhasil disusun.
     * Contoh: speakWordComplete("MAKAN") → mengucapkan "Hebat! Kamu berhasil menyusun kata MAKAN"
     */
    public void speakWordComplete(String word) {
        if (!isReady) return;
        String utterance = "Hebat! Kamu berhasil menyusun kata " + word;
        speak(utterance, TextToSpeech.QUEUE_FLUSH, "word_complete");
    }

    /**
     * Ucapkan huruf berulang saat sedang di-drag (dipanggil setiap 1 detik).
     * Menggunakan QUEUE_ADD agar tidak memotong ucapan lain yang mungkin masih berjalan singkat.
     */
    public void speakLetterDuring(char letter) {
        if (!isReady) return;
        String utterance = String.valueOf(letter);
        speak(utterance, TextToSpeech.QUEUE_FLUSH, "letter_drag");
    }

    /**
     * Hentikan semua TTS yang sedang berjalan.
     * Dipanggil saat drag selesai atau saat activity di-pause.
     */
    public void stop() {
        if (tts != null && isReady) {
            tts.stop();
        }
    }

    /**
     * Ucapkan teks bebas.
     */
    public void speak(String text) {
        if (!isReady) return;
        speak(text, TextToSpeech.QUEUE_FLUSH, "general");
    }

    /**
     * Cek apakah TTS sudah siap.
     */
    public boolean isReady() {
        return isReady;
    }

    /**
     * Lepaskan resource TTS. Panggil di onDestroy().
     */
    public void shutdown() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            isReady = false;
            Log.d(TAG, "TTS di-shutdown");
        }
    }

    // ── Private Helpers ───────────────────────────────────────────────────────

    private void speak(String text, int queueMode, String utteranceId) {
        if (tts == null || !isReady) return;

        // API 21+ menggunakan Bundle, bukan HashMap
        tts.speak(text, queueMode, null, utteranceId);
    }
}
