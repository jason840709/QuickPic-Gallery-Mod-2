package com.alensw.jni;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Movie;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.os.ParcelFileDescriptor;
import android.os.StatFs;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Java replacement for qpicjni156. Handles are positive registry IDs, never pointers.
 * Android API 21 is the minimum. Storage access still follows Android permissions.
 * GIF pixels/disposal use Android Movie; WebP uses BitmapFactory and Canvas.
 * Rust validates and normalizes the GIF container.
 */
public class JniUtils {
    private static final Map<Integer, Scanner> SCANNERS = new HashMap<Integer, Scanner>();
    private static final Map<Integer, Gif> GIFS = new HashMap<Integer, Gif>();
    private static final Map<Integer, GifBuffer> BUFFERS = new HashMap<Integer, GifBuffer>();
    private static int nextId = 1;
    private static final int MAX_GIF_BYTES = 64 * 1024 * 1024;
    private static final int MAX_GIF_PIXELS = 16 * 1024 * 1024;
    static { System.loadLibrary("rust_quickpic"); }

    private static synchronized int token() {
        // Never reuse a stale token after wrapping the signed integer range.
        return nextId > 0 ? nextId++ : 0;
    }

    private static final java.util.concurrent.ConcurrentHashMap<Integer,int[]> EXIF_INFO = new java.util.concurrent.ConcurrentHashMap<>();
    public static void exifClose(int handle) { EXIF_INFO.remove(handle); QuickPicExif.exifClose(handle); }
    public static double[] exifGet3RealValue(int handle, int tag, boolean converted) {
        return QuickPicExif.exifGet3RealValue(handle, tag, converted);
    }
    public static int exifGetInfo(int handle, int info) {
        int[] header=EXIF_INFO.get(handle);
        if(header==null){Object value=QuickPicExif.exifGetValue(handle,-1,false);
            if(value instanceof int[]){header=(int[])value;EXIF_INFO.put(handle,header);}}
        return header!=null && info>=0 && info<header.length ? header[info] : QuickPicExif.exifGetInfo(handle,info);
    }
    public static byte[] exifGetThumbnail(int handle) { return QuickPicExif.exifGetThumbnail(handle); }
    public static Object exifGetValue(int handle, int tag, boolean converted) {
        return QuickPicExif.exifGetValue(handle, tag, converted);
    }
    public static int exifOpenFD(int fd, boolean writable) { return QuickPicExif.exifOpenFD(fd, writable); }
    public static boolean exifSaveTo(int handle, int fd) { EXIF_INFO.remove(fd); return QuickPicExif.exifSaveTo(handle, fd); }
    public static boolean exifSetDegrees(int handle, int degrees) {
        EXIF_INFO.remove(handle);
        return QuickPicExif.exifSetDegrees(handle, degrees);
    }

    private static final class Scanner {
        final Method callback;
        volatile boolean canceled;
        volatile Map<String, Character> extensions = new HashMap<String, Character>();
        Scanner(Method callback) { this.callback = callback; }
    }

    public static int fsCreateScanner(Method method) {
        if (method == null || Modifier.isStatic(method.getModifiers())
                || method.getReturnType() != Void.TYPE) return 0;
        Class<?>[] types = method.getParameterTypes();
        if (types.length != 4 || types[0] != Character.TYPE || types[1] != Integer.TYPE
                || types[2] != Long.TYPE || types[3] != String.class) return 0;
        try { method.setAccessible(true); } catch (RuntimeException e) { return 0; }
        int id = token();
        if (id != 0) synchronized (SCANNERS) {
            if (RustScannerEntry.ready()) RustScannerEntry.register(SCANNERS, JniUtils.class, id, method);
            else SCANNERS.put(id, new Scanner(method));
        }
        return id;
    }

