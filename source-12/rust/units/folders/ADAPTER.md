本單元狀態為 **NOT_INTEGRATED**，品質檢查 **NOT_PASS（size）**。只有受控 ASCII fixture 的原生外部服務／JNI 事件序列和回傳狀態已對齊；沒有真實檔案系統 provider、Android 掃描替換或速度證明。

核心 `ScannerState::scan_folders` 以 `FolderIo` 保留原列舉順序、DT_UNKNOWN／DT_LNK 分類 stat、已知 DT_DIR 的 metadata stat、hidden／dot 篩選先後及同一次 stat 重用。路徑使用同一個可重用 Vec，配置以 try_reserve 回報 ScanError；每筆 DirEntry 使用固定 256-byte stack buffer。Callback 的 pending exception／clear／刪除 local ref／關閉 DIR 與 cancellation byte 分別處理。原 fsScanFolders 不輪詢 cancel、會清 callback exception 的怪行為只作歷史 oracle，不能套成新版 App 取消或例外契約。

fixture 的整份 entries、事件 JSON 與整份輸出只用於測試；JSON／serde 配置不是 production 可失敗配置保證。Vec 容量成長、int32 count overflow 的額外 guard、配置失敗、NewStringUTF 失敗與真實 errno／readdir error 未有原指令 golden，不能宣稱完整 allocator／失敗路徑等價。核心錯誤明列 Allocation／Unsupported／Overflow；傳輸層才轉 Java 例外文字。

後續真正 FS 邊界應由一次 native 列舉供應 DirEntry 及已取得的 stat，避免 Java listFiles 再 Rust 重掃、逐項 Java metadata 或為 MediaDates 再列一次目錄。現在11.0.29的 MediaDates 需要完整子項（含非圖片及隱藏項）、毫秒／birth／arrival／generation 契約；僅有 D callbacks 與 int32 秒數不足。如何在原 callback 時序之前供給完整觀察、共用現有 stat、處理必要額外 metadata 與有限記憶體，仍未實證，不能增加新快取或假定日期資料完整。

Unicode／實際檔名編碼、EXIF、新格式、真實 symlink、64bit handle、現取消及例外傳遞尚未接合。E-Ink 完整圖準備才換頁／保留舊圖／無動畫、reader、selection 與使用者新增日期功能全需保留；整合前必須核對 /Users/jason/Rust/QuickPic/rust/feature-retention.json，並另驗真實 FS／日期／取消接合及實機不慢。此次未改 App、scanner、日期、APK 或 Android 設備。
