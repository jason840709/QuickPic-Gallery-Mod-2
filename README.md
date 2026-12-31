<p align="right">
  <strong>繁體中文</strong> · <a href="README.en.md">English</a>
</p>

<p align="center">
  <img src="assets/QuickPic-icon.png" width="132" alt="快圖 · QuickPic Gallery Mod II 圖示">
</p>

<h1 align="center">快圖 · QuickPic Gallery Mod II</h1>

<p align="center"><strong>以打造世界上最快的圖片瀏覽器為目標，徹底重寫核心的 Android 看圖軟體。</strong></p>

<p align="center">
  適用於 Android 手機、平板與電子紙閱讀器，專注於大圖庫的快速開啟、順暢滑動與漫畫閱讀。<br>
  <strong>v12.5.3（Rust 重構版）· Android 5.0+（ARM64 / ARMv7）· Jason Chen</strong>
</p>

<table align="center">
  <tr>
    <td align="center">
      <strong>關於這個專案</strong><br><br>
      由 Jason Chen 獨立維護，延續自 <a href="https://github.com/WSTxda/QP-Gallery-Releases">WSTxda 的 QuickPic Gallery Mod</a>（非官方專案）。<br>
      保留經典快圖輕巧直覺的操作方式，從第 12 版起徹底重構並以 Rust 重寫核心，讓大圖庫打開更快、滑動更順。<br><br>
      <a href="https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/download/v12.5.3/QuickPic-Eink-12.5.3.apk"><strong>下載 v12.5.3（Rust 重構版 APK）</strong></a> · <a href="https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/download/v11.0.29/QuickPic-Gallery-Mod-2-11.0.29.apk">下載 v11.0.29（經典補丁最終版 APK）</a><br>
      <sub><a href="CHANGELOG.md">更新紀錄</a> · <a href="FAQ.md">常見問題</a> · <a href="VALIDATION.md">驗證方式</a></sub>
    </td>
  </tr>
</table>

## 為什麼要重寫快圖

經典的 Android 看圖軟體「快圖（QuickPic）」一直以輕快聞名，但原本的程式年代久遠、留有不少問題，也越來越難應付現在的手機架構與龐大圖庫。

早期的第 11 版是透過反編譯原版 APK 打補丁來維護，能做的修改有限，很難從底層調整掃描、快取與載入流程。因此從第 12 版開始，整個專案徹底重構，用 Rust 重寫核心（Android 介面與部分邏輯仍使用 Java），整理成一套能自行從原始碼建置並長期維護的新 App。

這次重寫的目標是做出**世界上最快的圖片瀏覽器**。即使圖庫裡有幾萬甚至上百萬張圖片，分散在數千到上萬個資料夾，我也希望一打開快圖就能看到圖片，滑動時縮圖跟得上手指。

## 立即下載與版本選擇

本專案提供兩個版本系列，支援 **Android 5.0 以上**裝置。一般使用者直接安裝最新的 **Rust 重構版**即可。

| 版本系列 | 最新版本 | 說明與適用對象 | 下載 |
| --- | --- | --- | --- |
| **Rust 重構版**（推薦） | v12.5.3 | 從第 12 版起的新架構，核心以 Rust 重寫，可直接改進掃描、快取、預讀、縮放與修正問題。原生支援 ARM64 與 ARMv7，包含僅支援 64 位元的現代裝置。 | [直接下載 APK](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/download/v12.5.3/QuickPic-Eink-12.5.3.apk) · [發行頁](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/tag/v12.5.3) |
| **經典補丁最終版** | v11.0.29 | 透過原版 APK 反編譯打補丁的最後版本，供習慣或需要保留舊版架構的使用者選用。 | [直接下載 APK](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/download/v11.0.29/QuickPic-Gallery-Mod-2-11.0.29.apk) · [發行頁](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/tag/v11.0.29) |

- **兩版可並存**　Rust 重構版與經典補丁最終版可以同時安裝在同一台裝置上，互不覆蓋。
- **更新與設定**　同系列版本可直接覆蓋更新。v11 與 v12 之間的設定不會自動轉移。第 12 版可用「設定備份」匯出設定。

## 加快首頁載入與滑動時的縮圖顯示

改用 Rust 核心之後，第 12 版直接重新設計了相簿掃描、縮圖載入與翻頁預讀的順序，讓裝置把算力先花在眼前看得到的地方：

- **首頁優先載入**　開啟軟體時，會依螢幕能顯示的相簿數量優先載入首頁封面。在裝置資源足夠時，再並行載入其餘相簿。
- **新資料夾優先處理**　剛放進記憶卡或裝置裡的新資料夾，一被掃描發現就能優先核對並顯示，不用枯等所有舊相簿全部檢查完。
- **捲動與看圖分清輕重**　快速捲動時優先載入畫面內可見的縮圖，暫緩畫面外的預讀。等手指停下來看圖，先解碼眼前這一頁，再開始預讀前後頁。

### 目前可查的實測紀錄

下列數據皆標明對應環境與比較基準，並反映目前階段的實際量測結果（上述數萬資料夾、百萬張圖片為架構設計追求的規模，並非實測數據）：

