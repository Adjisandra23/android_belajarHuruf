package id.adji_komara_sandra.alphabetgame.manager;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

/**
 * Manager untuk mengelola semua animasi dalam game.
 *
 * Animasi yang tersedia:
 * 1. Scale up saat mulai drag (1.0 → 1.2)
 * 2. Wobble (goyang) saat sedang di-drag
 * 3. Scale down kembali normal saat dilepas
 * 4. Shake (getar) saat huruf salah ditempatkan
 * 5. Bounce saat huruf berhasil ditempatkan
 * 6. Pop in untuk huruf baru muncul
 */
public class AnimationManager {

    // Durasi animasi dalam milidetik
    private static final int SCALE_DURATION = 150;
    private static final int WOBBLE_DURATION = 200;
    private static final int SHAKE_DURATION = 80;
    private static final int BOUNCE_DURATION = 300;
    private static final int POP_IN_DURATION = 350;

    // Skala saat di-drag
    private static final float DRAG_SCALE = 1.2f;
    private static final float NORMAL_SCALE = 1.0f;

    // Referensi animator wobble agar bisa dihentikan
    private AnimatorSet activeWobbleAnimator = null;

    // ── Drag Animations ───────────────────────────────────────────────────────

    /**
     * Animasi scale up saat huruf mulai di-drag.
     * Huruf membesar dari 1.0 ke 1.2 secara smooth.
     */
    public void startDragScale(View view) {
        view.animate()
                .scaleX(DRAG_SCALE)
                .scaleY(DRAG_SCALE)
                .setDuration(SCALE_DURATION)
                .setInterpolator(new OvershootInterpolator(2f))
                .start();
    }

    /**
     * Animasi wobble (goyang kiri-kanan) saat sedang di-drag.
     * Berulang terus hingga stopWobble() dipanggil.
     *
     * Rotasi: 0° → -5° → 5° → -5° → 5° → 0° (berulang)
     */
    public void startWobble(View view) {
        // Hentikan wobble sebelumnya jika ada
        stopWobble(view);

        ObjectAnimator wobble = ObjectAnimator.ofFloat(view, "rotation", 0f, -5f, 5f, -5f, 5f, 0f);
        wobble.setDuration(WOBBLE_DURATION * 3);
        wobble.setRepeatCount(ValueAnimator.INFINITE);
        wobble.setRepeatMode(ValueAnimator.RESTART);
        wobble.setInterpolator(new AccelerateDecelerateInterpolator());

        activeWobbleAnimator = new AnimatorSet();
        activeWobbleAnimator.play(wobble);
        activeWobbleAnimator.start();

        // Simpan referensi di tag view agar bisa dihentikan nanti
        view.setTag(wobble);
    }

    /**
     * Hentikan animasi wobble dan kembalikan rotasi ke 0°.
     */
    public void stopWobble(View view) {
        if (activeWobbleAnimator != null) {
            activeWobbleAnimator.cancel();
            activeWobbleAnimator = null;
        }

        // Cek juga di tag view
        Object tag = view.getTag();
        if (tag instanceof ObjectAnimator) {
            ((ObjectAnimator) tag).cancel();
            view.setTag(null);
        }

        // Reset rotasi
        view.setRotation(0f);
    }

    /**
     * Animasi scale down kembali normal saat drag selesai (salah ditempatkan).
     */
    public void endDragScale(View view) {
        view.animate()
                .scaleX(NORMAL_SCALE)
                .scaleY(NORMAL_SCALE)
                .setDuration(SCALE_DURATION)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
    }

    // ── Result Animations ─────────────────────────────────────────────────────

