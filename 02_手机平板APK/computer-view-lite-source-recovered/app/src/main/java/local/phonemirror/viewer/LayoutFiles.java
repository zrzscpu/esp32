package local.phonemirror.viewer;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.util.AtomicFile;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Objects;

/* JADX INFO: loaded from: classes.dex */
final class LayoutFiles {
    private static final int MAX_FILE = 50331648;
    private final File folder;
    private final ContentResolver resolver;

    LayoutFiles(File file, ContentResolver contentResolver) {
        this.folder = file;
        this.resolver = contentResolver;
    }

    static /* synthetic */ boolean lambda$names$0(File file, String str) {
        return str.endsWith(".json") && !str.startsWith(".");
    }

    String[] names() {
        String[] list = this.folder.list(new FilenameFilter() { // from class: local.phonemirror.viewer.LayoutFiles$$ExternalSyntheticLambda1
            @Override // java.io.FilenameFilter
            public final boolean accept(File file, String str) {
                return LayoutFiles.lambda$names$0(file, str);
            }
        });
        if (list == null) {
            return new String[0];
        }
        Arrays.sort(list);
        return list;
    }

    Keymap load(String str) throws Exception {
        FileInputStream fileInputStreamOpenRead = new AtomicFile(new File(this.folder, str)).openRead();
        try {
            Keymap keymap = Keymap.parse(read(fileInputStreamOpenRead));
            if (fileInputStreamOpenRead != null) {
                fileInputStreamOpenRead.close();
            }
            return keymap;
        } catch (Throwable th) {
            if (fileInputStreamOpenRead != null) {
                try {
                    fileInputStreamOpenRead.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }

    void save(String str, Keymap keymap) throws Exception {
        String string = keymap.json().toString();
        if (!this.folder.isDirectory() && !this.folder.mkdirs()) {
            throw new IOException("storage unavailable");
        }
        AtomicFile atomicFile = new AtomicFile(new File(this.folder, str));
        FileOutputStream fileOutputStreamStartWrite = atomicFile.startWrite();
        try {
            fileOutputStreamStartWrite.write(string.getBytes(StandardCharsets.UTF_8));
            atomicFile.finishWrite(fileOutputStreamStartWrite);
        } catch (IOException e) {
            atomicFile.failWrite(fileOutputStreamStartWrite);
            throw e;
        }
    }

    boolean exists(String str) {
        return new File(this.folder, str).isFile();
    }

    Keymap read(Uri uri) throws Exception {
        InputStream inputStreamOpenInputStream = this.resolver.openInputStream(uri);
        try {
            Keymap keymap = Keymap.parse(read(inputStreamOpenInputStream));
            if (inputStreamOpenInputStream != null) {
                inputStreamOpenInputStream.close();
            }
            return keymap;
        } catch (Throwable th) {
            if (inputStreamOpenInputStream != null) {
                try {
                    inputStreamOpenInputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }

    void export(Uri uri, Keymap keymap) throws Exception {
        OutputStream outputStreamOpenOutputStream = this.resolver.openOutputStream(uri, "wt");
        try {
            if (outputStreamOpenOutputStream == null) {
                throw new IOException("document unavailable");
            }
            outputStreamOpenOutputStream.write(keymap.json().toString(2).getBytes(StandardCharsets.UTF_8));
            if (outputStreamOpenOutputStream != null) {
                outputStreamOpenOutputStream.close();
            }
        } catch (Throwable th) {
            if (outputStreamOpenOutputStream != null) {
                try {
                    outputStreamOpenOutputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }

    private static String read(InputStream inputStream) throws IOException {
        if (inputStream == null) {
            throw new IOException("document unavailable");
        }
        byte[] nBytes = inputStream.readNBytes(50331649);
        if (nBytes.length > MAX_FILE) {
            throw new IOException("document too large");
        }
        return new String(nBytes, StandardCharsets.UTF_8);
    }

    static Bitmap preview(Keymap keymap) {
        if (keymap.screenshot == null || keymap.screenshot.length() > MAX_FILE) {
            return null;
        }
        try {
            byte[] bArrDecode = Base64.decode(keymap.screenshot, 0);
            BitmapFactory.Options options = new BitmapFactory.Options();
            int i = 1;
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bArrDecode, 0, bArrDecode.length, options);
            if (options.outWidth == keymap.width && options.outHeight == keymap.height) {
                while (Math.max(keymap.width, keymap.height) / i > 2450) {
                    i *= 2;
                }
                options.inSampleSize = i;
                options.inJustDecodeBounds = false;
                return BitmapFactory.decodeByteArray(bArrDecode, 0, bArrDecode.length, options);
            }
            return null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    static final class Screenshot {
        private final Bitmap bitmap;
        private final String encoded;

        private /* synthetic */ boolean $record$equals(Object obj) {
            if (!(obj instanceof Screenshot)) {
                return false;
            }
            Screenshot screenshot = (Screenshot) obj;
            return Objects.equals(this.bitmap, screenshot.bitmap) && Objects.equals(this.encoded, screenshot.encoded);
        }

        private /* synthetic */ Object[] $record$getFieldsAsObjects() {
            return new Object[]{this.bitmap, this.encoded};
        }

        Screenshot(Bitmap bitmap, String encoded) {
            this.bitmap = bitmap;
            this.encoded = encoded;
        }

        public Bitmap bitmap() {
            return this.bitmap;
        }

        public String encoded() {
            return this.encoded;
        }

        public final boolean equals(Object obj) {
            return $record$equals(obj);
        }

        public final int hashCode() {
            return LayoutActivity$Loaded$$ExternalSyntheticRecord0.m(this.bitmap, this.encoded);
        }

        public final String toString() {
            return RecordStrings.m($record$getFieldsAsObjects(), Screenshot.class, "bitmap;encoded");
        }
    }

    Screenshot image(Uri uri) throws IOException {
        Bitmap bitmapDecodeBitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(this.resolver, uri), new ImageDecoder.OnHeaderDecodedListener() { // from class: local.phonemirror.viewer.LayoutFiles$$ExternalSyntheticLambda0
            @Override // android.graphics.ImageDecoder.OnHeaderDecodedListener
            public final void onHeaderDecoded(ImageDecoder imageDecoder, ImageDecoder.ImageInfo imageInfo, ImageDecoder.Source source) {
                LayoutFiles.lambda$image$1(imageDecoder, imageInfo, source);
            }
        });
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        if (!bitmapDecodeBitmap.compress(Bitmap.CompressFormat.PNG, 100, byteArrayOutputStream)) {
            throw new IOException("image unavailable");
        }
        return new Screenshot(bitmapDecodeBitmap, Base64.encodeToString(byteArrayOutputStream.toByteArray(), 2));
    }

    static /* synthetic */ void lambda$image$1(ImageDecoder imageDecoder, ImageDecoder.ImageInfo imageInfo, ImageDecoder.Source source) {
        int width = imageInfo.getSize().getWidth();
        int height = imageInfo.getSize().getHeight();
        double dMax = 3840.0d / ((double) Math.max(width, height));
        double d = width;
        double d2 = height;
        double dMin = Math.min(1.0d, Math.min(dMax, Math.sqrt(8000000.0d / (d * d2))));
        imageDecoder.setTargetSize(Math.max(1, (int) Math.round(d * dMin)), Math.max(1, (int) Math.round(d2 * dMin)));
        imageDecoder.setAllocator(1);
    }
}
