package id.adji_komara_sandra.alphabetgame;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import id.adji_komara_sandra.alphabetgame.manager.AnimationManager;
import id.adji_komara_sandra.alphabetgame.manager.CollisionManager;
import id.adji_komara_sandra.alphabetgame.manager.DragSpeechHelper;
import id.adji_komara_sandra.alphabetgame.manager.LevelManager;
import id.adji_komara_sandra.alphabetgame.manager.ProgressManager;
import id.adji_komara_sandra.alphabetgame.manager.ProgressManager;
import id.adji_komara_sandra.alphabetgame.manager.TTSManager;
import id.adji_komara_sandra.alphabetgame.model.LevelModel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class MainActivity extends AppCompatActivity {

    // ── UI ────────────────────────────────────────────────────────────────────
    private TextView     tvLevelIndicator;
    private TextView     tvTargetWord;
    private LinearLayout layoutSlots;
    private LinearLayout layoutLetters;
    private FrameLayout  rootContainer;

    // ── Reward overlay ────────────────────────────────────────────────────────
    private View     rewardOverlay;
    private TextView tvRewardEmoji;
    private TextView tvRewardWord;
    private TextView tvRewardPraise;
    private TextView btnNextLevel;
    private View[]   confettiDots;

    // ── Teks pujian acak ──────────────────────────────────────────────────────
    private static final String[] PRAISE_TEXTS = {
            "Keren banget! 🎉",
            "Wah pintar sekali! ⭐",
            "Luar biasa! 🏆",
            "Hebat! Terus semangat! 💪",
            "Kamu juara! 👑",
            "Mantap sekali! 🌟",
            "Bagus banget! 🥳",
    };

    // ── Managers ──────────────────────────────────────────────────────────────
    private TTSManager       ttsManager;
    private ProgressManager  progressManager;
    private int              startLevelIndex = 0; // index level yang dipilih dari CategoryActivity
    private LevelManager     levelManager;
    private AnimationManager animationManager;
    private DragSpeechHelper dragSpeechHelper;
    private CollisionManager collisionManager;

    // ── Game State ────────────────────────────────────────────────────────────
    private LevelModel      currentLevel;
    private boolean[]       filledSlots;
    private List<View>      slotViews;
    private List<View>      letterCardViews;
    private List<Character> shuffledLetters;

    // ── Drag State ────────────────────────────────────────────────────────────
    private View    dragProxy           = null;
    private View    originalCardView    = null;
    private char    draggingLetter      = ' ';
    private int     draggingLetterIndex = -1;
    private float   dragOffsetX         = 0f;
    private float   dragOffsetY         = 0f;
    private boolean isDragging          = false;
    private boolean wobbleStarted       = false;

    // ── Colors ────────────────────────────────────────────────────────────────
    private static final int[] LETTER_COLORS = {
            0xFFFF6B6B, 0xFFFF9F43, 0xFFFFDD59, 0xFF48DBFB,
            0xFF1DD1A1, 0xFFFF9FF3, 0xFFA29BFE, 0xFF54A0FF,
            0xFFFF6348, 0xFF2ED573,
    };

    private int cardSizePx;
    private int cardMarginPx;
    private static final int MAX_PER_ROW = 5;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);
        calculateCardSize();
        initViews();
        initRewardOverlay();
        initManagers();
    }

    // ── Card Size ─────────────────────────────────────────────────────────────

    private void calculateCardSize() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        float density     = dm.density;
        cardMarginPx      = (int)(5 * density);
        int containerPad  = (int)(48 * density);
        int available     = dm.widthPixels - containerPad;
        int sizePerCard   = (available / MAX_PER_ROW) - (cardMarginPx * 2);
        int minSize       = (int)(44 * density);
        int maxSize       = (int)(62 * density);
        cardSizePx        = Math.max(minSize, Math.min(maxSize, sizePerCard));
    }

    // ── Init Views ────────────────────────────────────────────────────────────

    private void initViews() {
        tvLevelIndicator = findViewById(R.id.tv_level_indicator);
        tvTargetWord     = findViewById(R.id.tv_target_word);
        layoutSlots      = findViewById(R.id.layout_slots);
        layoutLetters    = findViewById(R.id.layout_letters);
        rootContainer    = findViewById(R.id.root_container);
        slotViews        = new ArrayList<>();
        letterCardViews  = new ArrayList<>();
        shuffledLetters  = new ArrayList<>();
    }

    // ── Init Reward Overlay ───────────────────────────────────────────────────

    private void initRewardOverlay() {
        // Inflate reward layout dan tambahkan ke rootContainer
        rewardOverlay  = getLayoutInflater().inflate(R.layout.layout_reward, rootContainer, false);
        tvRewardEmoji  = rewardOverlay.findViewById(R.id.tv_reward_emoji);
        tvRewardWord   = rewardOverlay.findViewById(R.id.tv_reward_word);
        tvRewardPraise = rewardOverlay.findViewById(R.id.tv_reward_praise);
        btnNextLevel   = rewardOverlay.findViewById(R.id.btn_next_level);

        confettiDots = new View[]{
                rewardOverlay.findViewById(R.id.dot1),
                rewardOverlay.findViewById(R.id.dot2),
                rewardOverlay.findViewById(R.id.dot3),
                rewardOverlay.findViewById(R.id.dot4),
                rewardOverlay.findViewById(R.id.dot5),
        };

        rootContainer.addView(rewardOverlay);

        // Tombol lanjut level
        btnNextLevel.setOnClickListener(v -> {
            hideRewardOverlay();
            if (levelManager.moveToNextLevel()) {
                startCurrentLevel();
            } else {
                showAllLevelsComplete();
            }
        });
    }

    // ── Init Managers ─────────────────────────────────────────────────────────

    private void initManagers() {
        animationManager = new AnimationManager();
        progressManager  = new ProgressManager(this);
        collisionManager = new CollisionManager();
        levelManager     = new LevelManager(this);

        // Ambil kategori & start_level dari CategoryActivity
        String category   = getIntent().getStringExtra("category");
        int    startLevel = getIntent().getIntExtra("level_index", 0); // 0-based index
        if (category != null) {
            levelManager.selectCategory(category);
            levelManager.jumpToLevel(startLevel);
        }

        ttsManager = new TTSManager(this, new TTSManager.OnTTSReadyListener() {
            @Override public void onReady() {
                dragSpeechHelper = new DragSpeechHelper(ttsManager);
                runOnUiThread(() -> startCurrentLevel());
            }
            @Override public void onError(String msg) {
                dragSpeechHelper = new DragSpeechHelper(ttsManager);
                runOnUiThread(() -> startCurrentLevel());
            }
        });
    }

    // ── Game ──────────────────────────────────────────────────────────────────

    private void startCurrentLevel() {
        currentLevel = levelManager.getCurrentLevel();
        if (currentLevel == null) { showAllLevelsComplete(); return; }

        tvLevelIndicator.setText("LEVEL " + currentLevel.getLevel());
        if (tvTargetWord != null) tvTargetWord.setText(currentLevel.getWord());

        filledSlots = new boolean[currentLevel.getWordLength()];
        Arrays.fill(filledSlots, false);

        buildSlots(currentLevel.getWord());
        buildLetterCards(currentLevel.getWord());
    }

    // ── Build Slots ───────────────────────────────────────────────────────────

    private void buildSlots(String word) {
        layoutSlots.removeAllViews();
        slotViews.clear();
        for (int i = 0; i < word.length(); i++) {
            View slot = getLayoutInflater().inflate(R.layout.item_slot, layoutSlots, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardSizePx, cardSizePx);
            lp.setMargins(cardMarginPx, cardMarginPx, cardMarginPx, cardMarginPx);
            slot.setLayoutParams(lp);
            TextView tv = slot.findViewById(R.id.tv_slot_letter);
            if (tv != null) tv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, cardSizePx * 0.38f);
            layoutSlots.addView(slot);
            slotViews.add(slot);
            animationManager.playPopIn(slot, i * 80L);
        }
    }

    // ── Build Letter Cards ────────────────────────────────────────────────────

    private void buildLetterCards(String word) {
        layoutLetters.removeAllViews();
        letterCardViews.clear();
        shuffledLetters.clear();
        for (char c : word.toCharArray()) shuffledLetters.add(c);
        Collections.shuffle(shuffledLetters, new Random());

        int total    = shuffledLetters.size();
        int rowCount = (int) Math.ceil((double) total / MAX_PER_ROW);
        int cardIdx  = 0;

        for (int row = 0; row < rowCount; row++) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            rowLayout.setGravity(android.view.Gravity.CENTER);
            rowLayout.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            int cardsInRow = Math.min(MAX_PER_ROW, total - row * MAX_PER_ROW);
            for (int col = 0; col < cardsInRow; col++) {
                char letter = shuffledLetters.get(cardIdx);
                int  color  = LETTER_COLORS[cardIdx % LETTER_COLORS.length];
                View card   = getLayoutInflater().inflate(R.layout.item_letter, rowLayout, false);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardSizePx, cardSizePx);
                lp.setMargins(cardMarginPx, cardMarginPx, cardMarginPx, cardMarginPx);
                card.setLayoutParams(lp);
                TextView tvLetter = card.findViewById(R.id.tv_letter);
                tvLetter.setText(String.valueOf(letter));
                tvLetter.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, cardSizePx * 0.40f);
                if (card instanceof CardView) ((CardView) card).setCardBackgroundColor(color);
                card.setTag(color);
                card.setOnTouchListener(new LetterTouchListener(letter, cardIdx));
                rowLayout.addView(card);
                letterCardViews.add(card);
                animationManager.playPopIn(card, 300L + cardIdx * 80L);
                cardIdx++;
            }
            layoutLetters.addView(rowLayout);
        }
    }

    // ── Drag System ───────────────────────────────────────────────────────────

    private class LetterTouchListener implements View.OnTouchListener {
        private final char letter;
        private final int  index;
        LetterTouchListener(char l, int i) { letter = l; index = i; }
        @Override
        public boolean onTouch(View v, MotionEvent e) {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:   return handleDown(v, e, letter, index);
                case MotionEvent.ACTION_MOVE:   return handleMove(e);
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: return handleUp();
            }
            return false;
        }
    }

    private boolean handleDown(View view, MotionEvent e, char letter, int index) {
        if (isLetterAlreadyPlaced(index)) return false;
        if (ttsManager != null) ttsManager.speakLetter(letter);
        draggingLetter      = letter;
        draggingLetterIndex = index;
        originalCardView    = view;
        isDragging          = true;
        wobbleStarted       = false;
        int[] loc = new int[2];
        view.getLocationOnScreen(loc);
        dragOffsetX = e.getRawX() - loc[0];
        dragOffsetY = e.getRawY() - loc[1];
        dragProxy = createProxyView(view, letter);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(view.getWidth(), view.getHeight());
        rootContainer.addView(dragProxy, lp);
        int[] rootLoc = new int[2];
        rootContainer.getLocationOnScreen(rootLoc);
        dragProxy.setX(e.getRawX() - rootLoc[0] - dragOffsetX);
        dragProxy.setY(e.getRawY() - rootLoc[1] - dragOffsetY);
        dragProxy.bringToFront();
        view.setVisibility(View.INVISIBLE);
        animationManager.startDragScale(dragProxy);
        return true;
    }

    private boolean handleMove(MotionEvent e) {
        if (!isDragging || dragProxy == null) return false;
        int[] rootLoc = new int[2];
        rootContainer.getLocationOnScreen(rootLoc);
        dragProxy.setX(e.getRawX() - rootLoc[0] - dragOffsetX);
        dragProxy.setY(e.getRawY() - rootLoc[1] - dragOffsetY);
        if (!wobbleStarted) { wobbleStarted = true; animationManager.startWobble(dragProxy); }
        if (dragSpeechHelper != null && !dragSpeechHelper.isRunning())
            dragSpeechHelper.startDragSpeech(draggingLetter);
        highlightNearbySlot(dragProxy);
        return true;
    }

    private boolean handleUp() {
        if (!isDragging || dragProxy == null) return false;
        isDragging    = false;
        wobbleStarted = false;
        if (dragSpeechHelper != null) dragSpeechHelper.stopDragSpeech();
        animationManager.stopWobble(dragProxy);
        animationManager.endDragScale(dragProxy);
        resetAllSlotHighlights();
        int slot = collisionManager.findTargetSlot(dragProxy, slotViews);
        if (slot >= 0 && collisionManager.isValidDrop(
                draggingLetter, slot, currentLevel.getWord(), filledSlots)) {
            snapToSlot(slot, draggingLetter);
        } else {
            returnProxyToOrigin();
        }
        return true;
    }

    // ── Slot Actions ──────────────────────────────────────────────────────────

    private void snapToSlot(int slotIndex, char letter) {
        filledSlots[slotIndex] = true;
        View slot = slotViews.get(slotIndex);
        int[] sLoc = new int[2]; slot.getLocationOnScreen(sLoc);
        int[] rLoc = new int[2]; rootContainer.getLocationOnScreen(rLoc);
        float tx = sLoc[0] - rLoc[0] + (slot.getWidth()  - dragProxy.getWidth())  / 2f;
        float ty = sLoc[1] - rLoc[1] + (slot.getHeight() - dragProxy.getHeight()) / 2f;
        final View proxy = dragProxy;
        proxy.animate().x(tx).y(ty).setDuration(180).withEndAction(() -> {
            updateSlotWithLetter(slot, letter);
            animationManager.playSuccessBounce(slot);
            rootContainer.removeView(proxy);
            if (dragProxy == proxy) dragProxy = null;
            if (ttsManager != null) ttsManager.speakCorrect(letter);
            if (collisionManager.isWordComplete(filledSlots)) {
                // Simpan progress level ini ke SharedPreferences
                if (progressManager != null && currentLevel != null) {
                    progressManager.markLevelComplete(
                            currentLevel.getCategory(),
                            levelManager.getCurrentLevelIndex());
                }
                onWordComplete();
            }
        }).start();
    }

    private void returnProxyToOrigin() {
        if (originalCardView == null || dragProxy == null) { cleanupDragProxy(); return; }
        int[] cLoc = new int[2]; originalCardView.getLocationOnScreen(cLoc);
        int[] rLoc = new int[2]; rootContainer.getLocationOnScreen(rLoc);
        final View proxy = dragProxy;
        final View orig  = originalCardView;
        originalCardView = null;
        proxy.animate()
                .x(cLoc[0] - rLoc[0]).y(cLoc[1] - rLoc[1]).setDuration(220)
                .withEndAction(() -> {
                    orig.setVisibility(View.VISIBLE);
                    animationManager.playShake(orig, null);
                    rootContainer.removeView(proxy);
                    if (dragProxy == proxy) dragProxy = null;
                }).start();
    }

    private void cleanupDragProxy() {
        if (dragProxy != null) { rootContainer.removeView(dragProxy); dragProxy = null; }
        if (originalCardView != null) { originalCardView.setVisibility(View.VISIBLE); originalCardView = null; }
    }

    private View createProxyView(View original, char letter) {
        View proxy = getLayoutInflater().inflate(R.layout.item_letter, rootContainer, false);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(original.getWidth(), original.getHeight());
        proxy.setLayoutParams(lp);
        TextView tv = proxy.findViewById(R.id.tv_letter);
        tv.setText(String.valueOf(letter));
        TextView origTv = original.findViewById(R.id.tv_letter);
        if (origTv != null) tv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, origTv.getTextSize());
        Object tag = original.getTag();
        int color  = (tag instanceof Integer) ? (Integer) tag : LETTER_COLORS[0];
        if (proxy instanceof CardView) ((CardView) proxy).setCardBackgroundColor(color);
        proxy.measure(
                View.MeasureSpec.makeMeasureSpec(original.getWidth(),  View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(original.getHeight(), View.MeasureSpec.EXACTLY));
        proxy.layout(0, 0, original.getWidth(), original.getHeight());
        return proxy;
    }

    private void updateSlotWithLetter(View slot, char letter) {
        TextView tv = slot.findViewById(R.id.tv_slot_letter);
        if (tv != null) { tv.setText(String.valueOf(letter)); tv.setTextColor(0xFF065F46); }
        slot.setBackgroundResource(R.drawable.bg_slot_filled);
    }

    // ── Word Complete → Reward ────────────────────────────────────────────────

    private void onWordComplete() {
        // Simpan progress level yang baru selesai
        if (progressManager != null && currentLevel != null) {
            progressManager.markLevelComplete(
                    currentLevel.getCategory(),
                    levelManager.getCurrentLevelIndex());
        }
        animationManager.playWordCompleteAnimation(slotViews.toArray(new View[0]), () -> {
            if (ttsManager != null) ttsManager.speakWordComplete(currentLevel.getWord());
            // Tampilkan reward overlay setelah 800ms
            new Handler(Looper.getMainLooper()).postDelayed(
                    () -> showRewardOverlay(currentLevel), 800L);
        });
    }

    // ── Reward Overlay ────────────────────────────────────────────────────────

    private void showRewardOverlay(LevelModel level) {
        // Isi konten reward
        tvRewardEmoji.setText(level.getEmoji());
        tvRewardWord.setText(level.getWord());
        tvRewardPraise.setText(getRandomPraise());

        // Tampilkan overlay
        rewardOverlay.setVisibility(View.VISIBLE);
        rewardOverlay.setAlpha(0f);
        rewardOverlay.animate().alpha(1f).setDuration(300).start();

        // Animasi emoji melompat
        animateEmojiJump(tvRewardEmoji);

        // Animasi konfeti dots
        animateConfettiDots();

        // Animasi tombol lanjut muncul dari bawah
        btnNextLevel.setTranslationY(60f);
        btnNextLevel.setAlpha(0f);
        btnNextLevel.animate().translationY(0f).alpha(1f)
                .setStartDelay(400).setDuration(400)
                .setInterpolator(new OvershootInterpolator(2f)).start();
    }

    private void hideRewardOverlay() {
        rewardOverlay.animate().alpha(0f).setDuration(200)
                .withEndAction(() -> rewardOverlay.setVisibility(View.GONE)).start();
    }

    /**
     * Animasi emoji melompat naik-turun secara berulang — lucu untuk anak-anak.
     */
    private void animateEmojiJump(View emojiView) {
        emojiView.setScaleX(0f);
        emojiView.setScaleY(0f);

        // Muncul dengan scale up
        emojiView.animate()
                .scaleX(1f).scaleY(1f)
                .setDuration(400)
                .setInterpolator(new OvershootInterpolator(3f))
                .withEndAction(() -> {
                    // Setelah muncul, lompat naik-turun terus
                    ObjectAnimator jump = ObjectAnimator.ofFloat(emojiView, "translationY", 0f, -30f, 0f);
                    jump.setDuration(500);
                    jump.setRepeatCount(ValueAnimator.INFINITE);
                    jump.setRepeatMode(ValueAnimator.RESTART);
                    jump.start();
                    emojiView.setTag(R.id.tv_reward_emoji, jump);
                }).start();
    }

    /**
     * Animasi konfeti dots berputar naik-turun bergantian.
     */
    private void animateConfettiDots() {
        for (int i = 0; i < confettiDots.length; i++) {
            View dot   = confettiDots[i];
            long delay = i * 80L;

            ObjectAnimator bounce = ObjectAnimator.ofFloat(
                    dot, "translationY", 0f, -20f, 0f);
            bounce.setDuration(400);
            bounce.setStartDelay(delay);
            bounce.setRepeatCount(ValueAnimator.INFINITE);
            bounce.setRepeatMode(ValueAnimator.RESTART);

            ObjectAnimator rotate = ObjectAnimator.ofFloat(
                    dot, "rotation", 0f, 360f);
            rotate.setDuration(800);
            rotate.setStartDelay(delay);
            rotate.setRepeatCount(ValueAnimator.INFINITE);
            rotate.setRepeatMode(ValueAnimator.RESTART);

            AnimatorSet set = new AnimatorSet();
            set.playTogether(bounce, rotate);
            set.start();
        }
    }

    private String getRandomPraise() {
        return PRAISE_TEXTS[new Random().nextInt(PRAISE_TEXTS.length)];
    }

    // ── All Levels Complete ───────────────────────────────────────────────────

    private void showAllLevelsComplete() {
        if (ttsManager != null)
            ttsManager.speak("Selamat! Kamu sudah menyelesaikan semua level. Kamu hebat!");
        tvLevelIndicator.setText("🎉 SELESAI! 🎉");
        Toast.makeText(this, "Semua level selesai! Kembali ke menu.", Toast.LENGTH_LONG).show();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            // Kembali ke layar pilih kategori
            startActivity(new Intent(this, CategoryActivity.class));
            finish();
        }, 3000L);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private boolean isLetterAlreadyPlaced(int index) {
        if (index < 0 || index >= letterCardViews.size()) return true;
        return letterCardViews.get(index).getVisibility() != View.VISIBLE;
    }

    private void highlightNearbySlot(View dragging) {
        int nearest = collisionManager.findTargetSlot(dragging, slotViews);
        for (int i = 0; i < slotViews.size(); i++) {
            if (i == nearest && !filledSlots[i]) animationManager.playSlotHighlight(slotViews.get(i));
            else if (!filledSlots[i])             animationManager.resetSlotHighlight(slotViews.get(i));
        }
    }

    private void resetAllSlotHighlights() {
        for (int i = 0; i < slotViews.size(); i++)
            if (!filledSlots[i]) animationManager.resetSlotHighlight(slotViews.get(i));
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    @Override protected void onPause() {
        super.onPause();
        if (ttsManager != null) ttsManager.stop();
        if (dragSpeechHelper != null) dragSpeechHelper.stopDragSpeech();
        cleanupDragProxy();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (ttsManager != null) ttsManager.shutdown();
        if (dragSpeechHelper != null) dragSpeechHelper.cleanup();
    }
}