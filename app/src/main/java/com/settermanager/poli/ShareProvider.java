package com.settermanager.poli;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.Locale;
public class ShareProvider extends ContentProvider {
    // 普通版与 FFmpeg 版包名不同，authority 跟随包名以便双装不冲突
    static String authority = "com.settermanager.poli.share";
    public static Uri uriFor(File f) {
        return new Uri.Builder().scheme("content")
            .authority(authority)
            .appendPath("file")
            .appendQueryParameter("path", f.getAbsolutePath()).build();
    }
    private File fileFrom(Uri uri) {
        String p = uri.getQueryParameter("path");
        return p == null ? null : new File(p);
    }
    @Override public boolean onCreate() {
        if (getContext() != null) authority = getContext().getPackageName() + ".share";
        return true;
    }
    @Override public Cursor query(Uri uri, String[] proj, String sel, String[] args, String sort) {
        File f = fileFrom(uri);
        MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        if (f != null) c.addRow(new Object[]{f.getName(), f.length()});
        return c;
    }
    @Override public String getType(Uri uri) {
        File f = fileFrom(uri);
        if (f == null) return "application/octet-stream";
        String name = f.getName().toLowerCase(Locale.US);
        int i = name.lastIndexOf('.');
        String ext = i >= 0 ? name.substring(i + 1) : "";
        String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        return mime == null ? "application/octet-stream" : mime;
    }
    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File f = fileFrom(uri);
        if (f == null || !f.isFile()) throw new FileNotFoundException(String.valueOf(uri));
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }
}
