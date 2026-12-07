# 快圖 E-Ink 12.2.4 架構與維護交接

`app/src/main/java/` 是唯一 Android 生產 Java 源樹。App 的安裝包名是 `io.quickpic.eink`，與延續相容性的 Java package 不同。`app/res/`、Manifest 和根目錄 Cargo workspace 一起產出 APK。歷史 APK、`rust/android/`、`rust/reference/` 與 `rust/progressive/{src,task406-src…task412-src}` 均不餵給發行建置，也不在這些目錄修產品 bug。

12.2.3 是去混淆改名 Batch 1。本文以本批新名稱說明核心家族；完整舊新類別與成員簽章見 [RENAME_MAP.md](RENAME_MAP.md) 和 [rename-map.json](rename-map.json)。型別／符號工具同步處理宣告、引用與繼承方法，合成存取橋接則依審核清單清除。這是語意改名與原寫法整理，沒有把核心演算法重新實作。可編譯 Java 轉寫完成，不等於完成所有類別的語意改名，也不等於人工重寫；三者須分開記錄。當版可交付狀態以結案中的實際驗收證據為準。

## 從畫面找到程式

下表的 `QP` 是 `io.github.jason840709.quickpic`，`A` 是 `com.alensw`。閱讀時先找控制器與它持有的 View，再沿資料模型與 JNI bridge 往下追。

| 畫面／職責 | Java 入口 | Java 保留的狀態與邊界 |
|---|---|---|
| 啟動、權限與外部 Intent | `QP.GalleryActivity`、`A.ui.c.{a,cu,cx}` | `cx` 建立並掛載控制器，`cu` 接生命週期和輸入，`a` 共用選單、檔案操作與對話框 |
| 相簿清單 | `A.ui.c.AlbumListController`、`AlbumGridAdapter` | 清單 adapter、選取與更新。`AlbumLoadCallback`、`AlbumContentObserver` 接資料載入與變動，資料入口 `A.a.x` |
| 縮圖格 | `A.ui.c.ThumbnailGridController`、`ThumbnailGridAdapter`、`A.ui.view.ImageGridView` | 格位置、選取、捲動與 Canvas。只在既有邊界交付 viewport／排程資訊 |
| 本機看圖、外部 URI 看圖 | `A.ui.c.PictureViewerController`、`A.ui.c.as`、`A.ui.view.{PictureView,j}` | 控制器持有頁面和畫面狀態，`ViewerPictureGestures` 接畫面手勢，`j` 持有縮放矩陣與 tile Canvas。URI 權限、Bitmap、備援讀圖仍在 Android |
| 時刻、搜尋、相片資訊 | `A.ui.c.{bz,dc,df}` | 時刻分段、搜尋欄、媒體資訊對話框，配合日期、排序、文字比對與 EXIF bridge |
| 工具列與路徑 | `A.ui.view.{TitleBar,PathBar,bp,bn}`、`A.b.g.{a,b,l}` | XML 可建構的 View、工具列、清單 adapter、Menu 與 MenuItem；TitleBar 探針呼叫原名 |
| 掃描、排序、快取 | `A.a.{FolderScanWorker,FolderScanRequest,FolderScanTask,PictureLoader,PictureDecodeTask,PictureRequest,ThumbnailDiskCache}`、`A.a.{ba,x,e}`、`A.b.a.{a,f}` | `ba` 查 MediaStore，掃描家族合併資料與取消，圖片載入家族保留排程及解碼生命週期，`ThumbnailDiskCache` 管磁碟快取，`f` 管 SQLite 文件索引 |
| 解碼與手勢 | `A.b.h.{b,c,d,h,j,n}`、`A.ui.view.w` | Bitmap 分配、EXIF session、動畫與 region tile、手勢座標與回呼；不把 Canvas 搬入 Rust |
| 設定與全域初始化 | `QP.QuickApp`、`A.ui.activity.MainPreference` | SharedPreferences 讀寫、Preference XML、資源字串和對話框；Rust 只回傳預設、遷移或有效值 |
| 裁切、桌布 | `QP.{CropActivity,q,WallpaperActivity}` | Android Intent、Matrix、選取覆蓋層、Bitmap 輸出與 WallpaperManager。比例表在開選單時算一次，目標矩形在 Save 時夾限 |
| 播放器 | `QP.{PlayerActivity,PlayerView}` | MediaPlayer、Surface、播放狀態、拖曳、音量和書籤全部留在 Java |
| 屏保 | `A.jni.{ScreenSaverHelper,XPhotoScreenSaverBridge,BigmeScreensaver,BooxScreensaver,ScreensaverImage}` | OEM 安裝探測、Intent、ContentProvider 與輸出檔留在 Java。Rust 在解碼前算 EXIF 矩形、樣本，解碼後以實際尺寸算 affine |

