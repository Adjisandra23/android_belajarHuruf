package id.adji_komara_sandra.alphabetgame.manager;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;


import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.net.ssl.HttpsURLConnection;

public class ElevenLabsTTSManager {

    private static final String TAG = "ElevenLabsTTS";

    // ── Konfigurasi ───────────────────────────────────────────────────────────
    private static final String API_KEY  = "sk_a54056c92a93fb6aefcddec39d740fb51e59091a987b6a35";
    private static final String VOICE_ID = "EXAVITQu4vr4xnSDxMaL";
    private static final String MODEL_ID = "eleven_multilingual_v2";
    private static final String BASE_URL = "https://api.elevenlabs.io/v1/text-to-speech/";

    private final Context         context;
    private MediaPlayer           mediaPlayer;
    private final ExecutorService executor;
    private final Handler         mainHandler;

    // Flag: sedang ada request yang berjalan — cegah request bertumpuk
    private volatile boolean isBusy = false;

    public ElevenLabsTTSManager(Context context) {
        this.context     = context.getApplicationContext();
        this.executor    = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());

        // Test koneksi ke API saat pertama kali inisialisasi
        testConnection();
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public void speakLetter(char letter) {
        speak(String.valueOf(letter));
    }

    public void speakLetterDuring(char letter) {
        // Saat drag — hanya ucapkan jika tidak sedang busy
        if (!isBusy) speak(String.valueOf(letter));
    }

    public void speakCorrect(char letter) {
        speak("Benar, ini huruf " + letter);
    }

    public void speakWordComplete(String word) {
        speak("Hebat! Kamu berhasil menyusun kata " + word);
    }

    public void speak(String text) {
        if (text == null || text.trim().isEmpty()) return;

        Log.d(TAG, "speak() dipanggil: \"" + text + "\"");

        // Cek cache dulu
        File cacheFile = getCacheFile(text);
        if (cacheFile.exists() && cacheFile.length() > 0) {
            Log.d(TAG, "Cache hit — langsung putar: " + cacheFile.getName());
            mainHandler.post(() -> playAudioFile(cacheFile));
            return;
        }

        // Jika sedang busy, skip (hindari queue menumpuk)
        if (isBusy) {
            Log.d(TAG, "Sedang busy, skip: " + text);
            return;
        }

        isBusy = true;
        Log.d(TAG, "Request ke ElevenLabs API: \"" + text + "\"");

        executor.execute(() -> {
            try {
                byte[] audioBytes = requestFromAPI(text);

                if (audioBytes != null && audioBytes.length > 0) {
                    Log.d(TAG, "Audio diterima: " + audioBytes.length + " bytes");
                    saveToCache(cacheFile, audioBytes);
                    mainHandler.post(() -> {
                        isBusy = false;
                        playAudioFile(cacheFile);
                    });
                } else {
                    Log.e(TAG, "Audio bytes null atau kosong!");
                    isBusy = false;
                    // Fallback: tampilkan toast agar tahu ada masalah
                    mainHandler.post(() ->
                            Toast.makeText(context, "TTS: audio kosong", Toast.LENGTH_SHORT).show()
                    );
                }
            } catch (Exception e) {
                Log.e(TAG, "Exception di executor: " + e.getClass().getSimpleName() + " — " + e.getMessage());
                isBusy = false;
            }
        });
    }

    public void stop() {
        if (mediaPlayer != null) {
            try { if (mediaPlayer.isPlaying()) mediaPlayer.stop(); }
            catch (Exception ignored) {}
        }
    }

    public void shutdown() {
        stop();
        executor.shutdown();
        if (mediaPlayer != null) { mediaPlayer.release(); mediaPlayer = null; }
    }

    // ── API Request ───────────────────────────────────────────────────────────

