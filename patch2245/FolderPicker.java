package com.tzlil.patch;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;

// The original selection callback accepts a MediaStore RELATIVE_PATH.
public final class FolderPicker {
    static WeakReference<Activity> host=new WeakReference<>(null);
    private static final int REQUEST=0x5245;
    private static final WeakHashMap<Activity,FolderPicker> pending=new WeakHashMap<>();
    private final Object select, dismiss;
    private FolderPicker(Object select,Object dismiss){
        this.select=select;
        this.dismiss=dismiss;
    }
    public static void open(Object select,Object dismiss){
        Activity a=host.get();
        if(a==null || a.isDestroyed() || a.isFinishing() || pending.containsKey(a))return;
        FolderPicker request=new FolderPicker(select,dismiss);
        pending.put(a,request);
        a.getWindow().getDecorView().post(()->{
            if(a.isDestroyed()||a.isFinishing()){pending.remove(a);return;}
            Intent picker=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            TreeGrant.prepare(picker);
            try{a.startActivityForResult(picker,REQUEST);}
            catch(RuntimeException e){
                Toast.makeText(a,"לא ניתן לפתוח את בוחר התיקיות של Android",Toast.LENGTH_LONG).show();
                result(a,REQUEST,Activity.RESULT_CANCELED,null);
            }
        });
    }
    public static boolean result(Activity a,int code,int status,Intent data){
        if(code!=REQUEST)return false;
        FolderPicker request=pending.remove(a);
        if(request==null)return false;
        try{
            if(status!=Activity.RESULT_OK||data==null)return true;
            Uri tree=data.getData();
            String path=null;
            if(tree!=null && "com.android.externalstorage.documents".equals(tree.getAuthority())
                    && DocumentsContract.isTreeUri(tree)){
                path=FolderPath.relative(DocumentsContract.getTreeDocumentId(tree));
            }
            if(path==null){
                Toast.makeText(a,"בחרו תיקיית משנה באחסון הפנימי של המכשיר",Toast.LENGTH_LONG).show();
                return true;
            }
            if(TreeGrant.destination(a,TreeGrant.result(data))!=null)
                Class.forName("Y4.c").getMethod("b",Object.class).invoke(request.select,path);
        }catch(Exception e){
            Toast.makeText(a,"לא ניתן להשתמש בתיקייה שנבחרה",Toast.LENGTH_LONG).show();
        }finally{
            try{Class.forName("Y4.a").getMethod("a").invoke(request.dismiss);}
            catch(Exception e){android.util.Log.w("TzlilPatch","Folder dismissal failed");}
        }
        return true;
    }
}