    private static Scanner scanner(int handle) {
        synchronized (SCANNERS) { return SCANNERS.get(handle); }
    }
    public static void fsDestroyScanner(int handle) {
        if (RustScannerEntry.ready()) { RustScannerEntry.destroy(SCANNERS, handle); return; }
        Scanner scanner;
        synchronized (SCANNERS) { scanner = SCANNERS.remove(handle); }
        if (scanner != null) scanner.canceled = true;
    }
    public static void fsCancelScan(int handle, boolean canceled) {
        if (RustScannerEntry.ready()) { RustScannerEntry.cancel(SCANNERS, handle, canceled); return; }
        Scanner scanner = scanner(handle);
        if (scanner != null) scanner.canceled = canceled;
    }
    public static void fsInitExtensions(int handle, String text) {
        if (RustScannerEntry.ready()) { RustScannerEntry.initialize(SCANNERS, handle, text); return; }
        Scanner scanner = scanner(handle);
        if (scanner == null) return;
        Map<String, Character> extensions = new HashMap<String, Character>();
        if (text != null) for (String part : text.split("/")) {
            if (part.length() < 2) continue;
            char kind = part.charAt(0);
            if (kind != 'I' && kind != 'V') continue;
            String extension = part.substring(1).toLowerCase(Locale.ROOT);
            if (extension.indexOf('.') < 0 && extension.indexOf('\\') < 0)
                extensions.put(extension, Character.valueOf(kind));
        }
        scanner.extensions = extensions;
    }
    public static int fsScanFolders(int handle, Object folder, int flags) {
        return RustScannerEntry.ready() ? RustScannerEntry.scan(SCANNERS, handle, folder, flags, true)
                : scan(handle, folder, flags, true);
    }
    public static int fsScanPictures(int handle, Object folder, int flags) {
        return RustScannerEntry.ready() ? RustScannerEntry.scan(SCANNERS, handle, folder, flags, false)
                : scan(handle, folder, flags, false);
    }

    private static int scan(int handle, Object folder, int flags, boolean onlyFolders) {
        Scanner scanner = scanner(handle);
        if (scanner == null) return -1;
        if (scanner.canceled) return -4;
        if (!(folder instanceof File) || !scanner.callback.getDeclaringClass().isInstance(folder)) return -2;
        String path = ((File) folder).getPath();
        if (path == null || path.length() == 0 || path.indexOf('\0') >= 0) return -2;
        File directory = new File(path);
        try {
            if (!directory.isDirectory()) return -3;
            // Native scanner returns -3 when this folder is excluded by .nomedia.
            if (!onlyFolders && (flags & 8) != 0 && new File(directory, ".nomedia").exists()) return -3;
            File[] entries = directory.listFiles();
            if (entries == null) return -3;
            MediaDates.observeDirectory(directory, entries);
            Map<String, Character> extensions = scanner.extensions;
            int count = 0;
            for (File entry : entries) {
                if (scanner.canceled) return -4;
                String name = entry.getName();
                if (name.startsWith(".") && (flags & 2) == 0) continue;
                char kind;
                if (entry.isDirectory()) {
                    if (!onlyFolders && (flags & 1) == 0) continue;
                    kind = 'D';
                } else {
                    if (onlyFolders || !entry.isFile()) continue;
                    int dot = name.lastIndexOf('.');
                    if (dot < 0 || dot == name.length() - 1) continue;
                    Character extension = extensions.get(name.substring(dot + 1).toLowerCase(Locale.ROOT));
                    if (extension == null) continue;
                    kind = extension.charValue();
                }
                boolean stat = (flags & 0xF0) != 0;
                int time = stat ? seconds(entry.lastModified()) : 0;
                long size = stat ? entry.length() : 0;
                try { scanner.callback.invoke(folder, Character.valueOf(kind), Integer.valueOf(time),
                        Long.valueOf(size), name); }
                catch (Exception e) { return -4; }
                count++;
            }
            return scanner.canceled ? -4 : count;
        } catch (SecurityException e) { return -3; }
    }

