package ir.carcare.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

/** Copies picked images into app-private storage, downsized for local use and backups. */
public final class ImageStore {

    private ImageStore() {}

    private static final int MAX_DIMENSION = 1600;

    private static File dir(Context ctx) {
        File d = new File(ctx.getFilesDir(), "images");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static File file(Context ctx, String name) {
        return new File(dir(ctx), name);
    }

    public static boolean exists(Context ctx, String name) {
        return name != null && !name.isEmpty() && file(ctx, name).isFile();
    }

    /** Saves an image URI to private storage and returns the generated file name. */
    public static String save(Context ctx, Uri uri) throws IOException {
        Bitmap bitmap = decodeScaled(ctx, uri);
        if (bitmap == null) throw new IOException("خواندن تصویر ممکن نشد.");
        String name = "img_" + UUID.randomUUID().toString().replace("-", "") + ".jpg";
        File out = new File(dir(ctx), name);
        try (FileOutputStream fos = new FileOutputStream(out)) {
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 86, fos)) {
                throw new IOException("ذخیره تصویر ممکن نشد.");
            }
        } finally {
            bitmap.recycle();
        }
        return name;
    }

    private static Bitmap decodeScaled(Context ctx, Uri uri) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("تصویر انتخاب‌شده در دسترس نیست.");
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw new IOException("فایل انتخاب‌شده تصویر معتبری نیست.");

        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / sample > MAX_DIMENSION * 2) sample *= 2;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap decoded;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("تصویر انتخاب‌شده در دسترس نیست.");
            decoded = BitmapFactory.decodeStream(in, null, opts);
        }
        if (decoded == null) throw new IOException("رمزگشایی تصویر ممکن نشد.");

        int orientation = ExifInterface.ORIENTATION_NORMAL;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in != null) {
                ExifInterface exif = new ExifInterface(in);
                orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            }
        } catch (Exception ignored) {
            // Orientation is optional; use the decoded bitmap as-is.
        }

        Matrix matrix = new Matrix();
        float scale = Math.min(1f, MAX_DIMENSION / (float) Math.max(decoded.getWidth(), decoded.getHeight()));
        if (scale < 1f) matrix.postScale(scale, scale);
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90: matrix.postRotate(90); break;
            case ExifInterface.ORIENTATION_ROTATE_180: matrix.postRotate(180); break;
            case ExifInterface.ORIENTATION_ROTATE_270: matrix.postRotate(270); break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: matrix.postScale(-1, 1); break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL: matrix.postScale(1, -1); break;
            case ExifInterface.ORIENTATION_TRANSPOSE: matrix.postRotate(90); matrix.postScale(-1, 1); break;
            case ExifInterface.ORIENTATION_TRANSVERSE: matrix.postRotate(270); matrix.postScale(-1, 1); break;
            default: break;
        }
        if (matrix.isIdentity()) return decoded;
        Bitmap transformed = Bitmap.createBitmap(decoded, 0, 0, decoded.getWidth(), decoded.getHeight(), matrix, true);
        if (transformed != decoded) decoded.recycle();
        return transformed;
    }

    /** Loads a downsampled bitmap suitable for an ImageView. Returns null when missing. */
    public static Bitmap load(Context ctx, String name, int maxSize) {
        if (name == null || name.isEmpty()) return null;
        File f = file(ctx, name);
        if (!f.isFile()) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int sample = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / sample > maxSize * 2) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            return BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
        } catch (Exception e) {
            return null;
        }
    }

    public static void delete(Context ctx, String name) {
        if (name != null && !name.isEmpty()) {
            File f = file(ctx, name);
            if (f.isFile()) //noinspection ResultOfMethodCallIgnored
                f.delete();
        }
    }

    public static File[] allFiles(Context ctx) {
        File[] files = dir(ctx).listFiles();
        return files == null ? new File[0] : files;
    }

    public static byte[] readBytes(File f) throws IOException {
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] data = new byte[(int) f.length()];
            int off = 0;
            while (off < data.length) {
                int r = in.read(data, off, data.length - off);
                if (r < 0) break;
                off += r;
            }
            return data;
        }
    }

    public static void clearAll(Context ctx) {
        File[] files = allFiles(ctx);
        for (File f : files) {
            if (f.isFile()) //noinspection ResultOfMethodCallIgnored
                f.delete();
        }
    }

    public static void writeFile(Context ctx, String name, byte[] data) throws IOException {
        if (name == null || name.contains("/") || name.contains("\\") || name.contains("..")) {
            throw new IOException("نام فایل تصویر در پشتیبان معتبر نیست.");
        }
        try (FileOutputStream fos = new FileOutputStream(new File(dir(ctx), name))) {
            fos.write(data);
        }
    }
}