`QP` 同目錄的小類是原控制器的回呼。 `ab`–`ak`（已移除自動開抽屜的 `ae`）隨 GalleryActivity 處理抽屜、延後導航與 Activity 收尾，`i`–`aa` 接裁切選單、臉部選區、輸出和手勢，`al`–`az` 接 MediaPlayer、拖曳、軌道選單與 Surface。從呼叫端看是哪個回呼建立它，再比對類別 Javadoc。未需變更的類別描述符維持原狀。

固定視窗（設定、主題、路徑、裁切及桌布）在 API 35+ 由 `PlatformCompat.fitFixedContent` 接收框架發給 `android.R.id.content` 的剩餘 inset。此 inset 已包含 ActionBar，不另外加固定高度。Gallery 與 Player 保留原來的 `ContainerLayout` 和控制器 inset 路徑，避免重複位移。

## 核心資料與畫面流程

```mermaid
flowchart TD
    Host[GalleryActivity / cx] --> Albums[AlbumListController]
    Host --> Grid[ThumbnailGridController]
    Host --> Viewer[PictureViewerController]
    Albums --> AlbumAdapter[AlbumGridAdapter]
    Grid --> GridAdapter[ThumbnailGridAdapter]
    AlbumAdapter --> Tiles[ImageGridView]
    GridAdapter --> Tiles
    AlbumAdapter --> ThumbJobs[既有縮圖工作入口]
    GridAdapter --> ThumbJobs
    ThumbJobs --> Cache[ThumbnailDiskCache]
    Cache --> Queue[ThumbnailOperationQueue]
    Queue --> Writer[ThumbnailDatabaseWriter]
    Viewer --> Loader[PictureLoader]
    Loader --> Request[PictureRequest]
    Viewer -. 追蹤與取消 .-> Request
    Loader --> Decode[PictureDecodeTask]
    Decode -->|載入回呼| Viewer
    Viewer --> Picture[PictureView / Android Bitmap]
    Albums --> FolderData[CommonFolder / 相簿資料模型]
    Grid --> AlbumData[本機相簿資料模型]
    FolderData --> Scan[FolderScanWorker / FolderScanRequest / FolderScanTask]
    AlbumData --> Scan
    Scan --> Media[MediaStore / 既有 Rust 掃描與排序邊界]
```

圖中的縮圖工作入口沿用現有排程與回呼。`GridThumbnailCallback`、`AlbumThumbnailCallback` 將解碼結果放回記憶體快取並要求重畫；磁碟寫入經原有佇列和寫入執行緒處理。看圖控制器由 `PictureRequest` 管理要求與結果，`PictureLoader`、`PictureDecodeTask` 保留優先序、取消、預覽與完整圖片的生命週期。`ReleasingPictureCache`、`PreviewWriteTask` 等輔助類隨同家族改名，未增加配置或排程分派。

## Rust workspace 與 JNI

