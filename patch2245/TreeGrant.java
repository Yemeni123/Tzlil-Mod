package com.tzlil.patch;

import android.content.*;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.widget.Toast;
import java.util.WeakHashMap;

public final class TreeGrant {
    private static final int RW = Intent.FLAG_GRANT_READ_URI_PERMISSION |
        Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
    private static final int REQUIRED = RW | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION;
    private static final WeakHashMap<Uri,Integer> results = new WeakHashMap<>();

    public static void prepare(Intent picker) {
        picker.addFlags(REQUIRED | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
    }

    // The ActivityResult contract normally discards the flags before the callback.
    public static Uri result(Intent data) {
        Uri tree = data.getData();
        if (tree != null) results.put(tree, data.getFlags());
        return tree;
    }

    public static Uri destination(Context context, Uri tree) {
        Integer flags = results.remove(tree);
        try {
            if (flags != null && (flags & REQUIRED) == REQUIRED &&
                    "content".equals(tree.getScheme()) && tree.getAuthority() != null &&
                    tree.getPathSegments().size() == 2 && DocumentsContract.isTreeUri(tree) &&
                    !DocumentsContract.getTreeDocumentId(tree).isEmpty()) {
                ContentResolver resolver = context.getContentResolver();
                Uri root = DocumentsContract.buildDocumentUriUsingTree(tree,
                    DocumentsContract.getTreeDocumentId(tree));
                if (DocumentsContract.isDocumentUri(context, root)) {
                    resolver.takePersistableUriPermission(tree, flags & RW);
                    for (UriPermission grant : resolver.getPersistedUriPermissions()) {
                        if (tree.equals(grant.getUri()) && grant.isReadPermission()
                                && grant.isWritePermission()) return tree;
                    }
                }
            }
        } catch (RuntimeException error) {
            android.util.Log.w("TzlilPatch", "Tree grant unavailable");
        }
        Toast.makeText(context,"לא ניתן לשמור בתיקייה זו. בחרו תיקייה עם הרשאות קריאה וכתיבה",Toast.LENGTH_LONG).show();
        return null;
    }
}
