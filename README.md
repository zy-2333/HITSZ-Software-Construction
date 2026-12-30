# 软件工程实验

**哈尔滨工业大学（深圳） · HITSZ**　｜　Android · Java · Gradle · SQLite

Android 客户端负责触控、游戏循环和本地排行榜，独立 Java 服务端负责双人房间和对战消息。只体验单机模式时，直接运行客户端即可。相关的 [软件构造桌面版](https://github.com/zy-2333/HITSZ-AircraftWar) 使用 Java Swing。

## 从界面追踪到服务端

| 模块 | 实现入口 | 作用 |
| --- | --- | --- |
| 启动与难度 | [MainActivity](app/src/main/java/edu/hitsz/MainActivity.java) · [DifficultyActivity](app/src/main/java/edu/hitsz/DifficultyActivity.java) | 模式选择、联机参数与游戏启动 |
| 游戏循环 | [MySurfaceView](app/src/main/java/edu/hitsz/MySurfaceView.java) · [飞行器](app/src/main/java/edu/hitsz/aircraft) | 触控、绘制、敌机、子弹和碰撞 |
| 道具与音效 | [supply](app/src/main/java/edu/hitsz/supply) · [AudioManager](app/src/main/java/edu/hitsz/musicmanager/AudioManager.java) | 道具效果和音频状态 |
| 排行榜 | [ScoreDatabaseHelper](app/src/main/java/edu/hitsz/db/ScoreDatabaseHelper.java) · [RankingActivity](app/src/main/java/edu/hitsz/RankingActivity.java) | 保存成绩、读取和展示排名 |
| 双人对战 | [NetworkBattleClient](app/src/main/java/edu/hitsz/network/NetworkBattleClient.java) · [SocketBattleServer](NetworkServer/src/main/java/edu/hitsz/server/SocketBattleServer.java) | 创建或加入房间、同步分数与结局 |

## 编译 Android 客户端

使用 Android Studio 打开仓库根目录，配置 JDK 17 和 Android SDK 36。同步 Gradle 后选择 `app`，在 API 30 及以上的设备或模拟器上运行。构建参数见 [app/build.gradle.kts](app/build.gradle.kts)。

```bash
./gradlew :app:assembleDebug
```

Windows PowerShell 使用 `.\gradlew.bat :app:assembleDebug`。调试包生成在 `app/build/outputs/apk/debug/`。

## 启动双人对战

从根目录编译独立服务端。服务端只依赖 JDK，默认监听端口为 `9999`。

```bash
javac -encoding UTF-8 -d build/server NetworkServer/src/main/java/edu/hitsz/server/SocketBattleServer.java
java -cp build/server edu.hitsz.server.SocketBattleServer 9999
```

1. 在两台客户端中选择联机模式。Android 模拟器连接宿主机时可用 `10.0.2.2`，真机请填写同一实验网络中的服务器地址。
2. 两端使用相同房间号和不同玩家标识。第一位玩家收到 `WAITING_PEER`，第二位加入后双方收到 `MATCH_READY`。
3. 游戏中通过 `SCORE` 同步成绩，结束时通过 `DEAD` 传递最终分数。对端退出后可检查 `PEER_LEFT` 消息。

服务端使用教学用的明文 Socket 协议，适合在受控局域网中演示。仓库不含本机 SDK 路径、签名文件或玩家记录。
