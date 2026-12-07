# 快圖 E-Ink Android 原始碼

目前工作版為 **12.2.6（12020600）**。本批依11.0.29原碼集中移植，先保存未驗證版，再做13項Rust與10組Android核心探針；完整紀錄見 task-422。12.2.5檢查點及來源快照保留。12.2.3 的改名 Batch 1 保留。 `src/main/java/` 是唯一 Android 生產 Java 源樹。Rust 從 QuickPic 根目錄的 Cargo workspace 重編，不借用舊 APK 的 DEX、ELF 或分批 Java。要找某個畫面、JNI 模組或相容性合約，從 [架構與交接](ARCHITECTURE.md) 開始。

Batch 1 的核心入口為 `PictureViewerController`、`ThumbnailGridController`、`AlbumListController`、`ThumbnailDiskCache`、`PictureLoader`、`PictureDecodeTask` 與 `FolderScanRequest`，並涵蓋它們的緊密回呼與工作類。類別、方法和欄位的舊新簽章見 [改名對照表](RENAME_MAP.md)，機器可讀版本為 [rename-map.json](rename-map.json)。改名透過完整 javac 型別／符號解析同步引用，並清除已確認的反編譯合成存取方法；不在此批改寫演算法。

**反編譯結果轉成可編譯 Java、語意改名、人工重寫是三件不同的事。** 過往「剩餘 0 / 1,671」只描述可編譯 Java 轉寫的遷移狀態，不表示原有 1,671 類都已語意改名或人工重寫。Batch 1 的改名進度以當版符號清冊與前後稽核數據計算。

## 從零建置與簽章

在 QuickPic 根目錄執行以下一條指令。輸出須是本機專案內未建立或空白的目錄。可加 `--cargo-target-dir target/progressive/task422/cargo` 重用同專案的Cargo中間產物；不讀舊APK、DEX或Java作編譯輸入。省略簽章參數只產出已對齊的 `快圖Eink-12.2.6-unsigned.apk`。

```sh
/opt/anaconda3/bin/python -B app/build.py \
  --out-dir target/progressive/v12.2.6-local
```

正式簽章在該命令加上 `--keystore "$release_keystore" --pass-file "$release_pass_file"`。兩個變數請指向已授權的既有金鑰與密碼檔。密碼內容只交由 apksigner 讀取，建置命令記錄會隱藏簽章參數。驗收的公憑證 SHA-256 為 `6b9e851e7642ca5db7b3305be3a0a54fe30bf8b95e07f7a9ab35c18c0843af77`。

需要現有 Android Platform 36、Build Tools 36.0.0、JDK、共用 Rust 工具鏈、離線 Cargo 快取及雙 Android ARM targets。NDK 預設唯讀掛載本機 `tools/android-ndk-r30-darwin.dmg`，建置後卸載；可用 `--ndk-image` 或 `--ndk-bin` 改用既有工具。腳本不安裝工具，也不讀歷史產物。依序以 aapt2 編資源、Cargo 離線雙 ARM 建置並 strip、javac、D8、打包、16 KiB zipalign、簽章與驗章。三條舊 API shim 只在 javac classpath，無執行實作出貨。

## 發行驗證

1. 依專案規則先確認本機 Cargo 鎖檔、暫存和 AVD 工作目錄。從全新輸出執行上述建置，並用 sandbox 測試拒絕讀歷史 APK、分批 Java 與 apktool。當版 build log、sandbox 拒絕證據與 APK SHA-256 寫入 `target/progressive/v12.2.4/evidence/`。
2. 用受檢的專案暫存設定 `TMPDIR` 和 `CARGO_TARGET_DIR`，載入 `/Users/jason/Rust/env.sh` 後執行 `cargo test --offline --locked`。 `/bin/sh rust/progressive/tests/task418_prepare.sh` 在發行輸出仍有 `build/classes` 時編測試 fixture、探針與 JVM 合約，並檢查改名後的宣告保留與動畫反射合約。
3. 在建置沙盒外對正式輸出執行 `app/verification/compare_release.py` 與 `app/verification/clean_build_receipt.py`，各以發行輸出目錄為唯一參數。它們分別驗證 DEX／JNI／Manifest／資源及收錄建置證據。這個階段才唯讀開啟歷史基準。不要把比較工具塞回發行建置。
4. 以同一顆 SHA-256 執行 `/bin/sh rust/progressive/tests/task418_dual.sh 29 34`。它逐台使用 `emulator-5662`，包含 11.0.29 並排、API 29 的 12 輪 ABBA、API 34 SAF、雙端功能及完整 crash buffer。用 `QP_PROGRESSIVE_VERSION=12.2.4` 跑 `rust/progressive/tests/compare_screens.py` 彙整截圖。對照筆數、非相同畫面和 ABBA 門檻須按當次資料判定。
5. 清理前保留原始驗證結果、兩端完整 crash read 與失敗輪次。通過後才歸檔，比對本機和兩份 ACASIS APK 的大小、SHA-256，並重查保護區。

本批同步更新 `rust/app/src/reader_native/caller.rs` 內 JNI 查找用的類別、欄位、方法及 descriptor 字串，使它們對上新 Java 名稱。雙 ARM `.so` 因此可能與 12.2.2 不同；發行核對會列出逐 ABI 差異與原因，仍要求原有 JNI 宣告和匯出集合不變、去符號與 16 KiB 對齊，且 `res/` 的二進位資源保持相同。這些查找名稱更動不增加 JNI 呼叫次數。

產品與驗證分開。`migration-provenance.json` 保存一次性匯入的來源與舊雜湊，不作為編譯輸入，也不表示取得重新散布授權。12.2.3 的結案紀錄位置為 `rust/codex-tasks/task-417-closure-summary.md`；尚未產生的紀錄或尚未通過的門檻，不視為已完成驗收。