- **實機首頁顯示（v12.5.3）**　在大我 Bigme B1051C 電子紙閱讀器的一次實機紀錄中，單一來源已有 3,681 筆相簿紀錄，從發出掃描請求到畫完首頁 20 張封面共花費 **1.66 秒**。此數據代表首頁封面顯示時間，並非全部相簿掃描完成，也不包含電子紙面板本身的物理刷新時間。
- **大圖庫掃描與搜尋（Linux 主機測試，v12.4.2 相較早期 Rust 版 v12.3.7）**　在 5,000 個資料夾、共 50 萬張 JPEG 的測試環境下，完整首次掃描速度約為 **5 倍**，重開後的完整掃描約為 **4 倍**（v12.4.2 單輪測試）。在 12,000 筆檔名中搜尋「漫畫」的速度約為 **16 倍**。

<details>
<summary>補充測試｜12.5.3 與 11.0.29 的電子紙縮放運算</summary>

在 Apple M3 的 Mac 上，將兩張合成圖從 2400 × 3200 縮到 1200 × 1600。兩版使用同一批圖片，預熱後各交錯跑 10 次，取耗時中位數。兩版輸出逐像素一致。

| 縮放演算法 | 12.5.3 相對 11.0.29 的速度 |
| --- | ---: |
| 面積取樣 | 兩張圖皆約 4 倍 |
| Lanczos3（細節密集圖） | 約 2 倍 |
| Lanczos3（大片純色區域） | 約 3 倍 |

僅量測縮放運算，不含解碼、儲存讀取與畫面刷新。

</details>

## 閱讀與電子紙專屬功能

除了手機與平板的日常看圖，本專案也針對漫畫閱讀與電子紙閱讀器加入了多項實用調整（其中部分功能在 11 版即已提供）：

- **關閉翻頁轉場動畫（保留動圖）**　可在 `設定 → 投影片 → 動畫 → 轉場動畫` 選擇「無」，避免換頁動畫造成殘影或閃爍，同時保留 GIF 與動畫 WebP 的正常播放。
- **閱讀與電子紙設定**（`設定 → 閱讀與電子紙`）：
  - **點擊翻頁**　提供六種點擊區域配置，並支援區域反轉，單手或左右手都能順手操作。
  - **頁碼顯示**　看漫畫或大量圖集時能隨時掌握目前頁數。
  - **閱讀器模式**　等下一頁完整載入後再切換畫面，減少電子紙中途重繪帶來的閃爍（切換時會多一點等待時間，詳見 [READER_MODE.md](READER_MODE.md)）。
  - **E-ink 渲染優化**　預設為原始顯示，需要讓漫畫細線與灰階網點更乾淨時，可自選面積取樣或 Lanczos3 縮放演算法（詳見 [EINK-RENDERING.md](EINK-RENDERING.md)）。
- **閱讀器屏保圖片裁切**　在圖片的「設為」選單中，可直接裁切出適合閱讀器待機畫面的屏保圖，可自訂尺寸與儲存位置，支援相容的文石 BOOX 和大我 B1051C，也可另存為 PNG（詳見 [SCREENSAVER.md](SCREENSAVER.md)）。

## 日常圖庫管理

- **相簿來源切換與記憶**　可切換不同的相簿來源，並記住你的上次選擇。
- **快捷按鈕拖曳排序**　常用操作按鈕可以拖曳調整順序。
- **設定匯出與匯入**　方便備份個人偏好，或在新裝置上快速套用。
- **隱藏相簿與投影片間隔**　支援隱藏不想公開顯示的相簿，並可自訂投影片播放間隔。
- **完整刪除資料夾**　刪除整個資料夾時，會一併清除裡面的非圖片檔案、隱藏檔與子資料夾，操作前請留意確認。

## 文件索引

| 文件 | 內容說明 |
| --- | --- |
| [FAQ.md](FAQ.md) | 常見問題與排解 |
| [CHANGELOG.md](CHANGELOG.md) | 各版本更新紀錄 |
| [READER_MODE.md](READER_MODE.md) | 閱讀器模式設計與取捨說明 |
| [EINK-RENDERING.md](EINK-RENDERING.md) | E-ink 渲染優化與縮放演算法說明 |
| [SCREENSAVER.md](SCREENSAVER.md) | 電子紙閱讀器屏保圖片裁切指南 |
| [VALIDATION.md](VALIDATION.md) | 測試與驗證方式 |
| [BUILDING.md](BUILDING.md) | 建置方式說明 |
| [CONTRIBUTING.md](CONTRIBUTING.md) | 問題回報與參與方式 |

## 作者與授權

本專案由 **Jason Chen** 獨立維護，延續自 [WSTxda 的 QuickPic Gallery Mod](https://github.com/WSTxda/QP-Gallery-Releases)，並非官方版本。歷來貢獻者請見 [CONTRIBUTORS.md](CONTRIBUTORS.md)。

從第 12 版起，我徹底重構了快圖，用 Rust 重寫核心，現在能直接從新的原始碼編譯並持續開發。版權與授權範圍還在釐清，確認可以公開後，我就會發布完整原始碼。更多授權資訊請見 [LICENSING.md](LICENSING.md)。
