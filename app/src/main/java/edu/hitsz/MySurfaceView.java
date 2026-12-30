package edu.hitsz;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.aircraft.BossEnemyFactory;
import edu.hitsz.aircraft.EliteEnemy;
import edu.hitsz.aircraft.EliteEnemyFactory;
import edu.hitsz.aircraft.ElitePlusEnemy;
import edu.hitsz.aircraft.ElitePlusEnemyFactory;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.aircraft.MobEnemyFactory;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.game.ImageManager;
import edu.hitsz.musicmanager.AudioManager;
import edu.hitsz.network.BattleConfig;
import edu.hitsz.network.NetworkBattleClient;
import edu.hitsz.supply.AbstractSupply;
import edu.hitsz.supply.BloodSupply;
import edu.hitsz.supply.BombSupply;
import edu.hitsz.supply.BulletPlusSupply;
import edu.hitsz.supply.FireSupply;

public class MySurfaceView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private static final int FRAME_SLEEP_MS = 16;
    private static final int MAX_ENEMY_NUMBER = 5;
    private static final int NETWORK_PING_INTERVAL_FRAMES = 180;
    private static final int HUD_LEFT_PX = 24;
    private static final int HUD_FIRST_LINE_BASELINE_PX = 56;
    private static final int HUD_LINE_HEIGHT_PX = 56;
    private static final int HUD_EXTRA_TOP_MARGIN_DP = 8;

    private final SurfaceHolder surfaceHolder;
    private final Paint textPaint;
    private final Paint bossHpBgPaint;
    private final Paint bossHpPaint;
    private final Paint bossHpBorderPaint;
    private final Random random = new Random();

    private Thread gameThread;
    private volatile boolean running = false;

    private int screenWidth = 480;
    private int screenHeight = 800;

    private ImageManager imageManager;
    private HeroAircraft heroAircraft;
    private final List<AbstractAircraft> enemies = new ArrayList<>();
    private final List<BaseBullet> heroBullets = new ArrayList<>();
    private final List<BaseBullet> enemyBullets = new ArrayList<>();
    private final List<AbstractSupply> supplies = new ArrayList<>();

    private final MobEnemyFactory mobEnemyFactory = new MobEnemyFactory();
    private final EliteEnemyFactory eliteEnemyFactory = new EliteEnemyFactory();
    private final ElitePlusEnemyFactory elitePlusEnemyFactory = new ElitePlusEnemyFactory();
    private final BossEnemyFactory bossEnemyFactory = new BossEnemyFactory();

    private int frameCount = 0;
    private int score = 0;
    private boolean gameOver = false;
    private boolean localDead = false;
    private boolean localDeadNotified = false;
    private boolean gameOverSoundPlayed = false;
    private boolean bossBgmPlaying = false;
    private String difficulty = DifficultyActivity.DIFFICULTY_NORMAL; // 难度参数
    private final boolean networkMode;
    private final BattleConfig battleConfig;
    private final NetworkBattleClient sharedNetworkBattleClient;
    private NetworkBattleClient networkBattleClient;
    private volatile int peerScore = 0;
    private volatile boolean peerDead = false;
    private volatile String peerPlayerId = "对手";
    private volatile String networkStatus = "单机";
    private volatile long networkRttMs = -1L;
    private int lastSyncedScore = -1;
    private int hudTopSafeOffsetPx;
    
    // 游戏结束回调接口
    public interface OnGameOverListener {
        void onGameOver(int score, String difficulty, boolean networkMode, int peerScore, String peerPlayerId, String networkStatus);
    }
    
    private OnGameOverListener onGameOverListener;

    // 难度相关参数
    private int enemySpawnInterval = 40; // 敌机生成间隔（帧数）
    private int mobHp = 30;              // Mob 敌机 HP
    private int eliteHp = 60;            // Elite 敌机 HP
    private int elitePlusHp = 90;        // ElitePlus 敌机 HP
    private int heroShootInterval = 18;  // 英雄射击间隔（帧数）
    private int enemyShootInterval = 50; // 敌机射击间隔（帧数）
    private int enemyMaxNumber = 7;
    private boolean bossEnabled = true;
    private int bossThreshold = 400;
    private int bossThresholdStep = 400;
    private int bossHp = 1000;
    private static final int BOSS_SCORE_REWARD = 50;

    public MySurfaceView(Context context) {
        this(context, DifficultyActivity.DIFFICULTY_NORMAL, null, null);
    }

    public void setOnGameOverListener(OnGameOverListener listener) {
        this.onGameOverListener = listener;
    }
    public MySurfaceView(Context context, String difficulty) {
        this(context, difficulty, null, null);
    }

    public MySurfaceView(Context context, String difficulty, BattleConfig battleConfig) {
        this(context, difficulty, battleConfig, null);
    }

    public MySurfaceView(Context context, String difficulty, BattleConfig battleConfig, NetworkBattleClient sharedNetworkBattleClient) {
        super(context);
        surfaceHolder = getHolder();
        surfaceHolder.addCallback(this);

        textPaint = new Paint();
        textPaint.setAntiAlias(true);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(48f);

        bossHpBgPaint = new Paint();
        bossHpBgPaint.setColor(Color.WHITE);
        bossHpPaint = new Paint();
        bossHpPaint.setColor(Color.RED);
        bossHpBorderPaint = new Paint();
        bossHpBorderPaint.setStyle(Paint.Style.STROKE);
        bossHpBorderPaint.setStrokeWidth(2f);
        bossHpBorderPaint.setColor(Color.BLACK);

        this.battleConfig = battleConfig;
        this.sharedNetworkBattleClient = sharedNetworkBattleClient;
        this.networkMode = battleConfig != null && battleConfig.isValid();
        refreshHudSafeOffset();

        // 保存难度参数
        this.difficulty = difficulty;
        
        // 根据难度设置游戏参数
        setDifficulty(difficulty);

        setFocusable(true);
        setOnTouchListener(new OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent motionEvent) {
                if (heroAircraft == null) {
                    return true;
                }
                if (motionEvent.getAction() == MotionEvent.ACTION_DOWN || motionEvent.getAction() == MotionEvent.ACTION_MOVE) {
                    float x = clamp(motionEvent.getX(), heroAircraft.getWidth() / 2.0f, screenWidth - heroAircraft.getWidth() / 2.0f);
                    float y = clamp(motionEvent.getY(), heroAircraft.getHeight() / 2.0f, screenHeight - heroAircraft.getHeight() / 2.0f);
                    heroAircraft.setLocation(x, y);
                }
                return true;
            }
        });
    }

    private void setDifficulty(String difficulty) {
        switch (difficulty) {
            case DifficultyActivity.DIFFICULTY_EASY:
                // 简单难度：敌机生成慢，HP 低，射击频率低
                enemySpawnInterval = 60;
                mobHp = 20;
                eliteHp = 40;
                elitePlusHp = 60;
                heroShootInterval = 18; // 保持不变
                enemyShootInterval = 100; // 降低 50% 射击频率
                enemyMaxNumber = 5;
                bossEnabled = false;
                bossThreshold = Integer.MAX_VALUE;
                bossThresholdStep = Integer.MAX_VALUE;
                bossHp = 1000;
                break;
            case DifficultyActivity.DIFFICULTY_HARD:
                // 困难难度：敌机生成快，HP 高，射击频率高
                enemySpawnInterval = 25;
                mobHp = 40;
                eliteHp = 80;
                elitePlusHp = 120;
                heroShootInterval = 18; // 保持不变
                enemyShootInterval = 25; // 提升 50% 射击频率
                enemyMaxNumber = 8;
                bossEnabled = true;
                bossThreshold = 500;
                bossThresholdStep = 500;
                bossHp = 1030;
                break;
            case DifficultyActivity.DIFFICULTY_NORMAL:
            default:
                // 普通难度：默认参数
                enemySpawnInterval = 40;
                mobHp = 30;
                eliteHp = 60;
                elitePlusHp = 90;
                heroShootInterval = 18;
                enemyShootInterval = 50;
                enemyMaxNumber = 7;
                bossEnabled = true;
                bossThreshold = 400;
                bossThresholdStep = 400;
                bossHp = 1000;
                break;
        }
    }

    @Override
    public void surfaceCreated(@NonNull SurfaceHolder holder) {
        imageManager = new ImageManager(getContext());
        AbstractFlyingObject.updateScreenBounds(screenWidth, screenHeight);
        refreshHudSafeOffset();
        initGameObjects();
        running = true;
        gameThread = new Thread(this, "aircraft-game-loop");
        gameThread.start();
    }

    @Override
    public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int width, int height) {
        screenWidth = width;
        screenHeight = height;
        AbstractFlyingObject.updateScreenBounds(screenWidth, screenHeight);
        refreshHudSafeOffset();
        if (heroAircraft != null) {
            heroAircraft.setLocation(screenWidth / 2.0f, screenHeight * 0.8f);
        }
    }

    @Override
    public void surfaceDestroyed(@NonNull SurfaceHolder holder) {
        running = false;
        stopNetworkSession();
        if (gameThread != null) {
            try {
                gameThread.join();
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Override
    public void run() {
        while (running) {
            update();
            drawFrame();
            try {
                Thread.sleep(FRAME_SLEEP_MS);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void initGameObjects() {
        Bitmap heroBmp = imageManager.hero;
        heroAircraft = new HeroAircraft(screenWidth / 2.0f, screenHeight * 0.8f, 100, heroBmp.getWidth(), heroBmp.getHeight());
        
        enemies.clear();
        heroBullets.clear();
        enemyBullets.clear();
        supplies.clear();
        score = 0;
        frameCount = 0;
        gameOver = false;
        localDead = false;
        localDeadNotified = false;
        gameOverSoundPlayed = false;
        bossBgmPlaying = false;
        peerScore = 0;
        peerDead = false;
        peerPlayerId = "对手";
        networkRttMs = -1L;
        lastSyncedScore = -1;
        networkStatus = networkMode ? "连接中" : "单机";

        if (networkMode) {
            if (sharedNetworkBattleClient != null && sharedNetworkBattleClient.isConnected()) {
                networkBattleClient = sharedNetworkBattleClient;
                attachNetworkListener(networkBattleClient);
                networkStatus = "匹配完成";
            } else {
                startNetworkSession();
            }
        }
    }

    private void update() {
        if (gameOver || heroAircraft == null) {
            return;
        }

        frameCount++;

        if (networkMode && networkBattleClient != null && frameCount % NETWORK_PING_INTERVAL_FRAMES == 0) {
            networkBattleClient.sendPing(System.currentTimeMillis());
        }

        if (localDead) {
            if (!localDeadNotified && networkBattleClient != null) {
                networkBattleClient.sendDead(score);
                localDeadNotified = true;
            }
            if (peerDead) {
                finishGame();
            }
            return;
        }

        checkAndCreateBoss();

        if (frameCount % enemySpawnInterval == 0) {
            spawnEnemy();
        }
        if (frameCount % heroShootInterval == 0) {
            heroBullets.addAll(heroAircraft.shoot());
        }
        if (frameCount % enemyShootInterval == 0) {
            for (AbstractAircraft enemy : enemies) {
                enemyBullets.addAll(enemy.shoot());
            }
        }

        for (AbstractAircraft enemy : enemies) {
            enemy.forward();
            if (enemy.getLocationY() > screenHeight + enemy.getHeight()) {
                enemy.vanish();
            }
        }
        for (BaseBullet bullet : heroBullets) {
            bullet.forward();
            if (bullet.getLocationY() < -bullet.getHeight()) {
                bullet.vanish();
            }
        }
        for (BaseBullet bullet : enemyBullets) {
            bullet.forward();
            if (bullet.getLocationY() > screenHeight + bullet.getHeight()) {
                bullet.vanish();
            }
        }
        for (AbstractSupply supply : supplies) {
            supply.forward();
        }

        checkCollisions();
        removeInvalidObjects();

        if (networkMode && networkBattleClient != null && score != lastSyncedScore) {
            networkBattleClient.sendScore(score);
            lastSyncedScore = score;
        }

        if (!gameOver && bossBgmPlaying && !hasActiveBoss()) {
            switchToNormalBgm();
        }

        if (heroAircraft.getHp() <= 0) {
            localDead = true;
            if (!gameOverSoundPlayed) {
                AudioManager.stopAll();
                AudioManager.playSound(AudioManager.SOUND_GAME_OVER);
                gameOverSoundPlayed = true;
            }

            if (networkMode) {
                if (!localDeadNotified && networkBattleClient != null) {
                    networkBattleClient.sendDead(score);
                    localDeadNotified = true;
                }
                if (peerDead) {
                    finishGame();
                }
            } else {
                finishGame();
            }
        }
    }

    private void checkAndCreateBoss() {
        if (!bossEnabled || score < bossThreshold || hasActiveBoss()) {
            return;
        }
        if (enemies.size() >= enemyMaxNumber) {
            return;
        }

        AbstractAircraft boss = bossEnemyFactory.createEnemy(
                screenWidth / 2.0f,
                Math.max(imageManager.boss.getHeight() / 2.0f, screenHeight * 0.16f),
                imageManager.boss
        );
        boss.setHp(bossHp);
        enemies.add(boss);
        bossThreshold += bossThresholdStep;
        switchToBossBgm();
    }

    private boolean hasActiveBoss() {
        for (AbstractAircraft enemy : enemies) {
            if (!enemy.notValid() && enemy instanceof BossEnemy) {
                return true;
            }
        }
        return false;
    }

    private void spawnEnemy() {
        if (enemies.size() >= enemyMaxNumber) {
            return;
        }
        double typeRandom = random.nextDouble();
        if (typeRandom < 0.12) {
            // ElitePlus 敌机
            AbstractAircraft elitePlus = elitePlusEnemyFactory.createEnemy(
                randomX(imageManager.elitePlus), 
                -imageManager.elitePlus.getHeight(), 
                imageManager.elitePlus
            );
            // 手动设置 HP（因为工厂类还没有支持难度参数）
            elitePlus.setHp(elitePlusHp);
            enemies.add(elitePlus);
            return;
        }
        if (typeRandom < 0.37) {
            // Elite 敌机
            AbstractAircraft elite = eliteEnemyFactory.createEnemy(
                randomX(imageManager.elite), 
                -imageManager.elite.getHeight(), 
                imageManager.elite
            );
            elite.setHp(eliteHp);
            enemies.add(elite);
            return;
        }
        // Mob 敌机
        AbstractAircraft mob = mobEnemyFactory.createEnemy(
            randomX(imageManager.mob), 
            -imageManager.mob.getHeight(), 
            imageManager.mob
        );
        mob.setHp(mobHp);
        enemies.add(mob);
    }

    private void checkCollisions() {
        for (BaseBullet heroBullet : heroBullets) {
            if (heroBullet.notValid()) {
                continue;
            }
            for (AbstractAircraft enemy : enemies) {
                if (!enemy.notValid() && enemy.crash(heroBullet)) {
                    enemy.decreaseHp(heroBullet.getPower());
                    AudioManager.playSound(AudioManager.SOUND_BULLET_HIT);
                    heroBullet.vanish();
                    if (enemy.notValid()) {
                        if (enemy instanceof BossEnemy) {
                            score += BOSS_SCORE_REWARD;
                            switchToNormalBgm();
                        } else if (enemy instanceof ElitePlusEnemy) {
                            score += 30;
                        } else if (enemy instanceof EliteEnemy) {
                            score += 20;
                        } else {
                            score += 10;
                        }
                        supplies.addAll(((edu.hitsz.aircraft.Enemy) enemy).onCrash());
                    }
                }
            }
        }

        for (BaseBullet enemyBullet : enemyBullets) {
            if (!enemyBullet.notValid() && heroAircraft.crash(enemyBullet)) {
                heroAircraft.decreaseHp(enemyBullet.getPower());
                AudioManager.playSound(AudioManager.SOUND_BULLET_HIT);
                enemyBullet.vanish();
            }
        }

        for (AbstractAircraft enemy : enemies) {
            if (!enemy.notValid() && heroAircraft.crash(enemy)) {
                heroAircraft.decreaseHp(9999);
                enemy.vanish();
            }
        }

        for (AbstractSupply supply : supplies) {
            if (supply.notValid()) {
                continue;
            }
            if (heroAircraft.crash(supply) || supply.crash(heroAircraft)) {
                if (supply instanceof BloodSupply) {
                    heroAircraft.increaseHp(((BloodSupply) supply).getHealAmount());
                    AudioManager.playSound(AudioManager.SOUND_SUPPLY);
                } else if (supply instanceof BombSupply) {
                    applyBombEffect();
                } else if (supply instanceof FireSupply) {
                    heroAircraft.activateFireEnhancement();
                    AudioManager.playSound(AudioManager.SOUND_SUPPLY);
                } else if (supply instanceof BulletPlusSupply) {
                    heroAircraft.activateSuperFireEnhancement();
                    AudioManager.playSound(AudioManager.SOUND_SUPPLY);
                }
                supply.vanish();
            }
        }
    }

    private void removeInvalidObjects() {
        removeInvalid(enemies);
        removeInvalid(heroBullets);
        removeInvalid(enemyBullets);
        removeInvalid(supplies);
    }

    private <T extends edu.hitsz.basic.AbstractFlyingObject> void removeInvalid(List<T> list) {
        Iterator<T> iterator = list.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().notValid()) {
                iterator.remove();
            }
        }
    }

    private void drawFrame() {
        Canvas canvas = surfaceHolder.lockCanvas();
        if (canvas == null) {
            return;
        }
        try {
            drawGame(canvas);
        } finally {
            surfaceHolder.unlockCanvasAndPost(canvas);
        }
    }

    private void drawGame(Canvas canvas) {
        drawBackground(canvas);

        if (heroAircraft != null) {
            drawCenteredBitmap(canvas, imageManager.hero, heroAircraft.getLocationX(), heroAircraft.getLocationY());
        }

        for (AbstractAircraft enemy : enemies) {
            drawCenteredBitmap(canvas, getEnemyBitmap(enemy), enemy.getLocationX(), enemy.getLocationY());
            if (enemy instanceof BossEnemy) {
                drawBossHpBar(canvas, (BossEnemy) enemy);
            }
        }
        for (BaseBullet bullet : heroBullets) {
            drawCenteredBitmap(canvas, imageManager.heroBullet, bullet.getLocationX(), bullet.getLocationY());
        }
        for (BaseBullet bullet : enemyBullets) {
            drawCenteredBitmap(canvas, imageManager.enemyBullet, bullet.getLocationX(), bullet.getLocationY());
        }
        for (AbstractSupply supply : supplies) {
            Bitmap supplyBitmap = imageManager.getSupplyBitmap(supply);
            if (supplyBitmap != null) {
                drawCenteredBitmap(canvas, supplyBitmap, supply.getLocationX(), supply.getLocationY());
            }
        }

        int hudX = HUD_LEFT_PX;
        int hudBaseLineY = hudTopSafeOffsetPx + HUD_FIRST_LINE_BASELINE_PX;

        canvas.drawText("Score: " + score, hudX, hudBaseLineY, textPaint);
        if (heroAircraft != null) {
            canvas.drawText("HP: " + heroAircraft.getHp(), hudX, hudBaseLineY + HUD_LINE_HEIGHT_PX, textPaint);
        }
        if (networkMode) {
            canvas.drawText("Peer: " + peerScore, hudX, hudBaseLineY + HUD_LINE_HEIGHT_PX * 2, textPaint);
            String netText = "Net: " + networkStatus + (networkRttMs >= 0 ? (" " + networkRttMs + "ms") : "");
            canvas.drawText(netText, hudX, hudBaseLineY + HUD_LINE_HEIGHT_PX * 3, textPaint);
            if (peerDead) {
                canvas.drawText("对手已阵亡", hudX, hudBaseLineY + HUD_LINE_HEIGHT_PX * 4, textPaint);
            }
            if (localDead && !peerDead && !gameOver) {
                canvas.drawText("你已阵亡，等待对手结束...", Math.max(24, screenWidth / 2.0f - 230), screenHeight / 2.0f + 80, textPaint);
            }
        }
        if (gameOver) {
            canvas.drawText("Game Over", screenWidth / 2.0f - 120, screenHeight / 2.0f, textPaint);
        }
    }

    private void drawBackground(Canvas canvas) {
        // 根据难度获取对应的背景图片
        Bitmap bg = imageManager.getBackgroundByDifficulty(difficulty);
        if (bg == null) {
            canvas.drawColor(Color.BLACK);
            return;
        }
        canvas.drawBitmap(bg, null, new android.graphics.Rect(0, 0, screenWidth, screenHeight), null);
    }

    private void drawCenteredBitmap(Canvas canvas, Bitmap bitmap, float centerX, float centerY) {
        canvas.drawBitmap(bitmap, centerX - bitmap.getWidth() / 2.0f, centerY - bitmap.getHeight() / 2.0f, null);
    }

    private void refreshHudSafeOffset() {
        hudTopSafeOffsetPx = resolveStatusBarHeight() + dpToPx(HUD_EXTRA_TOP_MARGIN_DP);
    }

    private int resolveStatusBarHeight() {
        int resourceId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (resourceId > 0) {
            return getResources().getDimensionPixelSize(resourceId);
        }
        return dpToPx(24);
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private float randomX(Bitmap bitmap) {
        return bitmap.getWidth() / 2.0f + random.nextInt(Math.max(1, screenWidth - bitmap.getWidth()));
    }

    private Bitmap getEnemyBitmap(AbstractAircraft enemy) {
        if (enemy instanceof BossEnemy) {
            return imageManager.boss;
        }
        if (enemy instanceof ElitePlusEnemy) {
            return imageManager.elitePlus;
        }
        if (enemy instanceof EliteEnemy) {
            return imageManager.elite;
        }
        return imageManager.mob;
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private void drawBossHpBar(Canvas canvas, BossEnemy boss) {
        int barWidth = 220;
        int barHeight = 16;
        int left = (int) (boss.getLocationX() - barWidth / 2.0f);
        int top = (int) (boss.getLocationY() - boss.getHeight() / 2.0f - 28);
        int right = left + barWidth;
        int bottom = top + barHeight;

        canvas.drawRect(left, top, right, bottom, bossHpBgPaint);
        float hpRatio = boss.getHp() <= 0 ? 0f : (float) boss.getHp() / (float) boss.getMaxHp();
        int hpRight = left + (int) (barWidth * hpRatio);
        canvas.drawRect(left, top, hpRight, bottom, bossHpPaint);
        canvas.drawRect(left, top, right, bottom, bossHpBorderPaint);
    }

    private void switchToBossBgm() {
        if (gameOver || bossBgmPlaying) {
            return;
        }
        AudioManager.playBossBGM();
        bossBgmPlaying = true;
    }

    private void switchToNormalBgm() {
        if (gameOver || !bossBgmPlaying) {
            return;
        }
        AudioManager.stopBossBGM();
        bossBgmPlaying = false;
    }

    private void startNetworkSession() {
        stopNetworkSession();
        if (!networkMode || battleConfig == null) {
            return;
        }
        networkBattleClient = new NetworkBattleClient(battleConfig, null);
        attachNetworkListener(networkBattleClient);
        networkBattleClient.connect();
    }

    private void attachNetworkListener(NetworkBattleClient client) {
        if (client == null) {
            return;
        }
        client.setListener(new NetworkBattleClient.Listener() {
            @Override
            public void onConnected() {
                networkStatus = "已连接";
            }

            @Override
            public void onPeerJoin(String peerPlayerId) {
                if (peerPlayerId != null && !peerPlayerId.trim().isEmpty()) {
                    MySurfaceView.this.peerPlayerId = peerPlayerId;
                }
                networkStatus = "匹配完成";
            }

            @Override
            public void onPeerScore(String peerPlayerId, int score) {
                if (peerPlayerId != null && !peerPlayerId.trim().isEmpty()) {
                    MySurfaceView.this.peerPlayerId = peerPlayerId;
                }
                peerScore = score;
            }

            @Override
            public void onPeerDead(String peerPlayerId, int finalScore) {
                if (peerPlayerId != null && !peerPlayerId.trim().isEmpty()) {
                    MySurfaceView.this.peerPlayerId = peerPlayerId;
                }
                peerScore = finalScore;
                peerDead = true;
                networkStatus = "对手已结束";
            }

            @Override
            public void onPong(long rttMillis) {
                networkRttMs = rttMillis;
            }

            @Override
            public void onStatus(String status) {
                if (status != null && !status.trim().isEmpty()) {
                    networkStatus = status;
                    if ("PEER_LEFT".equals(status)) {
                        peerDead = true;
                    }
                }
            }

            @Override
            public void onDisconnected(String reason) {
                networkStatus = reason == null ? "连接断开" : reason;
                peerDead = true;
            }
        });
    }

    private void stopNetworkSession() {
        if (networkBattleClient != null) {
            networkBattleClient.close();
            networkBattleClient = null;
        }
    }

    private void finishGame() {
        if (gameOver) {
            return;
        }
        gameOver = true;
        stopNetworkSession();

        if (!gameOverSoundPlayed) {
            AudioManager.stopAll();
            AudioManager.playSound(AudioManager.SOUND_GAME_OVER);
            gameOverSoundPlayed = true;
        }

        if (onGameOverListener != null) {
            onGameOverListener.onGameOver(score, difficulty, networkMode, peerScore, peerPlayerId, networkStatus);
        }
    }

    private void applyBombEffect() {
        AudioManager.playSound(AudioManager.SOUND_BOMB_EXPLOSION);

        for (AbstractAircraft enemy : enemies) {
            if (enemy.notValid()) {
                continue;
            }
            if (enemy instanceof BossEnemy) {
                continue;
            }
            if (enemy instanceof ElitePlusEnemy) {
                int decrease = Math.max(1, enemy.getHp() / 2);
                enemy.decreaseHp(decrease);
            } else {
                enemy.vanish();
            }
        }

        for (BaseBullet bullet : enemyBullets) {
            if (!bullet.notValid()) {
                bullet.vanish();
            }
        }
    }
}