    /**
     * Animasi shake (getar) saat huruf salah ditempatkan.
     * Huruf bergerak kiri-kanan secara cepat sebagai feedback negatif.
     *
     * @param view View huruf yang salah
     * @param onComplete callback setelah animasi selesai
     */
    public void playShake(View view, Runnable onComplete) {
        float originalX = view.getTranslationX();

        ObjectAnimator shake = ObjectAnimator.ofFloat(
                view, "translationX",
                originalX, originalX - 18f, originalX + 18f,
                originalX - 14f, originalX + 14f,
                originalX - 8f, originalX + 8f,
                originalX
        );
        shake.setDuration(SHAKE_DURATION * 5);
        shake.setInterpolator(new AccelerateDecelerateInterpolator());

        shake.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                view.setTranslationX(originalX);
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        });

        shake.start();
    }

    /**
     * Animasi bounce (mental) saat huruf berhasil ditempatkan di slot yang benar.
     * Feedback positif untuk anak-anak.
     *
     * @param view View huruf yang berhasil
     */
    public void playSuccessBounce(View view) {
        AnimatorSet bounceSet = new AnimatorSet();

        // Scale naik dulu, lalu kembali ke normal dengan overshoot
        ObjectAnimator scaleUpX = ObjectAnimator.ofFloat(view, "scaleX", 1.0f, 1.4f, 1.0f);
        ObjectAnimator scaleUpY = ObjectAnimator.ofFloat(view, "scaleY", 1.0f, 1.4f, 1.0f);

        scaleUpX.setDuration(BOUNCE_DURATION);
        scaleUpY.setDuration(BOUNCE_DURATION);
        scaleUpX.setInterpolator(new OvershootInterpolator(3f));
        scaleUpY.setInterpolator(new OvershootInterpolator(3f));

        bounceSet.playTogether(scaleUpX, scaleUpY);
        bounceSet.start();
    }

    /**
     * Animasi pop-in saat kartu huruf pertama kali muncul di layar.
     * Huruf muncul dari skala 0 ke 1 dengan efek overshoot yang menyenangkan.
     *
     * @param view View huruf
     * @param delay delay sebelum animasi dimulai (ms), untuk staggered effect
     */
    public void playPopIn(View view, long delay) {
        view.setScaleX(0f);
        view.setScaleY(0f);
        view.setAlpha(0f);

        view.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setStartDelay(delay)
                .setDuration(POP_IN_DURATION)
                .setInterpolator(new OvershootInterpolator(2.5f))
                .start();
    }

    /**
     * Animasi slot menyala saat huruf yang benar hover di atasnya.
     * Memberikan visual feedback kepada anak bahwa slot ini bisa diisi.
     */
    public void playSlotHighlight(View slotView) {
        slotView.animate()
                .scaleX(1.1f)
                .scaleY(1.1f)
                .setDuration(100)
                .start();
    }

    /**
     * Reset animasi highlight slot kembali normal.
     */
    public void resetSlotHighlight(View slotView) {
        slotView.animate()
                .scaleX(1.0f)
                .scaleY(1.0f)
                .setDuration(100)
                .start();
    }

    /**
     * Animasi perayaan saat semua kata berhasil disusun.
     * Semua huruf berputar dan memudar.
     *
     * @param views Array of views yang akan dianimasikan
     */
    public void playWordCompleteAnimation(View[] views, Runnable onComplete) {
        if (views == null || views.length == 0) {
            if (onComplete != null) onComplete.run();
            return;
        }

        AnimatorSet masterSet = new AnimatorSet();
        AnimatorSet[] singleSets = new AnimatorSet[views.length];

        for (int i = 0; i < views.length; i++) {
            View v = views[i];
            long delay = i * 80L;

            ObjectAnimator scaleX = ObjectAnimator.ofFloat(v, "scaleX", 1f, 1.5f, 1f);
            ObjectAnimator scaleY = ObjectAnimator.ofFloat(v, "scaleY", 1f, 1.5f, 1f);
            ObjectAnimator rotation = ObjectAnimator.ofFloat(v, "rotation", 0f, 15f, -15f, 0f);

            scaleX.setDuration(400);
            scaleY.setDuration(400);
            rotation.setDuration(400);
            scaleX.setStartDelay(delay);
            scaleY.setStartDelay(delay);
            rotation.setStartDelay(delay);

            singleSets[i] = new AnimatorSet();
            singleSets[i].playTogether(scaleX, scaleY, rotation);
        }

        masterSet.playTogether(singleSets);
        masterSet.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (onComplete != null) onComplete.run();
            }
        });
        masterSet.start();
    }
}
