"""Reviewed naming proposals only. This file never modifies Java sources."""
import json
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]/'src/main/java'
rows=[]
def add(file,kind,entries):
    source=(ROOT/file).read_text().splitlines()
    for line,old,new in entries:
        assert old in source[line-1],(file,line,old,source[line-1])
        rows.append(dict(file=file,line=line,old=old,new=new,kind=kind,reason='Reviewed declaration and its uses in the viewer family.'))
p='com/alensw/ui/c/dp.java'
add(p,'CLASS',[(49,'dp','PictureViewerController')])
add(p,'FIELD',[
(51,'B','observedFileTimestamp'),(53,'M','displayRequest'),(54,'N','qualityUpgradeRequest'),(55,'O','neighborPreviewRequest'),
(57,'Q','slideshowAnimation'),(58,'S','slideshowIntervalMillis'),(59,'T','slideshowTargetIndex'),(60,'U','slideshowTransitionCount'),
(61,'V','slideshowPanAndZoom'),(62,'W','slideshowShuffle'),(63,'X','slideStartedAtMillis'),(64,'Y','slideshowFrameTask'),
(65,'Z','shuffledPageIndices'),(66,'aa','shuffledAnimations'),(68,'f','pictureView'),(69,'g','outgoingFrameOverlay'),
(70,'h','playButton'),(71,'i','detailsText'),(72,'j','stereoButton'),(73,'k','zoomInButton'),(74,'l','zoomOutButton'),
(76,'m','album'),(77,'p','pictureActions'),(78,'q','retainedNeighborPreview'),(79,'quickpicReaderSlide','retainedReaderSlide'),
(80,'t','singleTapZoomEnabled'),(81,'u','delayFullDecode'),(82,'v','upgradeOnZoomPending'),(83,'w','showPictureDetails'),
(84,'x','hasPlaybackAction'),(85,'y','restoredTransform'),(86,'n','mediaKind'),(87,'o','currentUri'),
(88,'r','requestedOrientation'),(89,'s','lastTurnForward'),(90,'z','playButtonDrawable'),(91,'A','contentInsets'),
(92,'L','previousDisplayedUri'),(93,'P','pictureGestures'),(94,'R','slideshowAnimationMillis'),
(95,'ab','slideshowInterpolator'),(96,'ac','slideshowAnimationListener'),(97,'ad','albumRefreshTask')])
add(p,'METHOD',[
(100,'H','prepareShuffledPages'),(115,'I','commitSlideshowFrame'),(164,'J','isSlideshowRunning'),(168,'K','stopSlideshowIfRunning'),
(174,'L','toggleSlideshow'),(221,'a','requestPreview'),(258,'a','setPlayButtonVisible'),(274,'b','createSlideshowAnimation'),
(284,'b','receiveSlideshowFrame'),(309,'b','requestNextSlideshowFrame'),(366,'d','retainOutgoingFrame'),
(445,'q','removeCurrentRecordAndNavigate'),(500,'quickpicReaderClearSlide','releaseReaderSlide'),(509,'r','cancelDecodeRequests'),
(530,'s','schedulePictureLoads'),(541,'t','ensureDisplayPreview'),(559,'u','prefetchNeighbor'),(583,'v','needsQualityUpgrade'),
(587,'w','requestQualityUpgrade'),(597,'x','updateDetailsText'),(605,'y','synchronizeAlbumCursor'),(624,'z','animateSlideshowTransition'),
(654,'a','adjacentPageIndex'),(668,'a','animateControllerTransition'),(691,'a','onResume'),(763,'a','onContentBoundsChanged'),
(775,'a','onActivityResult'),(786,'a','onCreate'),(838,'a','receiveDecodedPicture'),(860,'a','displayDecodedPicture'),
(905,'a','onMenuOpened'),(911,'a','onKeyEvent'),(918,'a','onCreateOptionsMenu'),(940,'a','onOptionsItemSelected'),
(1074,'a','onTouchEvent'),(1092,'b','onPause'),(1113,'b','rotatePicture'),(1132,'b','onSaveInstanceState'),
(1143,'b','onPrepareOptionsMenu'),(1152,'c','logTag'),(1172,'e','onOptionsMenuClosed'),(1180,'g','onDestroy'),
(1219,'j','selectedUris'),(1223,'l','hasFileTimestampChanged'),(1255,'m','isFileUri'),(1259,'n','currentMimeType'),
(1264,'o','deleteCurrentPicture'),(1297,'p','renameCurrentPicture')])
add(p,'PARAMETER',[
(221,'uri','requestedUri'),(221,'c','requestedMediaKind'),(221,'z','primaryRequest'),(258,'z','visible'),
(274,'i','animationType'),(274,'z','entering'),(284,'jVar','decodedSlide'),(309,'z','advance'),(366,'z','retain'),
(654,'i','pageIndex'),(654,'z','forward'),(668,'z','entering'),(668,'rectF','anchorBounds'),
(763,'i','left'),(763,'i2','top'),(763,'i3','right'),(763,'i4','bottom'),
(775,'i','requestCode'),(775,'i2','resultCode'),(775,'intent','resultIntent'),(786,'bundle','savedState'),
(838,'jVar','decodedPicture'),(860,'jVar','decodedPicture'),(860,'z','resetTransform'),
(905,'i','featureId'),(911,'z','keyDown'),(1113,'i','rotationDegrees'),(1132,'bundle','outState'),
(1302,'i','pageIndex'),(1307,'obj','prefetchEntry'),(1323,'obj','decodedFrame'),(1323,'i','pageIndex'),
(1358,'i','pageIndex'),(1373,'i','pageIndex'),(1402,'i','pageIndex'),(1407,'obj','decodedFrame'),
(1411,'i','pageIndex'),(1416,'obj','prefetchEntry'),(1416,'i','pageIndex')])
add(p,'LOCAL_VARIABLE',[
(102,'iJ','pageCount'),(104,'i','pageIndex'),(117,'i','targetIndex'),(122,'jVar','decodedSlide'),(148,'jVarA','cachedSlide'),
(194,'zJ','slideshowRunning'),(222,'aoVar','pictureLoader'),(223,'jVarA','cachedPreview'),(259,'i','visibility'),
(263,'animationC','visibilityAnimation'),(275,'animationA','animation'),(298,'z','firstSlide'),(299,'jCurrentTimeMillis','nowMillis'),
(303,'jDelay','remainingDelayMillis'),(325,'uriD','targetUri'),(326,'cF','targetMediaKind'),(336,'asVarA','slideshowRequest'),
(369,'jVarA','capturedFrame'),(381,'bitmapDrawable','frameDrawable'),(446,'eVar','currentAlbum'),(447,'iJ','pageCount'),
(448,'iQuickpicCursor','currentIndex'),(454,'iJ2','remainingPageCount'),(459,'iMin','successorIndex'),
(470,'iJ3','legacyPageCount'),(471,'iQuickpicCursor2','legacyCurrentIndex'),(480,'j','animationMillis'),
(481,'animationA','outgoingAnimation'),(490,'animationA2','incomingAnimation'),(501,'jVar','retainedSlide'),
(547,'aoVar','pictureLoader'),(548,'jVarA','cachedPreview'),(560,'iA','neighborIndex'),(564,'iQuickpicCursor','currentIndex'),
(565,'z','forward'),(569,'uriD','neighborUri'),(574,'aoVar','pictureLoader'),(608,'cA','detectedMediaKind'),
(625,'iIntValue','animationType'),(633,'i','animationTypeIndex'),(638,'i2','transitionCount'),(640,'i3','shuffleIndex'),
(646,'animationB','incomingAnimation'),(648,'animationB2','outgoingAnimation'),(655,'iJ','pageCount'),
(657,'i2','previousIndex'),(660,'i3','nextIndex'),(669,'animationA','transitionAnimation'),(674,'animationC','controlsAnimation'),
(693,'ahVar','thumbnailLoader'),(702,'i','controlsMask'),(706,'z2','showZoomControls'),(822,'f','displayDensity'),
(946,'viewC','actionView'),(947,'strN','mimeType'),(1038,'bundle','editExtras'),(1115,'iA','updatedOrientation'),
(1118,'dVarE','record'),(1144,'z','imageActionsEnabled'),(1159,'asVar','prefetchRequest'),(1194,'jVar','decodedPicture'),
(1228,'iFuGetFileTime','fileTimestamp'),(1248,'asVar','prefetchRequest'),(1324,'eVar','currentAlbum'),
(1330,'jVar','neighborPreview'),(1345,'eVar','currentAlbum'),(1359,'eVar','currentAlbum'),(1365,'eVar','currentAlbum'),
(1374,'eVar','currentAlbum'),(1375,'uriD','targetUri'),(1376,'cF','targetMediaKind'),(1403,'eVar','currentAlbum')])
# Capturing helpers: their only owner is the local viewer controller.
classes={'dq':(7,'ViewerFocusListener'),'dr':(8,'SlideshowAnimationListener'),'ds':(4,'SlideshowFrameCommitTask'),
'dt':(4,'ViewerAlbumRefreshTask'),'du':(8,'ViewerAlbumReadyTask'),'dv':(7,'ViewerExitAnimationListener'),
'dw':(6,'ViewerGpsCoordinatesCallback'),'dx':(4,'ViewerDeleteConfirmedTask'),'dy':(7,'ViewerMoveCopyCallback'),
'dz':(7,'ViewerDeleteAnimationListener'),'ea':(6,'ViewerRenameCallback'),'eb':(10,'ViewerPictureGestures')}
for cls,(line,name) in classes.items():
    file=f'com/alensw/ui/c/{cls}.java'
    add(file,'CLASS',[(line,cls,name)])
    source=(ROOT/file).read_text().splitlines()
    for number,text in enumerate(source,1):
        if 'final dp a;' in text: add(file,'FIELD',[(number,'a','viewer')])
        if 'final dp b;' in text: add(file,'FIELD',[(number,'b','viewer')])
        if f'{cls}(dp dpVar' in text: add(file,'PARAMETER',[(number,'dpVar','viewer')])
