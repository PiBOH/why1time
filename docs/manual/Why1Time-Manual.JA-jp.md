# Why1Time — ユーザーマニュアル

Magisk を使って Android 12+ で保護された画面と音声を記録します。

## クイックスタート

1. Releases から `Why1Time-installer-v*.zip` をダウンロードし、PC で展開します。
2. スマートフォンで開発者向けオプションと USB デバッグを有効にし、PC に接続します。
3. Magisk 31.1 以降: Magisk を開き、Superuser タブで + を押し、Shell を有効にします。古い Magisk: root リクエストを承認します。
4. `install-why1time.cmd` (Windows) または `install-why1time.sh` (Linux/macOS) を実行します。
5. 再起動後、Why1Time を開いて helper が接続されているか確認します。

## アプリの仕組み

| 部分 | 役割 | 権限 |
|---|---|---|
| Why1Time アプリ | パネル、設定、ファイル保存 | 通常アプリ、root なし |
| Helper | 画面と音声を記録 | システムユーザー (UID 1000) |
| Magisk モジュール | 起動時に helper を開始 | 数秒間の root |

流れ:

1. Helper はジェスチャーかアプリからの命令を待ちます。
2. アプリがガラスパネルを開きます。
3. Screenshot、Video、Audio を選びます。
4. Helper が安全な仮想ディスプレイを作成し、必要なら音声も記録します。
5. アプリがファイルを MediaStore に保存します。

Stop、画面オフ、アプリ終了: helper は記録を止め、すべてを解放します。アプリにインターネット、広告はなく、`su` を呼ぶこともありません。helper とはローカル socket で通信し、helper はインストール済みのアプリだけを受け付けます。

## root の仕組み

1. bootloader を解除します: これでスマートフォンのデータはすべて消えます。
2. boot image をパッチして Magisk をインストールします。
3. Why1Time モジュールをインストールします（インストーラーか Magisk アプリから）。
4. 起動のたびに `service.sh` が root として動き、`su 1000 -c ...` で helper を開始して終了します。
5. Helper は自分が UID 1000 か確認し、他の UID はすべて拒否します。

root プロセスは残りません。Magisk は systemless で、システムパーティションは変わらず、SELinux ポリシーにも触れません。

## 機能

### 記録

| 機能 | 内容 | ファイル |
|---|---|---|
| Screenshot | フル解像度 PNG、`FLAG_SECURE` ウィンドウも | `Pictures/Why1Time` |
| Video | 30 fps H.264 MP4、画質 Native/75 %/50 %、音声があれば同時録音 | `Movies/Why1Time` |
| Audio | M4A (AAC)、音声のみ | `Music/Why1Time` |

### 音声ソース

| ソース | 記録するもの |
|---|---|
| 自動（既定） | システム、通話/VoIP、マイクから自動選択 |
| システム（メディア） | 動画、ボイスメッセージ、音楽 |
| 通話と VoIP | 電話通話と WhatsApp/VoIP |
| マイク | スマートフォンのマイク |

メディア音量が 0 でもシステム音と通話音は記録されます。音量は変わりません。

### パネルの開き方

| 方法 | 使い方 |
|---|---|
| Recents 長押し | 四角ボタンを 0.4 秒押す。短いタップは Recents。3 ボタンナビゲーション専用。 |
| フローティングバブル | 設定で有効にしてタップ。好きな場所へドラッグ。ジェスチャーナビゲーション向け。 |
| Quick Settings タイル | Why1Time タイルを追加。サービス停止中はアプリ、動作中はパネルを開く。 |
| オーバーレイを表示 | アプリ内のボタン。Accessibility サービスが有効なこと。 |

### パネルとアプリ

| 要素 | 内容 |
|---|---|
| ガラスパネル | Screenshot、Video、Audio、すべて停止、閉じる。記録中は状態を表示 |
| アプリ — 状態 | Helper 接続とバージョン、Accessibility on/off、Accessibility とオーバーレイを表示のボタン |
| クイック記録 | 同じ Screenshot、Video、Audio ボタン |
| 設定 | 音声ソース、動画画質、フローティングバブル |
| 最近の記録と Info | 最近のファイル一覧、アプリ/helper バージョン、Unlicense ライセンス、追跡なし |

ファイル名は `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`。helper ログは `/data/adb/modules/why1time/helper.log`（logcat: `Why1Time`）。

## 利点

- WhatsApp の view-once 写真や動画などの `FLAG_SECURE` ウィンドウを記録できます。
- 音量 0 でもシステム音と通話/VoIP 音を記録できます。
- インターネット権限なし、広告なし、テレメトリーなし。
- アプリに root なし。root は起動時に helper を開始するだけで使います。
- Magisk の解放が簡単: システムパーティションに変更なし。

## 欠点と制限

- Android 12+、bootloader 解除、Magisk が必要です。
- bootloader 解除でデータが消え、Play Integrity が壊れることがあります（銀行、決済）。
- DRM コンテンツ（Netflix など）は黒いままです。
- 静止画面 = 1 フレームの動画。記録中の回転は未対応。
- 実機 Magisk での確認が未完了: モジュール起動、WhatsApp view-once、実際の通話、VoIP 音声、通話中のスピーカー。

## リスク

- root はスマートフォンの全制御を与えます: 悪意あるモジュールやアプリがすべてを読み書きできます。
- bootloader 解除 = 紛失や貸し出し時の安全性が低下します。
- ADB に Shell を許可すると、USB デバッグを許可したどの PC にも root を与えます。
- 記録は暗号化されず、機密データを含む可能性があります。
- bootloader 解除により銀行アプリや OTA 更新が動作を拒否することがあります。

## 元に戻す

1. スマートフォンを接続した状態で `uninstall-why1time.cmd` (Windows) または `uninstall-why1time.sh` (Linux/macOS) を実行します。
2. または: Magisk で Why1Time モジュールを削除し、Accessibility で "Why1Time overlay" をオフにし、アプリをアンインストールします。
3. スマートフォンを再起動: helper は停止し、モジュールは消えます。
4. Magisk を外す: 元の boot image を復元（Magisk のバックアップか firmware）して再起動します。
5. bootloader は解除されたままです。再ロックするとデータが再び消えます。

記録ファイルは `Pictures/Why1Time`、`Movies/Why1Time`、`Music/Why1Time` に残ります。モジュールは `/data/adb/modules/why1time` にのみ存在します（再起動前は `modules_update`）。

## うまくいかないとき

- `Magisk was not found` → bootloader 解除済みのスマートフォンに Magisk を入れてください。
- `Root access was denied` → Magisk で Shell を許可してください（Superuser、+）。
- `Helper 未接続` → Magisk で Why1Time モジュールが有効か確認し、再起動してください。
- 動画やスクリーンショットが黒い → DRM コンテンツ。
- インストール失敗 → `[ERROR]` と `[SOLUTION]` を読み、手順に従ってください。

## 次のステップ

Why1Time アプリを開き、上部に「Helper 接続済み」と表示されるか確認してください。
