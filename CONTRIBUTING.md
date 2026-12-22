# 參與快圖開發

[English](#english) · [下載與版本比較](README.md) · [授權範圍](LICENSING.md)

想改進縮圖、掃描順序或日期快取，可以從這三組公開的 Java 測試開始。它們使用合成資料，在電腦上就能執行。準備 Python 3 及完整的 JDK，確認 `python3`、`javac` 和 `java` 在命令列可用。我們用 JDK 21 驗證過這個流程。

### 先比較兩張縮圖

在倉庫根目錄執行以下命令。第一行用內建的斜線、棋盤和透明漸層圖樣。第二行可選，把路徑換成自己的 PNG 或 JPEG。

```sh
python3 tests/core_lab/try_public.py . --demo --out ../qp-pattern
python3 tests/core_lab/try_public.py . --demo --input "my photo.jpg" --size 960 --out ../qp-photo
```

打開輸出目錄的 `area.png` 和 `lanczos3.png`，在相同比例下比較細線、鋸齒及透明邊緣。`--out` 必須是新目錄，每次試跑請換名稱。輸入檔不會被修改。`--size` 指定最長邊上限，預設 480，範圍 1–4096，保持比例且不放大。桌面示例按檔案內的像素方向讀取，不套用 EXIF 旋轉。輸入上限為 3,200 萬像素，每邊最多 65,536 像素。

[範例程式](tests/core_lab/ResizeDemo.java)在同一 JVM 交錯執行兩種算法，各暖機 2 次後量 5 次，輸出中位數（毫秒）。計時涵蓋 `scale` 與逐列讀寫，排除編譯、解碼及 PNG 寫檔。比較前後修改時，固定圖片、輸出尺寸、JDK 和電腦，並記錄畫質差異。桌面數據不能推算 Android 實機耗時。

### 跑三組測試

在倉庫根目錄執行以下命令。

```sh
python3 tests/core_lab/try_public.py .
```

看到 `PASS: all three Java host probes` 表示三組測試都已通過。程式只在暫存目錄編譯和測試，結束時會清理合成圖片。第一次修改建議只選一項，改完再跑同一條命令。

| 想研究什麼 | 程式入口 | 如何判讀 |
|---|---|---|
| 縮圖保留細線、改善鋸齒 | [EinkResample.scale](src/com/alensw/jni/EinkResample.java) · [測試](tests/eink_resample_host/README.md) | 觀察面積取樣與 Lanczos3 的混疊、透明度及邊界。RMS 衡量特定合成圖的誤差，不能當作速度分數。 |
| 新資料夾優先顯示 | [ScanPriority](src/com/alensw/jni/ScanPriority.java) · [測試](tests/scan_priority_host/com/alensw/jni/ScanPriorityProbe.java) | 比較新夾之前排了多少同層資料夾。這是順序測試，沒有測量記憶卡耗時。 |
| 日期快取讀寫 | [MediaDates](src/com/alensw/jni/MediaDates.java) · [測試](tests/media_dates_host/MediaDatesTest.java) | 使用模擬的 Android 儲存介面執行日期紀錄檢查。 |

修改了桌面工具時，另跑 `python3 tests/core_lab/test_demo.py`，確認輸出尺寸、再次讀圖及防止覆寫的行為。

## 提交修改

請附重現指令、合成輸入及修改前後的結果。若主張提速，說明環境、資料量、暖機與量測範圍，將編譯、讀檔和演算法時間分開。涉及縮放時也請提供像素或畫質差異。請勿上傳私人照片、簽章檔或無權散布的程式與素材。

- [建置說明](BUILDING.md) 涵蓋 11.x 的修補流程，需要另備支援的基底 APK。
- 這個公開倉庫無法獨立建置完整的 12.x APK。上述測試只覆蓋公開 Java 元件。實機效果和整合狀態應另行驗證。
- [驗證方式](VALIDATION.md) · [授權](LICENSE) · [署名](NOTICE.md) · [貢獻者](CONTRIBUTORS.md)

## English

Use Python 3 and a full JDK. We tested with JDK 21. Make sure `java` and `javac` are on your PATH. Run the commands from the repository root.

### Compare two thumbnails

Start with the built-in line, checkerboard and transparency pattern. Optionally replace the path in the second command with your own PNG or JPEG.

```sh
python3 tests/core_lab/try_public.py . --demo --out ../qp-pattern
python3 tests/core_lab/try_public.py . --demo --input "my photo.jpg" --size 960 --out ../qp-photo
```

Compare `area.png` and `lanczos3.png` at the same zoom level. Choose a fresh output directory for each run. The input stays untouched. The longer edge is capped at `--size` (1–4096 pixels, default 480). The demo preserves aspect ratio without upscaling, uses stored pixel orientation without EXIF rotation and accepts up to 32 megapixels with at most 65,536 pixels per axis.

[ResizeDemo](tests/core_lab/ResizeDemo.java) alternates the two methods in one JVM. Each gets two warm-ups and five timed runs. The median in milliseconds covers `scale` including row access. Compilation, decoding and PNG encoding are excluded. Use the same machine, JDK, input and target size when comparing changes. Desktop timings do not predict Android performance.

### Run the public Java probes

```sh
python3 tests/core_lab/try_public.py .
```

Look for `PASS: all three Java host probes`. The runner uses temporary files and synthetic inputs. No Android SDK, device or base APK is required.

| Start here | What to compare |
|---|---|
| [EinkResample](src/com/alensw/jni/EinkResample.java) | Area and Lanczos3 output, transparency, edges and aliasing. The RMS figures measure error on synthetic patterns. |
| [ScanPriority](src/com/alensw/jni/ScanPriority.java) | How many sibling folders precede a newly added folder. The counts measure ordering, not SD card latency. |
| [MediaDates](src/com/alensw/jni/MediaDates.java) | Date journal behavior with Android storage test doubles. |

After editing the demo, run `python3 tests/core_lab/test_demo.py` to check dimensions, round trips and overwrite protection.

Run the probes before and after a change. Include the reproduction command, synthetic inputs and results with your contribution. For performance claims, report the environment, workload, warm-up and timing boundaries. Separate compilation and file access from computation. For scaling changes, report pixel differences. Keep private photos, signing material and third-party content without redistribution rights out of submissions.

The [11.x build](BUILDING.md) requires a supported base APK. The public repository does not provide a complete 12.x APK build. These tests cover the public Java components. Android integration and real-device behavior require separate checks. See [validation](VALIDATION.md), [licensing scope](LICENSING.md) and [credits](CONTRIBUTORS.md).