    private byte[] requestFromAPI(String text) throws IOException {
        String endpoint = BASE_URL + VOICE_ID + "?output_format=mp3_44100_128";
        Log.d(TAG, "POST ke: " + endpoint);

        URL url = new URL(endpoint);
        HttpsURLConnection conn = (HttpsURLConnection) url.openConnection();

        try {
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("xi-api-key", API_KEY);
            conn.setRequestProperty("Accept", "audio/mpeg");
            conn.setDoOutput(true);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(20000);

            // Build JSON body manual — hindari JSONException
            String escapedText = text.replace("\\", "\\\\").replace("\"", "\\\"");
            String bodyJson = "{"
                    + "\"text\":\"" + escapedText + "\","
                    + "\"model_id\":\"" + MODEL_ID + "\","
                    + "\"voice_settings\":{"
                    + "\"stability\":0.5,"
                    + "\"similarity_boost\":0.75,"
                    + "\"style\":0.3,"
                    + "\"use_speaker_boost\":true"
                    + "}}";

            Log.d(TAG, "Request body: " + bodyJson);

            // Kirim body
            byte[] bodyBytes = bodyJson.getBytes("UTF-8");
            OutputStream os = conn.getOutputStream();
            os.write(bodyBytes);
            os.flush();
            os.close();

            int code = conn.getResponseCode();
            Log.d(TAG, "HTTP response code: " + code);

            if (code == 200) {
                // Baca audio bytes
                InputStream is = conn.getInputStream();
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = is.read(buf)) != -1) baos.write(buf, 0, n);
                is.close();
                byte[] result = baos.toByteArray();
                Log.d(TAG, "Berhasil! Total bytes: " + result.length);
                return result;

            } else {
                // Baca error response untuk debugging
                InputStream errStream = conn.getErrorStream();
                String errBody = "";
                if (errStream != null) {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    byte[] buf = new byte[1024];
                    int n;
                    while ((n = errStream.read(buf)) != -1) baos.write(buf, 0, n);
                    errBody = baos.toString("UTF-8");
                    errStream.close();
                }
                Log.e(TAG, "API error " + code + ": " + errBody);

                // Tampilkan error ke user via Toast di main thread
                final String msg = "ElevenLabs error " + code + ": " + errBody;
                mainHandler.post(() ->
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                );
                return null;
            }
        } catch (Exception e) {
            Log.e(TAG, "Request exception: " + e.getMessage(), e);
            throw e;
        } finally {
            conn.disconnect();
        }
    }

    // ── Playback ──────────────────────────────────────────────────────────────

    private void playAudioFile(File file) {
        Log.d(TAG, "Memutar: " + file.getAbsolutePath() + " (" + file.length() + " bytes)");
        try {
            if (mediaPlayer == null) {
                mediaPlayer = new MediaPlayer();
                mediaPlayer.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build());
            } else {
                mediaPlayer.reset();
            }

            mediaPlayer.setDataSource(file.getAbsolutePath());
            mediaPlayer.prepare();
            mediaPlayer.start();

            mediaPlayer.setOnCompletionListener(mp -> Log.d(TAG, "Audio selesai diputar"));
            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                Log.e(TAG, "MediaPlayer error: what=" + what + " extra=" + extra);
                return false;
            });

        } catch (Exception e) {
            Log.e(TAG, "playAudioFile error: " + e.getMessage(), e);
        }
    }

    // ── Cache ─────────────────────────────────────────────────────────────────

    private File getCacheFile(String text) {
        String name = text.toLowerCase()
                .replaceAll("[^a-z0-9]", "_")
                .replaceAll("_+", "_");
        if (name.length() > 40) name = name.substring(0, 40);
        File dir = new File(context.getCacheDir(), "el_tts");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, name + ".mp3");
    }

    private void saveToCache(File file, byte[] bytes) {
        try {
            FileOutputStream fos = new FileOutputStream(file);
            fos.write(bytes);
            fos.close();
            Log.d(TAG, "Cache disimpan: " + file.getName());
        } catch (IOException e) {
            Log.e(TAG, "Gagal simpan cache: " + e.getMessage());
        }
    }

    public void clearCache() {
        File dir = new File(context.getCacheDir(), "el_tts");
        if (dir.exists()) for (File f : dir.listFiles()) f.delete();
    }

    // ── Test koneksi saat startup ─────────────────────────────────────────────

    /**
     * Ucapkan "Halo" saat pertama kali app dibuka untuk test koneksi.
     * Jika berhasil → suara muncul.
     * Jika gagal → Logcat akan menampilkan error detailnya.
     */
    private void testConnection() {
        Log.d(TAG, "=== ElevenLabsTTSManager init ===");
        Log.d(TAG, "API_KEY length: " + API_KEY.length());
        Log.d(TAG, "VOICE_ID: " + VOICE_ID);
        Log.d(TAG, "Mengirim test speech...");
        speak("Halo");
    }
}