add('com/alensw/ui/c/dq.java','PARAMETER',[(15,'z','hasFocus')])
add('com/alensw/ui/c/dr.java','FIELD',[(10,'b','previousThreadPriority')])
add('com/alensw/ui/c/du.java','FIELD',[(9,'a','startSlideshow')])
add('com/alensw/ui/c/du.java','PARAMETER',[(12,'z','startSlideshow')])
add('com/alensw/ui/c/du.java','LOCAL_VARIABLE',[(26,'cA','mediaKind'),(27,'eVarA','album')])
add('com/alensw/ui/c/dw.java','FIELD',[(7,'a','record')])
add('com/alensw/ui/c/dw.java','METHOD',[(16,'a','onCoordinatesResolved')])
add('com/alensw/ui/c/dw.java','PARAMETER',[(10,'dVar','record'),(16,'j','latitudeMicrounits'),(16,'j2','longitudeMicrounits')])
add('com/alensw/ui/c/dy.java','METHOD',[(15,'a','onOperationStarted'),(23,'a','onOperationCompleted')])
add('com/alensw/ui/c/dy.java','PARAMETER',[(15,'z','copyOperation'),(23,'z','copyOperation'),(23,'hashSet','completedRecords')])
add('com/alensw/ui/c/ea.java','METHOD',[(14,'a','onRenameCompleted')])
add('com/alensw/ui/c/ea.java','PARAMETER',[(14,'str','oldPath'),(14,'str2','newPath'),(14,'i','renamedIndex')])
add('com/alensw/ui/c/eb.java','METHOD',[(17,'c','zoomAt'),(22,'a','loadDragPreview'),(48,'a','onSingleTap'),
(59,'a','onScaleChanged'),(73,'a','canDrag'),(87,'b','onDoubleTap'),(96,'b','turnPage')])
add('com/alensw/ui/c/eb.java','PARAMETER',[(17,'f','focusX'),(17,'f2','focusY'),(22,'i','direction'),(22,'z','requestDecode'),
(48,'f','tapX'),(48,'f2','tapY'),(59,'f','scale'),(59,'z','userInitiated'),(87,'f','tapX'),(87,'f2','tapY'),
(96,'i','direction'),(120,'i','pageIndex'),(120,'z','forward'),(147,'i','pageIndex'),(147,'z','forward'),(147,'z2','requestDecode')])
add('com/alensw/ui/c/eb.java','LOCAL_VARIABLE',[(23,'objPreview','readerPreview'),(31,'iA','neighborIndex'),(32,'uriD','neighborUri'),
(82,'iA','neighborIndex'),(104,'jVarA','decodedPicture'),(121,'dpVar','viewer'),(126,'jVarA','decodedPicture'),(149,'uriD','targetUri')])
Path(__file__).with_name('task417-viewer-names.json').write_text(json.dumps(rows,ensure_ascii=False,indent=2)+'\n')
print(f'{len(rows)} reviewed naming proposals')
