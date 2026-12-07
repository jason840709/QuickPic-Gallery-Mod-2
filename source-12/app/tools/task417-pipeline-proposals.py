"""Human-reviewed declaration name proposals; product edits require root's symbol tool."""
from pathlib import Path
import json
ROOT=Path(__file__).resolve().parents[1]/'src/main/java'
rows=[]
def add(file,kind,spec):
    file='com/alensw/a/'+file+'.java'
    for entry in spec.strip().split(';'):
        line,old,new=entry.strip().split()
        assert old in (ROOT/file).read_text().splitlines()[int(line)-1],(file,entry)
        rows.append(dict(file=file,line=int(line),old=old,new=new,kind=kind,reason='Describes the existing '+new+' role; no behavior change.'))
add('ao','CLASS','4 ao PictureLoader')
add('ao','FIELD','5 b displayPixelArea;6 c previewDecodeWidth;7 d previewTargetArea;8 e previewMaximumArea;9 f displayMaximumDimension;10 g displayMaximumArea;11 h context;12 i contentResolver;13 j previewDiskCache;14 n metadataCache;15 o pictureCache;16 p retainedPicture;17 q reserveBitmapLock;18 r reserveBitmap;19 s pendingPreviewWrites;20 a previewDiskCacheEnabled;21 k fallbackDecodePool;23 l fallbackPreviewWritePool;25 m activePreviewTasks')
add('ao','METHOD','49 a resizeToAreaLimit;73 a decodeCachedPreview;89 a decodePreviewFile;113 a schedulePreviewWrite;136 a supportsRegionDecoding;158 b encodePreviewFile;181 d isPreviewWriteActive;190 e openPreviewDiskCache;202 f allocateReserveBitmap;210 g releaseReserveBitmap;251 a requestPicture;255 a requestPicture;266 a acquireCachedPicture;274 a trimPreviewDiskCacheAsync;285 a invalidatePicture;293 a cachePicture;297 a executeDecode;306 b getCachedMetadata;310 b clearMemoryCaches;315 b retainPicture;325 c clearDiskCaches;332 c containsCachedPicture;336 d takeRetainedPicture')
add('ao','LOCAL_VARIABLE','28 aVar metadataStorage;31 apVar pictureStorage;41 i screenWidth;59 fSqrt areaScale;60 fRound widthLimitScale;61 fRound2 heightLimitScale;65 bitmapA resizedBitmap;74 fileA previewFile;114 auVar writeState;119 arVar writeTask;120 rustImageScheduler previewScheduler;140 i pixelArea;182 auVar writeState;191 zA opened;256 asVar request;257 rustImageScheduler decodeScheduler;267 jVar cachedPicture;276 rustImageScheduler previewScheduler;298 rustImageScheduler decodeScheduler;337 jVar picture')
add('ao','PARAMETER','49 i targetArea;49 i2 maximumArea;73 str sourcePath;73 j modifiedSeconds;73 aVar options;73 i minimumArea;113 str sourcePath;113 j modifiedSeconds;136 kVar metadata;251 c mediaKind;251 i requestKind;255 i requestKind;285 z includeDiskCache;293 jVar picture;315 jVar picture')
add('at','CLASS','4 at PictureDecodeTask')
add('at','FIELD','5 a sourceFile;6 b requestKind;7 c loader;8 d resultHandler;9 e sourceUri;10 f sourcePath;11 g useRegionTiles;12 h modifiedSeconds;13 i decodeOptions;14 j exifSession;15 k previewReference;16 l referenceCount;17 m decodedSuccessfully')
add('at','METHOD','29 a decodePreview;107 a dispatchPicture;114 a replaceMetadataPreview;121 b decodeDisplayPreview;146 c decodeFullPicture;206 g openSource;232 h prepareSourceMetadata;306 a onTaskCancelled;321 b onTaskDone;325 c releaseMetadataPreview;336 d retainTask;340 e releaseTask;359 f decode')
add('at','PARAMETER','19 aoVar loader;19 i requestKind;29 fVar source;107 jVar picture;114 z retainMetadataPreview;121 fVar source;146 fVar source;348 obj other')
add('at','LOCAL_VARIABLE','24 strJ resolvedPath;30 bitmapA cachedBitmap;31 z decodedFromSource;32 bitmapA2 decodedBitmap;33 z2 sampledOrAnimated;34 jVar cachedPicture;41 cH mediaKind;42 z3 video;43 str sourcePath;44 aVar options;45 str2 mimeType;46 i orientation;47 i2 sourceWidth;48 i3 sourceHeight;49 iMin minimumPreviewArea;50 bitmapA3 embeddedPreview;51 z4 previewWriteActive;56 zA existingPreviewWrite;92 bitmapA4 resizedBitmap;93 z5 transformedPreview;94 jVar2 previewPicture;115 jVar previousPreview;122 aVar options;123 dVarA animation;136 bitmapA decodedBitmap;141 jVar displayPicture;147 bitmapA decodedBitmap;148 bitmap bitmap;150 aVar options;151 jVarA animationOrTiles;157 jVar picture;159 z animated;162 dVar animation;163 z2 readerPrimed;201 jVar2 fullPicture;207 fVar source;223 aVar2 options;234 aVar options;235 kVar metadata;236 z metadataCached;249 fVarG source;341 iDecrementAndGet remainingReferences;355 atVar otherTask;360 z previewRequest;370 fVarH source;376 jVarA decodedPicture')
add('at','EXCEPTION_PARAMETER','222 th2 openFailure;310 th ignoredFailure')
add('bc','CLASS','4 bc ThumbnailDiskCache')
add('bc','FIELD','5 a THUMBNAIL_CONFIG;6 h THUMBNAIL_COLUMNS;7 p PENDING_CACHE_MISS;8 b cropThumbnails;9 c memoryThumbnailLimit;10 d thumbnailWidth;11 e thumbnailHeight;12 f albumCoverWidth;13 g albumCoverHeight;14 i context;15 j decodeMinimumWidth;16 k legacyDatabaseName;17 l databaseOpened;18 m writeAheadLoggingEnabled;19 n database;20 o writer;21 q pendingOperations')
add('bc','METHOD','66 a createSchema;70 a recreateSchema;76 a openDatabase;133 a ensureDatabaseOpen;163 a decodeThumbnailBitmap;188 a acquireThumbnail;192 a decodeThumbnail;240 a acquireThumbnail;259 a closeDatabase;266 a invalidatePath;270 a updateModifiedTime;274 a enqueueThumbnail;281 b invalidateAll;285 b invalidateDirectory;289 c startWriter;296 d stopWriterWhenIdle')
add('bc','PARAMETER','66 sQLiteDatabase database;70 sQLiteDatabase database;70 i oldVersion;70 i2 newVersion;76 z readOnly;133 z readOnly;163 fVar source;163 aVar options;188 j modifiedSeconds;188 aVar options;192 fVar source;192 c mediaKind;192 i targetWidth;192 i2 targetHeight;192 j modifiedSeconds;192 aVar options;266 str path;270 str path;270 j modifiedSeconds;274 str path;274 j modifiedSeconds;274 hVar thumbnail;285 str directory;304 str path')
add('bc','LOCAL_VARIABLE','27 f density;28 fMax layoutWidth;29 i preferredThumbnailWidth;30 iMax columns;31 iRound spacing;35 i2 cellHeight;36 i3 cellWidth;54 iRound2 coverCellHeight;55 i4 coverCellWidth;77 str databaseName;78 fileB databaseFile;80 fileB2 legacyDatabaseFile;85 i openFlags;90 sQLiteDatabaseOpenDatabase openedDatabase;134 zA opened;138 sQLiteDatabase currentDatabase;164 cVarA exifSession;166 bitmapA embeddedThumbnail;171 jE packedDimensions;193 bitmapA decodedBitmap;195 z placeholder;196 hVarA resizedThumbnail;197 bitmapA2 placeholderBitmap;216 z2 resizeRequested;217 uriG sourceUri;219 hVar decodedThumbnail;260 sQLiteDatabase currentDatabase;275 bArrA encodedThumbnail')
add('bc','EXCEPTION_PARAMETER','113 e corruption;120 th openFailure')
add('v','CLASS','4 v FolderScanRequest')
add('v','FIELD','5 a requestKind;6 b requestData;7 c resultHandler;8 d includeHiddenAlbums;9 e cancelled;10 f worker;11 h nativeScanner;12 i cacheDirectorySuffix')
add('v','METHOD','24 a scanSubtree;56 a scanFolder;89 a scanBatch;119 a appendHiddenCachedFolders;138 a cacheNeedsScan;148 a isIncludedPath;163 a isExcludedPath;178 b scanRequestedFolder;203 b refreshCachedFolders;237 b appendCachedAndMountedFolders;270 c scanRoots')
add('v','PARAMETER','15 uVar worker;20 uVar worker;20 tVar unusedConstructorMarker;24 eVar rootFolder;56 eVar folder;56 z updateCache;89 arrayList folders;89 z refreshExisting;89 z2 retainChildren;89 stack pendingFolders;119 arrayList folders;138 str path;138 i modifiedSeconds;148 str path;148 z includeAncestors;163 str path;163 z includeImplicitExclusions;163 z2 exactPathOnly;178 eVar folder;237 arrayList folders')
add('v','LOCAL_VARIABLE','25 arrayList batch;26 stackPending pendingFolders;29 i scannedCount;32 eVar2 folder;46 iA totalScanned;57 iA scannedCount;59 zA storageRoot;60 z2 scanHidden;93 atomicInteger scannedCount;94 arrayList2 tasks;95 it foldersIterator;120 zD sortByDate;121 dVar cachedFolders;124 it cacheIterator;126 str path;128 eVar folder;152 str2 includedPath;165 bool excluded;169 str2 excludedPath;180 iA scannedCount;181 arrayList childFolders;186 zD sortByDate;187 size childIndex;188 eVar2 childFolder;204 arrayList folders;205 mapG visibleCache;206 mapG2 hiddenCache;209 it foldersIterator;211 eVar folder;214 aVar hiddenEntry;216 aVar2 visibleEntry;238 eVar mountedFolder;239 iA mountedInsertIndex;240 eVar2 cachedFolder;241 iA2 cachedInsertIndex;242 dVar cachedFolders;245 it cacheIterator;247 str cachedPath;254 it2 mountsIterator;256 str2 mountedPath;262 it3 foldersIterator;271 iB scannedCount;272 bhVar storageRoots;273 z fullScan;274 arrayListA excludedFolders;275 arrayListA2 includedFolders;278 it implicitExclusionsIterator;283 it2 explicitExclusionsIterator;300 arrayList cachedFolders;301 arrayList2 roots;302 it3 includedFoldersIterator;304 str path;305 eVar root;314 str2 rootPath;315 eVar2 storageRoot;322 jCurrentTimeMillis startedAtMillis;329 arrayList3 warmSeedFolders;334 it4 rootsIterator;337 eVar3 root')
add('v','EXCEPTION_PARAMETER','104 th scanFailure')
add('ap','CLASS','3 ap ReleasingPictureCache')
add('ap','FIELD','4 a loader')
add('ap','METHOD','12 a releaseEntry;16 a releasePicture')
add('ap','PARAMETER','6 aoVar loader;6 i capacity;12 cVar removed;16 jVar picture')
add('aq','CLASS','3 aq PreviewCacheTrimTask')
add('aq','FIELD','4 a loader')
add('aq','PARAMETER','6 aoVar loader')
add('ar','CLASS','3 ar PreviewWriteTask')
add('ar','FIELD','4 a sourceUri;5 b writeState;6 c sourcePath;7 d modifiedSeconds;8 e loader')
add('ar','METHOD','19 a onTaskCancelled;24 b onTaskDone;28 c writePreview')
add('ar','PARAMETER','10 aoVar loader;10 auVar writeState;10 str sourcePath;10 j modifiedSeconds')
add('ar','LOCAL_VARIABLE','29 jVarA picture;33 zJ encodable;36 fileF previewFile;43 bcVar thumbnailCache;44 hVarA thumbnail')
add('as','CLASS','3 as PictureRequest')
add('as','FIELD','4 a loader;5 b decodeTask')
add('as','METHOD','13 a acquirePicture;25 a matchesUri;30 b isActiveForUri')
add('as','PARAMETER','7 aoVar loader;7 atVar decodeTask')
add('as','LOCAL_VARIABLE','14 jVarA cachedPicture;18 jVar preview;26 uriI sourceUri')
add('au','CLASS','3 au PreviewWriteState')
add('au','FIELD','4 a writing;5 b loader')
add('au','PARAMETER','7 aoVar loader;11 aoVar loader;11 apVar unusedConstructorMarker')
add('be','CLASS','4 be ThumbnailOperationQueue')
add('be','FIELD','5 a operations')
add('be','METHOD','11 a size;15 a enqueue;48 a getPendingThumbnail;56 b takeOldest')
add('be','PARAMETER','15 str path;15 i operationKind;15 j modifiedSeconds;15 bArr thumbnailBytes;48 str path')
add('be','LOCAL_VARIABLE','18 bfVar pendingWrite;26 bfVar2 pendingUpdate;49 bfVar operation')
add('bf','CLASS','4 bf ThumbnailOperation')
add('bf','FIELD','5 a operationKind;6 b modifiedSeconds;7 c thumbnailBytes;8 d path')
add('bf','PARAMETER','10 str path;10 i operationKind;10 j modifiedSeconds;10 bArr thumbnailBytes')
add('bg','CLASS','4 bg ThumbnailDatabaseWriter')
add('bg','FIELD','5 a cache;6 b values;7 c selectionArgs')
add('bg','METHOD','15 a deleteRows;23 a applyOperation;42 b writeThumbnail;60 c updateModifiedTime')
add('bg','PARAMETER','9 bcVar cache;15 str selection;15 strArr selectionArgs;23 bfVar operation;42 bfVar operation;60 bfVar operation')
add('bg','EXCEPTION_PARAMETER','18 th deleteFailure;67 th updateFailure')
add('w','CLASS','4 w FolderScanTask')
add('w','FIELD','5 a refreshExisting;6 b folder;7 c scannedCount;8 d pendingFolders;9 e retainChildren;10 f request')
add('w','METHOD','21 a scanAndDispatch')
add('w','PARAMETER','12 vVar request;12 z refreshExisting;12 eVar folder;12 atomicInteger scannedCount;12 stack pendingFolders;12 z2 retainChildren')
add('w','LOCAL_VARIABLE','23 iA scannedPictures;38 eVar refreshedFolder;39 iA2 refreshedPictures')
add('u','CLASS','4 u FolderScanWorker')
add('u','FIELD','5 a scannerService;6 b resultHandler;7 c folderPreferences;8 d folderIndex;9 e exclusionRules;10 f excludedPaths;11 g includedPaths;12 h implicitExcludedPaths')
add('u','METHOD','63 a createRequest;77 a initializeWorker;105 a cancelRequest;114 b processRequest')
add('u','PARAMETER','14 sVar scannerService;19 sVar scannerService;19 tVar unusedConstructorMarker;63 i requestKind;63 i2 firstArgument;63 i3 secondArgument;63 objArr arguments;105 eVar activeRequest;114 eVar queuedRequest')
add('u','LOCAL_VARIABLE','64 vVar request;82 str storageRoot;83 str2 relativePath;84 str3 excludedPath;90 eVar messagingRoot;92 it messagingFoldersIterator;94 eVar2 messagingFolder;106 vVar request;115 vVar request;121 z refreshCompleted;129 z2 fullScan;135 z3 scanCompleted;146 str path;157 i cacheVariant')
keys=[(r['file'],r['line'],r['old']) for r in rows]
assert len(keys)==len(set(keys))
inventory=json.loads((ROOT.parents[3]/'tmp/task417/evidence/names-before.json').read_text())['declarations']
lookup={(r['file'],r['line'],r['old']):r for r in inventory}
for row in rows:
    declaration=lookup[row['file'],row['line'],row['old']]
    assert declaration['kind']==row['kind']
    row['key']=declaration['key']
    if row['file'].endswith('/u.java') and row['line']==8:
        row['new']='folderModes'
        row['reason']='Persisted per-folder sort and view modes (com.alensw.a.q).'
rows=[r for r in rows if r['old']!=r['new']]
Path(__file__).with_name('task417-pipeline-names.json').write_text(json.dumps(rows,ensure_ascii=False,indent=2)+'\n')
print(len(rows),'proposals',len({r['file'] for r in rows}),'files')
