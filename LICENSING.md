# 授權範圍

本倉庫新增的 Java 程式（`src/`）、Python 修補與建置腳本（`scripts/`）、主機測試（`tests/`）及文件採用 [MIT License](LICENSE)，著作權署名為 Jason Chen。

建置所用的原始 APK 包含歷史 QuickPic 程式、上游修改與第三方資源。MIT 授權只涵蓋本倉庫新增內容，不會把原始 APK 或建置後 APK 的所有內容重新授權為 MIT。

本專案採用的上游來源為 [WSTxda／QP-Gallery-Releases](https://github.com/WSTxda/QP-Gallery-Releases)。整理本倉庫時，上游的 GitHub 授權欄位未提供授權資訊，也未找到 LICENSE 檔案。11.x 的修補工具會從建置時提供的基底 APK 載入歷史程式與資源。

11.0.0 Release 的 APK 保留歷史 App 與第三方內容，並加入本倉庫的修補。歷史內容的完整授權與再散布依據目前尚未查明；倉庫的 MIT 標示適用於已明列的新增檔案範圍。

歷史來源與貢獻者見 [NOTICE.md](NOTICE.md) 和 [CONTRIBUTORS.md](CONTRIBUTORS.md)。

## 第 12 版的程式碼與附件

主線暫不收錄原先的 `source-12/`。既有的 12.2.7 和 12.3.7 標籤都保留了 12.2.7 時期的該目錄。GitHub 自動提供的 Source code 壓縮檔是標籤所指向的倉庫快照，與對應 APK 的實際建置來源可能不同。

12.3.7 的 `QuickPic-Eink-12.3.7-maintenance-only.zip` 僅收錄五個維護類別與三個測試，無法單獨建置 APK。倉庫的 MIT 授權範圍以 [LICENSE](LICENSE) 所列為準，未擴及整份附件、歷史 QuickPic 程式、上游修改或第三方素材。

The MIT license covers only the contributions listed in [LICENSE](LICENSE). Historical snapshots may contain earlier QuickPic code and third-party assets. The 12.3.7 maintenance archive contains five added classes and three tests. Neither that archive nor the tagged snapshot provides the full build source for the 12.3.7 APK.
