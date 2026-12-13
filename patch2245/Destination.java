package com.tzlil.patch;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.widget.Toast;

final class Destination {
    private static void cancel(Activity a,int code){
        FolderPicker.result(a,code,Activity.RESULT_CANCELED,null);
    }
    static void tree(Activity a,int code,Uri hint){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        TreeGrant.prepare(i);
        if(hint!=null&&Build.VERSION.SDK_INT>=26)i.putExtra(DocumentsContract.EXTRA_INITIAL_URI,hint);
        try{a.startActivityForResult(i,code);}
        catch(RuntimeException e){
            Toast.makeText(a,"לא ניתן לפתוח את בוחר התיקיות",Toast.LENGTH_LONG).show();
            cancel(a,code);
        }
    }
}