根層 `Cargo.toml` 和 `Cargo.lock` 定義整個 workspace。 `rust/app/src/lib.rs` 是 `quickpic_android` 的模組入口，APK 中庫名是 `librust_quickpic.so`。 `rust/units/` 有 `eink`、`reader`、`filetype`、`folders`、`dates`、`scan-priority`、`cache`、`loader`、`date-sort` 九個驗證單元，各 crate 不是各自一個 Android 庫。產品 app crate 直接使用 eink、dates、date-sort、scan-priority，納入 reader 的共用 production 原始碼，loader 屬於可選原型。

下表列的是產品 Java 的 JNI 宣告類別。Java 都在 `com.alensw.jni`，除最末列獨立的 JVM 驗證包。發行時須以當版 APK DEX 的 method descriptor、雙 ABI 動態匯出表與 [發行核對工具](verification/compare_release.py) 驗證合約。

| 功能 | Java JNI 宣告類別 | Rust 入口（相對 `rust/app/src`） |
|---|---|---|
| 頁面清單、索引與進度 | `RustPageList`、`PageIndicator`、`TapPageLayout` | `page_list.rs`、`maintenance_logic.rs` |
| 閱讀、預讀、投影片 | `RustLocalReader`、`RustOrdinaryReader`、`RustReader`、`RustSlideshow` | `local_reading.rs`、`local_prefetch.rs`、`ordinary_reader.rs`、`reader_native/`、`slideshow.rs` |
| 日期、掃描、排序與搜尋 | `MediaDates`、`RustDates`、`RustDateSort`、`RustNameSort`、`RustScanPriority`、`RustScannerEntry`、`RustFolderCache`、`RustFolderInspection`、`RustSearch` | `dates_posix.rs`、`dates.rs`、`scanner_entry/`、`folder_inspection.rs`、`text_search.rs` |
| 縮圖取捨與排程 | `RustImageScheduler`、`RustThumbnailCache`、`RustPictureCache` | `image_scheduler.rs`、`image_cache.rs` |
| 檔案與 URI grant | `GrantFileProvider`、`RustFileOps` | `file_ops.rs` |
| 圖片格式、EXIF 與 E-Ink | `JniUtils`、`QuickPicExif`、`WebPAnimation`、`SvgPath`、`RustEink` | `gif_structure.rs`、`exif.rs`、`webp_animation.rs`、`svg_path.rs`、`legacy_rows.rs` |
| 屏保匯出 | `RustScreensaverGeometry`、`ScreensaverPng` | `screensaver.rs`、`png_verify.rs` |
| 鎖圖與冷路徑規則 | `LockCredentials`、`RustMaintenanceRules` | `lock_credentials.rs`、`maintenance_rules.rs` |
| E-Ink host 驗證匯出，無產品 DEX 宣告 | `rustanything.QuickpicEinkNative` | `rust/units/eink/src/lib.rs`，保留 `call` 與 `n_resample_case` |

`RustMaintenanceRules` 用一次 JNI 收集偏好遷移決策，再由 QuickApp 一次提交 Editor。主題 `"4"` 是舊黑底別名，不等同於其他可解析成 int 4 的使用者字串。Slideshow 保留既有 Java 字元解析及 int 的有效範圍，含既有自訂秒數。裁切只在開選單或點 Save 進新 JNI。屏保支援 EXIF 1–8（含鏡射），先規劃解碼 Rect，再用解碼後實際大小算矩陣；不用 JNI 處理每幀。不要把這些 bridge 放到 `ImageGridView`、`A.ui.view.bp`、`PictureView`、`j`、`ThumbnailGridController`、`PictureViewerController`、`FolderScanRequest`、`PictureLoader` 的 draw、touch 或排程熱路徑。

