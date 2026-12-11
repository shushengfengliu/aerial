# 夜航定制版（Aerial for Skyworth 8H57）

本仓库是 [pengchujin/aerial-tv](https://github.com/pengchujin/aerial-tv) 的定制分支，基线 **v2.25**，
目标设备：**创维 8H57 K7D（Hi3751V551 / Android 5.1.1 / 1.5 GB RAM / 已 root）**。

上游保持为 `upstream` 远程，定制改动集中在 `main`。

```sh
git remote -v
# origin    https://github.com/shushengfengliu/aerial.git
# upstream  https://github.com/pengchujin/aerial-tv.git
```

## 定制内容

| 功能 | 说明 |
|---|---|
| 视频声音开关 | 默认开，`video_sound`，切换即时生效（`LaunchedEffect` 重生 player 音量） |
| 手机页文件互传 | `/api/files/send|get|delete|install`，单文件上限 4 GB，流式写盘 256 KB/块 |
| 装完自动删包 | `auto_delete_apk`，默认开；`PACKAGE_ADDED`/`PACKAGE_REPLACED` 后 1.5 s 删；取消或失败不删 |
| 提取安装包 | 桌面应用菜单项，只读复制 APK 到文件目录，进手机页列表 |
| 缓冲压缩 | 壁纸播放器缓冲 12 MB，适配 1.5 GB 内存 |
| 目录回退 | SD 卡可写用 `Download/Aerial`，否则回退到 App 私有 `files/downloads`，安装走 FileProvider |
| 服务自愈 | 下载断线关流（FD 泄漏）、上传 10 分钟上限、60 秒端口看门狗 |

## 跟随上游

| 补丁 | 内容 |
|---|---|
| #1857 | Android 5 上 `setStreamMute` 抛异常导致 Aerial 退出，改为 `runCatching` 保护 |
| #1945 | 关键帧软解回退：名单内的解码器都不存在时，退到电视列出的任意 AOSP 软解 |

上游 v2.26–v2.28 其余 26 个提交为其它品牌机型适配（TCL / 海信 / Philips / JMGO / 万播等），未采纳。

## 版本对应

| versionName | versionCode | 内容 |
|---|---|---|
| 3.0 | 300 | 上游 v2.25 + 声音开关 + 8H57 优化 |
| 3.1 | 301 | 声音开关即时生效 |
| 3.2 | 302 | 文件互传 |
| 3.3 | 303 | 自动删包 + 提取安装包 |
| 3.4 | 304 | 服务三处加固 + 存储回退 |
| 3.5 | 305 | 摘入上游 #1857、#1945 |
| **3.6** | **306** | 更新检查改指向本仓库 Releases，不再检测官方版本 |

## 编译

```sh
JAVA_HOME=<jdk20> ANDROID_HOME=<sdk> ./gradlew assembleStandardRelease
```

需要 JDK 20（上游用 `jvmToolchain`）。`local.properties` 写 `sdk.dir`，不入库。
签名沿用 `keystore.properties`（不入库），所有版本同签名可覆盖安装。
