package edu.hitsz.musicmanager;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;

import java.util.HashMap;
import java.util.Map;

import edu.hitsz.R;

public final class AudioManager {

    public static final String SOUND_BULLET = "bullet";
    public static final String SOUND_BULLET_HIT = "bullet_hit";
    public static final String SOUND_BOMB_EXPLOSION = "bomb_explosion";
    public static final String SOUND_GAME_OVER = "game_over";
    public static final String SOUND_SUPPLY = "supply_effect";

    private static Context appContext;
    private static boolean soundEnabled = true;

    private static MediaPlayer bgmPlayer;
    private static MediaPlayer bossBgmPlayer;
    private static SoundPool soundPool;
    private static final Map<String, Integer> soundIds = new HashMap<>();

    private AudioManager() {
    }

    public static synchronized void init(Context context) {
        if (context == null) {
            return;
        }
        if (appContext == null) {
            appContext = context.getApplicationContext();
        }
        if (soundPool == null) {
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            soundPool = new SoundPool.Builder()
                    .setAudioAttributes(audioAttributes)
                    .setMaxStreams(8)
                    .build();
            loadSounds();
        }
    }

    private static void loadSounds() {
        if (soundPool == null || appContext == null) {
            return;
        }
        soundIds.put(SOUND_BULLET, soundPool.load(appContext, R.raw.bullet, 1));
        soundIds.put(SOUND_BULLET_HIT, soundPool.load(appContext, R.raw.bullet_hit, 1));
        soundIds.put(SOUND_BOMB_EXPLOSION, soundPool.load(appContext, R.raw.bomb_explosion, 1));
        soundIds.put(SOUND_GAME_OVER, soundPool.load(appContext, R.raw.game_over, 1));
        soundIds.put(SOUND_SUPPLY, soundPool.load(appContext, R.raw.get_supply, 1));
    }

    public static synchronized void setSoundEnabled(boolean enabled) {
        soundEnabled = enabled;
        if (!soundEnabled) {
            stopAll();
        }
    }

    public static synchronized boolean isSoundEnabled() {
        return soundEnabled;
    }

    public static synchronized void playBGM() {
        if (!soundEnabled || appContext == null) {
            return;
        }
        if (bossBgmPlayer != null && bossBgmPlayer.isPlaying()) {
            return;
        }
        bgmPlayer = startLoopPlayer(bgmPlayer, R.raw.bgm);
    }

    public static synchronized void playBossBGM() {
        if (!soundEnabled || appContext == null) {
            return;
        }
        stopPlayer(bgmPlayer);
        bgmPlayer = null;
        bossBgmPlayer = startLoopPlayer(bossBgmPlayer, R.raw.bgm_boss);
    }

    public static synchronized void stopBGM() {
        stopPlayer(bgmPlayer);
        bgmPlayer = null;
    }

    public static synchronized void stopBossBGM() {
        stopPlayer(bossBgmPlayer);
        bossBgmPlayer = null;
        playBGM();
    }

    public static synchronized void playSound(String soundType) {
        if (!soundEnabled || soundPool == null) {
            return;
        }
        Integer soundId = soundIds.get(soundType);
        if (soundId == null || soundId == 0) {
            return;
        }
        soundPool.play(soundId, 1.0f, 1.0f, 1, 0, 1.0f);
    }

    public static synchronized void onPause() {
        if (bgmPlayer != null && bgmPlayer.isPlaying()) {
            bgmPlayer.pause();
        }
        if (bossBgmPlayer != null && bossBgmPlayer.isPlaying()) {
            bossBgmPlayer.pause();
        }
    }

    public static synchronized void onResume() {
        if (!soundEnabled) {
            return;
        }
        if (bossBgmPlayer != null) {
            bossBgmPlayer.start();
            return;
        }
        if (bgmPlayer != null) {
            bgmPlayer.start();
            return;
        }
        playBGM();
    }

    public static synchronized void stopAll() {
        stopPlayer(bgmPlayer);
        stopPlayer(bossBgmPlayer);
        bgmPlayer = null;
        bossBgmPlayer = null;
    }

    public static synchronized void release() {
        stopAll();
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
        soundIds.clear();
    }

    private static MediaPlayer startLoopPlayer(MediaPlayer currentPlayer, int resId) {
        stopPlayer(currentPlayer);
        MediaPlayer player = MediaPlayer.create(appContext, resId);
        if (player == null) {
            return null;
        }
        player.setLooping(true);
        player.start();
        return player;
    }

    private static void stopPlayer(MediaPlayer player) {
        if (player == null) {
            return;
        }
        if (player.isPlaying()) {
            player.stop();
        }
        player.release();
    }
}