`reader_native/caller.rs` 會以 JNI 查找 Java 類別、成員與 descriptor；它也是改名時必須同步檢查的引用端。Batch 1 更新這些查找字串來對上 `PictureViewerController`、`PictureLoader`、`PictureRequest` 及其成員名稱。這會改變雙 ARM 原生庫的內容；驗證應列出逐 ABI SHA-256／大小差異與原因，並要求原有 native declarations、歷史 required exports、去符號及 16 KiB 對齊合約維持。查找字串同步不增加 JNI 入口或每次操作的跨界呼叫數。

## 相容性紅線

- Manifest 元件、layout／Preference XML 內的類別與建構子、Serializable 格式與欄位、Intent action／extra、SharedPreferences 的 key 與型別，維持既有相容性。改名字前也要查 Java 反射及 JNI 回呼。 `TitleBarProbe` 反射 `TitleBar`、自訂 `Menu` 與混淆方法，不能只靠 javac 發現破壞。 `AnimationPlayback` 也反射動畫欄位。
- `<queries>` 維持版本已驗收的 package、provider、intent 可見性。 `io.quickpic.eink.provider` 和 `io.quickpic.eink.FileProvider` 均不可匯出，維持 URI grant。BigmeScreensaver、BooxScreensaver、ScreensaverFlow、ScreensaverImportCopy 四份 OEM 相關源檔有逐檔雜湊門檻。
- 稽核所列 6 個有宣告但無直接呼叫的 JNI（`RustDateSort.searchFolder`、`RustLocalReader.prefetchCounts`、`RustOrdinaryReader.counts`、`RustReader.owner{Read,Sweep,Count}`）和 3 個僅有 ELF 匯出的 JNI（`RustLocalReader.open/reuse`、`RustImageScheduler.offerBatch`）仍列於歷史 required exports。本版保留它們與兩個 JVM E-Ink 驗證匯出，清除的是已不實際生效的舊 opt-in 說明。靜態「無直接呼叫」不等於可刪，停用功能也不等於可改其 ABI。
- `res/values/public.xml` 的 858 個 ID 穩定。 `compile-shims/` 從同版 SDK stub 補足 `Canvas.save(int)`、`FloatMath.sqrt(float)`、Android Beam callback。只在 javac classpath，不進 D8 或 APK。替換框架 API 不屬於本版工作。
- 發行包只有 ARM64／ARMv7，各以 LLVM 去符號，ELF PT_LOAD 和 APK ZIP 皆驗 16 KiB。ARM64 模擬器用同一顆正式簽章 APK 測試。發行不是只看編譯成功，請依 [README](README.md) 的驗收順序。

一次性匯入與授權標記見 `migration-provenance.json`。該表追溯原始 587 檔，不是當前檔案的 SHA-256 清單。新檔與維護中的內容由當批建置收據另行記錄。

## 12.2.4 修補邊界

私有檔案與快取目錄由 `Context.getExternalFilesDir`／`getExternalCacheDir` 建立，不可手組 Android/data。外存不可用時備援內部目錄；已有的舊 private-root 檔案仍優先讀取。縮圖 DB 再依外存、內部快取、記憶體 DB 降級，所有失敗分支關閉半開連線。記憶體 DB 上限 8 MiB，滿載時拒絕可選寫入，原圖解碼與既有 bitmap LRU 繼續運作。文件索引與 `.temp` 共用這個目錄檢查。

`ImageGridView.a(first,end,delayed)` 交給 adapter 的排程範圍始終包含當前 E/F 可視區。延後回呼傳入的只是相鄰預取區，不能直接當成 Rust 可保留的完整範圍，否則 `enterViewport` 會取消尚未解碼的本屏工作。小資料夾即使預取區為空，也仍重新送出可視區；沒有新增 draw/touch JNI。Rust 的 rank、容量、取捨及 ABI 未更動。

資料夾瀏覽器 `ae.a(File)` 在換資料前取消待處理輸入、清除列表與舊列 pressed／動畫、結束 drawable 過渡，再用原 adapter 重設列表以清空 selector rectangle。資源、列繪製及正常按下回饋保持既有定義。
