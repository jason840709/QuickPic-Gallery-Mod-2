此單元移植原 x86 `fsScanFolders` 的受控流程，尚未接入 App。原 76 個 fixture（同一 handle 共77次掃描）先由原機器指令執行，再透過 Java 薄外殼取得結果；不是以 Python 重寫分類規則作標準。另錄25個傳輸錯誤，最後101/101完全相同。

品質檢查狀態：**NOT_PASS（僅 size）**。fmt、clippy、四項 Rust tests、unsafe 註解、build／API 與101/101 behavior 均通過。工具把124行 Java ProcessBuilder transport當作原始碼分母；實際被移植的原函數是 x86 ELF 0x4ed0..0x5400（1328 bytes、325條反組譯指令含 padding），不是這個 wrapper。未改 gate 規則、未刪 guard／壓排版或搬 fixture 隱藏大小。

| 區段 | 實際行號 | physical LOC | effective LOC |
|---|---:|---:|---:|
| 核心／imports |1–183|183|176|
| Fixture／transport |184–451|268|265|
| Rust tests |452–498|47|47|
| Rust 合計 |1–498|498|488|
| Java 薄 wrapper |1–136|136|124|

physical包含空白與註解；effective排除空白與整行註解，合計與gate一致。指令數與C/C++原始碼LOC不是同一單位；沒有用它取代工具分母使失敗變成功。Rust core 零 unsafe，generated JNI 七處 unsafe 各有 SAFETY 註解，僅是 host test bridge。

原始 artifact：/Users/jason/Rust/QuickPic/rust/reference/native-legacy/x86/libqpicjni156.so，SHA256 5277d455bff687ce8749709d22002dc84fcdbde951a9290c2e26fbaa268823df。兩份4.5.2來源中的同ABI native bytes亦相同；Java、UI、cache契約不由此推論相同。45個 oracle 依賴與原76／舊187／209記錄由 verify_oracle.py 核對；原始 recording 沒有修改。

`folders_case(String)` 只供有界測試，核心公開方法和 FolderIo 是未接合邊界。投影保留每次 scan 全欄位及所有外部服務事件；只排除 native_begin/native_end 的內部指令／opaque handle 診斷，opendir opaque pointer轉為成功bool。原始完整紀錄仍獨立保留。未知與接合條件見 ADAPTER.md。

重新生成 Java 後須套用 patch_java_null.py；它只在已確認的單一 seam恢復原IllegalArgumentException null契約。Cargo沿共用 /Users/jason/Rust/QuickPic/target、shared Cargo_HOME、release/offline，未建另一份依賴輸出。未做 bench；模擬器耗時不能視為原生效能。未做 lift、shadow 或 App整合，品質大小問題尚待處理，不能稱單元完全完成。
