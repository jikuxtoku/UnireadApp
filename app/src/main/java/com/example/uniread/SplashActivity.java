package com.example.uniread;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.LinearInterpolator;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class SplashActivity extends AppCompatActivity {
    private static final long FADE_DURATION = 1000;
    private static final float MAX_VOLUME = 0.6f;
    private static final long SPLASH_DURATION = 5000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private MediaPlayer mediaPlayer;
    private Runnable splashRunnable;
    private ValueAnimator volumeAnimator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_splash);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        // Audio
        this.mediaPlayer = MediaPlayer.create(this, R.raw.splash_sound);
        if (this.mediaPlayer != null) {
            this.mediaPlayer.setVolume(MAX_VOLUME, MAX_VOLUME);
            this.mediaPlayer.start();
        }

        // Fade out
        this.handler.postDelayed(this::startFadeOut, 4000L);

        // Transition
        this.splashRunnable = () -> {
            Intent intent = new Intent(SplashActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        };
        this.handler.postDelayed(this.splashRunnable, SPLASH_DURATION);
    }

    private void startFadeOut() {
        if (this.mediaPlayer != null && this.mediaPlayer.isPlaying()) {
            this.volumeAnimator = ValueAnimator.ofFloat(MAX_VOLUME, 0.0f);
            this.volumeAnimator.setDuration(FADE_DURATION);
            this.volumeAnimator.setInterpolator(new LinearInterpolator());
            this.volumeAnimator.addUpdateListener(animation -> {
                if (mediaPlayer != null) {
                    float volume = (float) animation.getAnimatedValue();
                    mediaPlayer.setVolume(volume, volume);
                }
            });
            this.volumeAnimator.start();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        this.handler.removeCallbacksAndMessages(null);

        if (this.volumeAnimator != null) {
            this.volumeAnimator.cancel();
        }

        if (this.mediaPlayer != null) {
            try {
                if (this.mediaPlayer.isPlaying()) {
                    this.mediaPlayer.stop();
                }
            } catch (IllegalStateException e) {

            } finally {
                this.mediaPlayer.release();
                this.mediaPlayer = null;
            }
        }
    }
}