# Why1Time — 使用者手冊

使用 Magisk 在 Android 12+ 上錄製受保護的螢幕和音訊。

## 快速開始

1. 從 Releases 下載 `Why1Time-installer-v*.zip` 並在 PC 上解壓縮。
2. 在手機上開啟 Developer options 和 USB debugging，然後連接 PC。
3. Magisk 31.1 或更新：開啟 Magisk，進入 Superuser 分頁，按 + 並開啟 Shell。舊版 Magisk：核准 root 請求。
4. 執行 `install-why1time.cmd`（Windows）或 `install-why1time.sh`（Linux/macOS）。
5. 重新啟動後開啟 Why1Time，確認 helper 已連線。

## 應用程式如何運作

| 部分 | 作用 | 權限 |
|---|---|---|
| Why1Time 應用程式 | 面板、設定、儲存檔案 | 一般應用程式，無 root |
| Helper | 錄製螢幕和音訊 | 系統使用者（UID 1000） |
| Magisk 模組 | 開機時啟動 helper | 數秒 root |

流程：

1. Helper 等待手勢或應用程式命令。
2. 應用程式開啟玻璃面板。
3. 選擇 Screenshot、Video 或 Audio。
4. Helper 建立安全的虛擬顯示並/或錄製音訊。
5. 應用程式把檔案存到 MediaStore。

Stop、螢幕關閉或應用程式關閉：helper 停止錄製並釋放一切。應用程式沒有網路、沒有廣告，也從不呼叫 `su`。它透過本機 socket 與 helper 通訊，helper 只接受已安裝的應用程式。

## root 如何運作

1. 你解鎖 bootloader：這會清除手機所有資料。
2. 你透過修補 boot image 安裝 Magisk。
3. 你安裝 Why1Time 模組（透過安裝程式或 Magisk 應用程式）。
4. 每次開機時 `service.sh` 以 root 執行，用 `su 1000 -c ...` 啟動 helper，然後結束。
5. Helper 檢查自己是 UID 1000，並拒絕其他任何 UID。

沒有 root 程序常駐。Magisk 是 systemless 的：系統分割區不變，也不觸碰 SELinux 政策。

## 功能

### 錄製

| 功能 | 作用 | 檔案 |
|---|---|---|
| Screenshot | 全解析度 PNG，也包括 `FLAG_SECURE` 視窗 | `Pictures/Why1Time` |
| Video | 30 fps H.264 MP4，品質 Native/75 %/50 %，有音訊則一起錄 | `Movies/Why1Time` |
| Audio | M4A（AAC），僅聲音 | `Music/Why1Time` |

### 音訊來源

| 來源 | 錄製內容 |
|---|---|
| 自動（預設） | 在系統、通話/VoIP 和麥克風之間自動選擇 |
| 系統（媒體） | 影片、語音訊息、音樂 |
| 通話和 VoIP | 電話通話和 WhatsApp/VoIP |
| 麥克風 | 手機麥克風 |

媒體音量為 0 時仍錄製系統和通話音；音量不變。

### 如何開啟面板

| 方式 | 用法 |
|---|---|
| 長按 Recents | 按住方形鍵 0.4 秒。短按開啟 Recents。僅限三鍵導覽。 |
| 懸浮氣泡 | 在設定中開啟後點擊。可拖到任意位置。用於手勢導覽。 |
| Quick Settings 磚 | 新增 Why1Time 磚。服務關閉時開啟應用程式，否則開啟面板。 |
| 顯示覆蓋層 | 應用程式內按鈕。需要開啟 Accessibility 服務。 |

### 面板和應用程式

| 元素 | 作用 |
|---|---|
| 玻璃面板 | Screenshot、Video、Audio、全部停止、關閉；錄製時顯示狀態 |
| 應用程式 — 狀態 | Helper 連線和版本、Accessibility 開/關、Accessibility 與顯示覆蓋層按鈕 |
| 快速錄製 | 相同的 Screenshot、Video 和 Audio 按鈕 |
| 設定 | 音訊來源、影片品質、懸浮氣泡 |
| 最近錄製和 Info | 最近檔案清單；應用程式/helper 版本、Unlicense 授權、無追蹤 |

檔名為 `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`。helper 日誌在 `/data/adb/modules/why1time/helper.log`（logcat: `Why1Time`）。

## 優點

- 錄製 `FLAG_SECURE` 視窗，例如 WhatsApp view-once 照片和影片。
- 即使音量為 0 也錄製系統和通話/VoIP 音訊。
- 無網路權限、無廣告、無遙測。
- 應用程式無 root；root 僅在開機時用於啟動 helper。
- 移除 Magisk 容易：系統分割區沒有改動。

## 缺點和限制

- 需要 Android 12+、已解鎖的 bootloader 和 Magisk。
- 解鎖 bootloader 會清除資料，並可能破壞 Play Integrity（銀行、支付）。
- DRM 內容（Netflix 等）仍然黑屏。
- 靜止畫面 = 一格影片；錄製時不支援旋轉。
- 真實 Magisk 手機上的部分檢查仍未完成：模組開機、WhatsApp view-once、真實通話、VoIP 音訊、通話時喇叭。

## 風險

- root 給手機完全控制權：惡意模組或應用程式可以讀取和修改一切。
- bootloader 解鎖 = 遺失或借出時更不安全。
- 給 ADB 授予 Shell 就等於給任何允許 USB 偵錯的 PC root。
- 錄製未加密，可能包含敏感資料。
- bootloader 解鎖可能導致銀行應用程式和 OTA 更新拒絕運作。

## 還原

1. 連接手機後執行 `uninstall-why1time.cmd`（Windows）或 `uninstall-why1time.sh`（Linux/macOS）。
2. 或：在 Magisk 中刪除 Why1Time 模組，在 Accessibility 中關閉 "Why1Time overlay"，並解除安裝應用程式。
3. 重新啟動手機：helper 停止，模組消失。
4. 移除 Magisk：還原原始 boot image（Magisk 備份或 firmware）並重新啟動。
5. bootloader 仍處於解鎖狀態；重新鎖定會再次清除資料。

錄製檔案留在 `Pictures/Why1Time`、`Movies/Why1Time` 和 `Music/Why1Time`。模組只在 `/data/adb/modules/why1time`（重新啟動前在 `modules_update`）。

## 如果出錯

- `Magisk was not found` → 在已解鎖 bootloader 的手機上安裝 Magisk。
- `Root access was denied` → 在 Magisk 中允許 Shell（Superuser，+）。
- `Helper 未連線` → 檢查 Magisk 中 Why1Time 模組是否開啟並重新啟動。
- 影片或截圖全黑 → DRM 內容。
- 安裝失敗 → 閱讀 `[ERROR]` 和 `[SOLUTION]` 並照步驟做。

## 下一步

開啟 Why1Time 應用程式，確認頂部顯示「Helper 已連線」。
