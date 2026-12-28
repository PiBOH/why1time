# Why1Time — 用户手册

使用 Magisk 在 Android 12+ 上录制受保护的屏幕和音频。

## 快速开始

1. 从 Releases 下载 `Why1Time-installer-v*.zip` 并在 PC 上解压。
2. 在手机上开启 Developer options 和 USB debugging，然后连接 PC。
3. Magisk 31.1 或更新：打开 Magisk，进入 Superuser 标签，按 + 并开启 Shell。旧版 Magisk：批准 root 请求。
4. 运行 `install-why1time.cmd`（Windows）或 `install-why1time.sh`（Linux/macOS）。
5. 重启后打开 Why1Time，确认 helper 已连接。

## 应用如何工作

| 部分 | 作用 | 权限 |
|---|---|---|
| Why1Time 应用 | 面板、设置、保存文件 | 普通应用，无 root |
| Helper | 录制屏幕和音频 | 系统用户（UID 1000） |
| Magisk 模块 | 启动时启动 helper | 数秒 root |

流程：

1. Helper 等待手势或应用命令。
2. 应用打开玻璃面板。
3. 选择 Screenshot、Video 或 Audio。
4. Helper 创建安全的虚拟显示并/或录制音频。
5. 应用把文件保存到 MediaStore。

Stop、屏幕关闭或应用关闭：helper 停止录制并释放一切。应用没有网络、没有广告，也从不调用 `su`。它通过本地 socket 与 helper 通信，helper 只接受已安装的应用。

## root 如何工作

1. 你解锁 bootloader：这会清除手机所有数据。
2. 你通过修补 boot image 安装 Magisk。
3. 你安装 Why1Time 模块（通过安装程序或 Magisk 应用）。
4. 每次启动时 `service.sh` 以 root 运行，用 `su 1000 -c ...` 启动 helper，然后退出。
5. Helper 检查自己是 UID 1000，并拒绝其他任何 UID。

没有 root 进程常驻。Magisk 是 systemless 的：系统分区不变，也不触碰 SELinux 策略。

## 功能

### 录制

| 功能 | 作用 | 文件 |
|---|---|---|
| Screenshot | 全分辨率 PNG，也包括 `FLAG_SECURE` 窗口 | `Pictures/Why1Time` |
| Video | 30 fps H.264 MP4，质量 Native/75 %/50 %，有音频则一起录 | `Movies/Why1Time` |
| Audio | M4A（AAC），仅声音 | `Music/Why1Time` |

### 音频来源

| 来源 | 录制内容 |
|---|---|
| 自动（默认） | 在系统、通话/VoIP 和麦克风之间自动选择 |
| 系统（媒体） | 视频、语音消息、音乐 |
| 通话和 VoIP | 电话通话和 WhatsApp/VoIP |
| 麦克风 | 手机麦克风 |

媒体音量为 0 时仍录制系统和通话音；音量不变。

### 如何打开面板

| 方式 | 用法 |
|---|---|
| 长按 Recents | 按住方形键 0.4 秒。短按打开 Recents。仅限三键导航。 |
| 悬浮气泡 | 在设置中开启后点击。可拖到任意位置。用于手势导航。 |
| Quick Settings 磁贴 | 添加 Why1Time 磁贴。服务关闭时打开应用，否则打开面板。 |
| 显示覆盖层 | 应用内按钮。需要开启 Accessibility 服务。 |

### 面板和应用

| 元素 | 作用 |
|---|---|
| 玻璃面板 | Screenshot、Video、Audio、全部停止、关闭；录制时显示状态 |
| 应用 — 状态 | Helper 连接和版本、Accessibility 开/关、Accessibility 与显示覆盖层按钮 |
| 快速录制 | 相同的 Screenshot、Video 和 Audio 按钮 |
| 设置 | 音频来源、视频质量、悬浮气泡 |
| 最近录制和 Info | 最近文件列表；应用/helper 版本、Unlicense 许可证、无追踪 |

文件名为 `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`。helper 日志在 `/data/adb/modules/why1time/helper.log`（logcat: `Why1Time`）。

## 优点

- 录制 `FLAG_SECURE` 窗口，例如 WhatsApp view-once 照片和视频。
- 即使音量为 0 也录制系统和通话/VoIP 音频。
- 无网络权限、无广告、无遥测。
- 应用无 root；root 仅在启动时用于启动 helper。
- 卸载 Magisk 容易：系统分区没有改动。

## 缺点和限制

- 需要 Android 12+、已解锁的 bootloader 和 Magisk。
- 解锁 bootloader 会清除数据，并可能破坏 Play Integrity（银行、支付）。
- DRM 内容（Netflix 等）仍然黑屏。
- 静止画面 = 一帧视频；录制时不支持旋转。
- 真实 Magisk 手机上的部分检查仍未完成：模块启动、WhatsApp view-once、真实通话、VoIP 音频、通话时扬声器。

## 风险

- root 给手机完全控制权：恶意模块或应用可以读取和修改一切。
- bootloader 解锁 = 丢失或借出时更不安全。
- 给 ADB 授予 Shell 就等于给任何允许 USB 调试的 PC root。
- 录制未加密，可能包含敏感数据。
- bootloader 解锁可能导致银行应用和 OTA 更新拒绝运行。

## 还原

1. 连接手机后运行 `uninstall-why1time.cmd`（Windows）或 `uninstall-why1time.sh`（Linux/macOS）。
2. 或：在 Magisk 中删除 Why1Time 模块，在 Accessibility 中关闭 "Why1Time overlay"，并卸载应用。
3. 重启手机：helper 停止，模块消失。
4. 移除 Magisk：恢复原始 boot image（Magisk 备份或 firmware）并重启。
5. bootloader 仍处于解锁状态；重新锁定会再次清除数据。

录制文件留在 `Pictures/Why1Time`、`Movies/Why1Time` 和 `Music/Why1Time`。模块只在 `/data/adb/modules/why1time`（重启前在 `modules_update`）。

## 如果出错

- `Magisk was not found` → 在已解锁 bootloader 的手机上安装 Magisk。
- `Root access was denied` → 在 Magisk 中允许 Shell（Superuser，+）。
- `Helper 未连接` → 检查 Magisk 中 Why1Time 模块是否开启并重启。
- 视频或截图全黑 → DRM 内容。
- 安装失败 → 阅读 `[ERROR]` 和 `[SOLUTION]` 并照步骤做。

## 下一步

打开 Why1Time 应用，确认顶部显示"Helper 已连接"。
