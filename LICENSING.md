# 授權範圍

本倉庫新增的 Java 程式（`src/`）、Python 修補與建置腳本（`scripts/`）、主機測試（`tests/`）及文件採用 [MIT License](LICENSE)，著作權署名為 Jason Chen。

建置所用的原始 APK 包含歷史 QuickPic 程式、上游修改與第三方資源。MIT 授權只涵蓋本倉庫新增內容，不會把原始 APK 或建置後 APK 的所有內容重新授權為 MIT。

本專案採用的上游來源為 [WSTxda／QP-Gallery-Releases](https://github.com/WSTxda/QP-Gallery-Releases)。整理本倉庫時，上游的 GitHub 授權欄位未提供授權資訊，也未找到 LICENSE 檔案。這份來源套件只收錄新增內容，歷史 App 程式與資源由建置時提供的基底 APK 載入。

11.0.0 Release 的 APK 保留歷史 App 與第三方內容，並加入本倉庫的修補。歷史內容的完整授權與再散布依據目前尚未查明；倉庫的 MIT 標示適用於已明列的新增檔案範圍。

歷史來源與貢獻者見 [NOTICE.md](NOTICE.md) 和 [CONTRIBUTORS.md](CONTRIBUTORS.md)。

## `source-12/`（第 12 版原始碼）

`source-12/` 收錄第 12 版的 Android Java 原始碼、Rust 工作區與建置腳本。其中由歷史 QuickPic 反編譯、再改寫而來的部分，其授權與再散布依據同樣尚未查明；上述 MIT 標示只涵蓋 Jason Chen 新增的內容。建置腳本內含作者本機路徑，需自行調整。
