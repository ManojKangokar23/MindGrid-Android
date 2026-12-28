package com.brainarena.app.utils;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Offline synthesized sound & haptic feedback manager.
 * Uses soft cosine-tapered multi-harmonic PCM tones (zero external media files or network calls)
 * and automatically pauses ambient audio when the app moves to the background.
 */
public class SoundFeedbackManager {
    private static volatile SoundFeedbackManager instance;
    private final Context appContext;
    private final SessionManager sessionManager;
    private final ExecutorService audioExecutor = Executors.newSingleThreadExecutor();
    private volatile AudioTrack ambientTrack;
    private volatile boolean ambientRunning = false;
    private volatile boolean appInForeground = true;

    private SoundFeedbackManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.sessionManager = new SessionManager(appContext);
    }

    public static SoundFeedbackManager getInstance(Context context) {
        if (instance == null) {
            synchronized (SoundFeedbackManager.class) {
                if (instance == null) {
                    instance = new SoundFeedbackManager(context);
                }
            }
        }
        return instance;
    }

    public void playCorrect() {
        if (sessionManager.isSoundEnabled()) {
            audioExecutor.execute(() -> {
                playWarmToneSync(523.25, 65, 0.18f);
                playWarmToneSync(659.25, 85, 0.22f);
            });
        }
        vibrateSoft(18);
    }

    public void playWrong() {
        if (sessionManager.isSoundEnabled()) {
            playTone(210.0, 145, 0.24f);
        }
        vibrateSoft(45);
    }

    public void playTap() {
        if (sessionManager.isSoundEnabled()) {
            playTone(460.0, 38, 0.12f);
        }
        vibrateSoft(10);
    }

    public void playAchievement() {
        if (sessionManager.isSoundEnabled()) {
            audioExecutor.execute(() -> {
                playWarmToneSync(523.25, 85, 0.20f);
                playWarmToneSync(659.25, 85, 0.22f);
                playWarmToneSync(783.99, 150, 0.25f);
            });
        }
        vibrateSoft(35);
    }

    public void onAppForegroundChanged(boolean foreground) {
        this.appInForeground = foreground;
        if (!foreground) {
            stopAmbientFocusTone();
        } else {
            updateAmbientState();
        }
    }

    public void updateAmbientState() {
        if (appInForeground && sessionManager.isMusicEnabled()) {
            startAmbientFocusTone();
        } else {
            stopAmbientFocusTone();
        }
    }

    public synchronized void startAmbientFocusTone() {
        if (ambientRunning || !appInForeground) return;
        ambientRunning = true;
        Thread ambientThread = new Thread(() -> {
            int sampleRate = 22050;
            int bufferSamples = sampleRate / 2;
            short[] buffer = new short[bufferSamples];
            double phase1 = 0.0;
            double phase2 = 0.0;
            double phase3 = 0.0;
            try {
                AudioTrack track = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build())
                        .setAudioFormat(new AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build())
                        .setBufferSizeInBytes(bufferSamples * 2)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build();
                ambientTrack = track;
                track.play();
                while (ambientRunning) {
                    for (int i = 0; i < bufferSamples; i++) {
                        // Gentle warm major-ninth pad (F3 + C4 + G4 at low volume)
                        double val = (Math.sin(phase1) * 0.55
                                + Math.sin(phase2) * 0.30
                                + Math.sin(phase3) * 0.15) * 0.032;
                        buffer[i] = (short) (val * Short.MAX_VALUE);
                        phase1 += 2.0 * Math.PI * 174.61 / sampleRate;
                        phase2 += 2.0 * Math.PI * 261.63 / sampleRate;
                        phase3 += 2.0 * Math.PI * 392.00 / sampleRate;
                    }
                    if (!ambientRunning) break;
                    track.write(buffer, 0, bufferSamples);
                }
                track.stop();
                track.release();
            } catch (Throwable ignored) {
                ambientRunning = false;
            }
        }, "BrainArenaAmbient");
        ambientThread.setDaemon(true);
        ambientThread.start();
    }

    public synchronized void stopAmbientFocusTone() {
        ambientRunning = false;
        if (ambientTrack != null) {
            try {
                ambientTrack.pause();
                ambientTrack.flush();
            } catch (Throwable ignored) {}
            ambientTrack = null;
        }
    }

    private void playTone(double freqHz, int durationMs, float gain) {
        audioExecutor.execute(() -> playWarmToneSync(freqHz, durationMs, gain));
    }

    private void playWarmToneSync(double freqHz, int durationMs, float gain) {
        int sampleRate = 22050;
        int numSamples = Math.max(1, (durationMs * sampleRate) / 1000);
        short[] samples = new short[numSamples];
        int fadeIn = Math.max(1, numSamples / 5);
        int fadeOut = Math.max(1, numSamples / 3);
        for (int i = 0; i < numSamples; i++) {
            double env = 1.0;
            if (i < fadeIn) {
                env = 0.5 * (1.0 - Math.cos(Math.PI * i / fadeIn));
            } else if (i > numSamples - fadeOut) {
                int rem = numSamples - i;
                env = 0.5 * (1.0 - Math.cos(Math.PI * rem / fadeOut));
            }
            double angle = 2.0 * Math.PI * i * freqHz / sampleRate;
            // Fundamental + soft octave overtone for warmer timbre
            double wave = Math.sin(angle) * 0.80 + Math.sin(angle * 2.0) * 0.20;
            samples[i] = (short) (wave * gain * env * Short.MAX_VALUE);
        }
        try {
            AudioTrack track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(samples.length * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build();
            track.write(samples, 0, samples.length);
            track.play();
            Thread.sleep(durationMs + 15L);
            track.release();
        } catch (Throwable ignored) {
            // Safe fallback if audio device unavailable (e.g., Robolectric JVM)
        }
    }

    public void vibrateSoft(long millis) {
        if (!sessionManager.isVibrationEnabled()) return;
        try {
            Vibrator vibrator;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager vm = (VibratorManager) appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                vibrator = vm != null ? vm.getDefaultVibrator() : null;
            } else {
                vibrator = (Vibrator) appContext.getSystemService(Context.VIBRATOR_SERVICE);
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE));
            }
        } catch (Throwable ignored) {
        }
    }
}