    private static int seconds(long millis) {
        long seconds = millis / 1000;
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, seconds));
    }
    public static long fuGetFileSize(String path) {
        if (path == null) return 0;
        try { return new File(path).length(); } catch (SecurityException e) { return 0; }
    }
    public static int fuGetFileTime(String path) {
        if (path == null) return 0;
        try { return seconds(new File(path).lastModified()); } catch (SecurityException e) { return 0; }
    }
    public static long fuGetAvailBytes(String path) {
        if (path == null || path.length() == 0) return 0;
        try { return new StatFs(path).getAvailableBytes(); }
        catch (RuntimeException e) { return 0; }
    }
    public static boolean fuHasNoMedia(String path) {
        if (path == null || path.length() == 0) return false;
        try {
            File folder = new File(path).getAbsoluteFile();
            if (folder.isFile()) folder = folder.getParentFile();
            while (folder != null) {
                if (new File(folder, ".nomedia").exists()) return true;
                folder = folder.getParentFile();
            }
        } catch (SecurityException e) { return false; }
        return false;
    }

    /** Copies from byte zero and truncates to the actual copied length. The caller's
     * descriptors remain open; seekable descriptors' original positions are restored.
     * Nonseekable descriptors return false instead of silently doing a partial copy.
     */
    public static boolean fuCopyFD(int source, int destination) {
        if (source < 0 || destination < 0 || source == destination) return false;
        ParcelFileDescriptor input = null, output = null;
        long inputPosition = -1, outputPosition = -1;
        boolean success = false;
        try {
            input = ParcelFileDescriptor.fromFd(source);
            output = ParcelFileDescriptor.fromFd(destination);
            FileDescriptor inFd = input.getFileDescriptor(), outFd = output.getFileDescriptor();
            StructStat inStat = Os.fstat(inFd), outStat = Os.fstat(outFd);
            if (inStat.st_dev == outStat.st_dev && inStat.st_ino == outStat.st_ino) return false;
            // O_APPEND ignores lseek on writes; reject it before touching either file.
            if (android.os.Build.VERSION.SDK_INT >= 30
                    && (Os.fcntlInt(outFd, OsConstants.F_GETFL, 0) & OsConstants.O_APPEND) != 0) return false;
            inputPosition = Os.lseek(inFd, 0, OsConstants.SEEK_CUR);
            outputPosition = Os.lseek(outFd, 0, OsConstants.SEEK_CUR);
            Os.lseek(inFd, 0, OsConstants.SEEK_SET);
            Os.lseek(outFd, 0, OsConstants.SEEK_SET);
            byte[] bytes = new byte[64 * 1024];
            long copied = 0;
            for (;;) {
                int read;
                try { read = Os.read(inFd, bytes, 0, bytes.length); }
                catch (ErrnoException e) { if (e.errno == OsConstants.EINTR) continue; throw e; }
                if (read == 0) break;
                int written = 0;
                while (written < read) {
                    int n;
                    try { n = Os.write(outFd, bytes, written, read - written); }
                    catch (ErrnoException e) { if (e.errno == OsConstants.EINTR) continue; throw e; }
                    if (n <= 0) throw new IOException("No copy progress");
                    written += n;
                }
                copied += read;
            }
            Os.ftruncate(outFd, copied);
            Os.fsync(outFd);
            success = true;
        } catch (Exception e) { success = false; }
        finally {
            try { if (input != null && inputPosition >= 0)
                Os.lseek(input.getFileDescriptor(), inputPosition, OsConstants.SEEK_SET); }
            catch (Exception e) { success = false; }
            try { if (output != null && outputPosition >= 0)
                Os.lseek(output.getFileDescriptor(), outputPosition, OsConstants.SEEK_SET); }
            catch (Exception e) { success = false; }
            close(input); close(output);
        }
        return success;
    }
    private static void close(ParcelFileDescriptor fd) {
        if (fd != null) try { fd.close(); } catch (IOException ignored) { }
    }

    private static final class Gif {
        final Movie movie;
        final GifMetadata metadata;
        final WebPAnimation webp;
        final int width, height, duration;
        final int[] delays, starts;
        int background;
        boolean closed;
        Gif(Movie movie, GifMetadata metadata) {
            this.movie = movie; this.metadata = metadata; webp = null;
            width = metadata.width; height = metadata.height; duration = metadata.duration;
            delays = metadata.delays; starts = metadata.starts;
        }
        Gif(WebPAnimation webp) {
            movie = null; metadata = null; this.webp = webp;
            width = webp.width; height = webp.height; duration = webp.duration;
            delays = webp.delays; starts = webp.starts;
        }
    }
    private static final class GifBuffer {
        final int pixels;
        Bitmap bitmap;
        int gif, frame = -1;
        boolean closed;
        GifBuffer(int pixels) { this.pixels = pixels; }
    }
    private static Gif gif(int handle) { synchronized (GIFS) { return GIFS.get(handle); } }
    private static GifBuffer buffer(int handle) { synchronized (BUFFERS) { return BUFFERS.get(handle); } }

    public static int gifOpenFD(int fd, boolean directBitmap) {
        if (fd < 0) return 0;
        ParcelFileDescriptor duplicate = null;
        InputStream input = null;
        long position = -1;
        try {
            duplicate = ParcelFileDescriptor.fromFd(fd);
            position = Os.lseek(duplicate.getFileDescriptor(), 0, OsConstants.SEEK_CUR);
            Os.lseek(duplicate.getFileDescriptor(), 0, OsConstants.SEEK_SET);
            input = new ParcelFileDescriptor.AutoCloseInputStream(duplicate);
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] chunk = new byte[16 * 1024];
            int length;
            boolean checkedHeader = false;
            while ((length = input.read(chunk)) != -1) {
                if (output.size() > MAX_GIF_BYTES - length) return 0;
                output.write(chunk, 0, length);
                if (!checkedHeader && output.size() >= 30) {
                    checkedHeader = true;
                    byte[] prefix = output.toByteArray();
                    // Static WebP uses the existing bitmap path. Only an animation
                    // flag warrants retaining/validating the entire RIFF container.
                    if (WebPAnimation.isWebP(prefix) && !WebPAnimation.hasAnimationFlag(prefix)) return 0;
                }
            }
            byte[] data = output.toByteArray();
            if (WebPAnimation.isWebP(data)) {
                WebPAnimation webp = WebPAnimation.parse(data);
                // Static and single-frame containers stay on the BitmapFactory path.
                // No animation handle is registered for the static fallback.
                if (webp.frames.length < 2) { webp.close(); return 0; }
                int id = token();
                if (id != 0) synchronized (GIFS) { GIFS.put(id, new Gif(webp)); }
                else webp.close();
                return id;
            }
            GifMetadata metadata = nativeNormalizeGif(data);
            if (metadata == null) return 0;
            data = metadata.takeEncoded();
            Movie movie = Movie.decodeByteArray(data, 0, data.length);
            if (movie == null || movie.width() != metadata.width || movie.height() != metadata.height
                    || movie.duration() != metadata.duration) return 0;
            int id = token();
            if (id != 0) synchronized (GIFS) { GIFS.put(id, new Gif(movie, metadata)); }
            return id;
        } catch (Exception e) { return 0; }
        catch (OutOfMemoryError e) { return 0; }
        finally {
            try { if (duplicate != null && position >= 0)
                Os.lseek(duplicate.getFileDescriptor(), position, OsConstants.SEEK_SET); }
            catch (Exception ignored) { }
            if (input != null) try { input.close(); } catch (IOException ignored) { }
            else close(duplicate);
        }
    }
    public static void gifClose(int handle) {
        Gif gif;
        synchronized (GIFS) { gif = GIFS.remove(handle); }
        if (gif != null) synchronized (gif) { gif.closed = true; if (gif.webp != null) gif.webp.close(); }
        // Release decoded bitmaps even if the original UI's exception path omitted freeBuffer.
        releaseBuffers(handle);
    }
    private static void releaseBuffers(int handle) {
        // Called only after releasing decoder/handle locks. Cleanup allocates no
        // arrays, so it also works after an OutOfMemoryError while decoding.
        synchronized (BUFFERS) {
            for (GifBuffer buffer : BUFFERS.values()) synchronized (buffer) {
                if (buffer.gif == handle) release(buffer);
            }
        }
    }
    private static boolean decodeFailed(int handle, Gif gif, GifBuffer buffer) {
        release(buffer);
        if (gif.webp != null) {
            gif.closed = true; gif.webp.close();
            synchronized (GIFS) { GIFS.remove(handle); }
            return true;
        }
        return false;
    }
    public static int gifAllocBuffer(int pixels) {
        if (pixels <= 0 || pixels > MAX_GIF_PIXELS) return 0;
        int id = token();
        if (id != 0) synchronized (BUFFERS) { BUFFERS.put(id, new GifBuffer(pixels)); }
        return id;
    }
    public static void gifFreeBuffer(int handle) {
        GifBuffer buffer;
        synchronized (BUFFERS) { buffer = BUFFERS.remove(handle); }
        if (buffer != null) synchronized (buffer) { buffer.closed = true; release(buffer); }
    }
    private static void release(GifBuffer buffer) {
        if (buffer.bitmap != null) buffer.bitmap.recycle();
        buffer.bitmap = null; buffer.gif = 0; buffer.frame = -1;
    }
    public static int gifGetDuration(int handle) {
        Gif gif = gif(handle); return gif == null ? 0 : gif.duration;
    }
    public static int gifGetFrameCount(int handle) {
        Gif gif = gif(handle); return gif == null ? 0 : gif.delays.length;
    }
    public static int gifGetImageHeight(int handle) {
        Gif gif = gif(handle); return gif == null ? 0 : gif.height;
    }
    public static int gifGetImageWidth(int handle) {
        Gif gif = gif(handle); return gif == null ? 0 : gif.width;
    }
    /** True only for a live animated WebP handle. GIF scheduling remains unchanged. */
    public static boolean gifIsAnimatedWebP(int handle) {
        Gif gif = gif(handle);
        if (gif == null) return false;
        synchronized (gif) { return !gif.closed && gif.webp != null; }
    }
    /** WebP ANIM total iteration count; zero means infinite. Legacy GIF returns zero. */
    public static int gifGetLoopCount(int handle) {
        Gif gif = gif(handle);
        if (gif == null) return 0;
        synchronized (gif) { return !gif.closed && gif.webp != null ? gif.webp.loopCount : 0; }
    }
    public static void gifSetBkColor(int handle, int color) {
        Gif gif = gif(handle); if (gif != null) synchronized (gif) { gif.background = color; }
    }
    public static int gifDecodeFrame(int handle, int frame, int bufferHandle) {
        Gif gif = gif(handle); GifBuffer buffer = buffer(bufferHandle);
        if (gif == null || buffer == null || frame < 0 || frame >= gif.delays.length) return 0;
        int result = 0;
        boolean failedWebP = false;
        synchronized (gif) { synchronized (buffer) {
            if (gif.closed || buffer.closed || buffer.pixels < gif.width * gif.height) return 0;
            try {
                if (buffer.bitmap == null || buffer.bitmap.getWidth() != gif.width
                        || buffer.bitmap.getHeight() != gif.height) {
                    release(buffer);
                    buffer.bitmap = Bitmap.createBitmap(gif.width, gif.height, Bitmap.Config.ARGB_8888);
                }
                Canvas canvas = new Canvas(buffer.bitmap);
                canvas.drawColor(0, PorterDuff.Mode.CLEAR);
                if (gif.webp != null) canvas.drawBitmap(gif.webp.render(frame), 0, 0, null);
                else {
                    // Movie owns GIF disposal/reset. Sample inside the authored interval:
                    // AOSP Movie chooses the first cumulative end >= the requested time.
                    gif.movie.setTime(gif.starts[frame] + 1);
                    gif.movie.draw(canvas, 0, 0);
                }
                buffer.gif = handle; buffer.frame = frame;
                result = gif.delays[frame];
            } catch (IOException e) { failedWebP = decodeFailed(handle, gif, buffer); }
            catch (RuntimeException e) { failedWebP = decodeFailed(handle, gif, buffer); }
            catch (OutOfMemoryError e) { failedWebP = decodeFailed(handle, gif, buffer); }
        } }
        // Avoid the buffer -> registry lock order while another close holds registry
        // -> buffer. Other snapshots are released before reporting the codec failure.
        if (failedWebP) releaseBuffers(handle);
        return result;
    }
    public static boolean gifDrawFrame(int handle, int frame, int bufferHandle, Bitmap destination) {
        Gif gif = gif(handle); GifBuffer buffer = buffer(bufferHandle);
        if (gif == null || buffer == null || destination == null) return false;
        synchronized (gif) { synchronized (buffer) {
            if (!drawable(gif, buffer, handle, frame) || destination.isRecycled() || !destination.isMutable()) return false;
            try {
                draw(gif, buffer, destination);
                return true;
            } catch (RuntimeException e) { return false; }
        } }
    }
    public static boolean gifDrawFrame2(int handle, int frame, int bufferHandle, int[] pixels, int sampleSize) {
        Gif gif = gif(handle); GifBuffer buffer = buffer(bufferHandle);
        if (gif == null || buffer == null || pixels == null || sampleSize <= 0) return false;
        synchronized (gif) { synchronized (buffer) {
            if (!drawable(gif, buffer, handle, frame)) return false;
            int width = gif.width / sampleSize, height = gif.height / sampleSize;
            if (width <= 0 || height <= 0 || (long) width * height > pixels.length) return false;
            Bitmap destination = null;
            try {
                destination = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
                draw(gif, buffer, destination);
                destination.getPixels(pixels, 0, width, 0, 0, width, height);
                return true;
            } catch (RuntimeException e) { return false; }
            catch (OutOfMemoryError e) { return false; }
            finally { if (destination != null) destination.recycle(); }
        } }
    }
    private static boolean drawable(Gif gif, GifBuffer buffer, int handle, int frame) {
        return !gif.closed && !buffer.closed && buffer.bitmap != null
                && buffer.gif == handle && buffer.frame == frame;
    }
    private static void draw(Gif gif, GifBuffer buffer, Bitmap destination) {
        Canvas canvas = new Canvas(destination);
        canvas.drawColor(gif.background, PorterDuff.Mode.SRC);
        canvas.drawBitmap(buffer.bitmap, null,
            new Rect(0, 0, destination.getWidth(), destination.getHeight()), new Paint(Paint.FILTER_BITMAP_FLAG));
    }

    private static final class GifMetadata {
        final int width, height, duration;
        final int[] delays, starts;
        private byte[] encoded;
        GifMetadata(int width, int height, int duration, int[] delays, int[] starts, byte[] encoded) {
            this.width = width; this.height = height; this.duration = duration;
            this.delays = delays; this.starts = starts; this.encoded = encoded;
        }
        byte[] takeEncoded() { byte[] result = encoded; encoded = null; return result; }
    }
    private static native GifMetadata nativeNormalizeGif(byte[] data);
}
