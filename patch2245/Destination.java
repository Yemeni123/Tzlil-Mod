package com.tzlil.patch;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.widget.Toast;
import java.util.WeakHashMap;

final class Destination {
    static final int BROWSE=0x5249;
    private static final WeakHashMap<Activity,Integer> requests=new WeakHashMap<>();
    private static final String EXTERNAL="com.android.externalstorage.documents";

    private static void cancel(Activity a,int code){
        FolderPicker.result(a,code,Activity.RESULT_CANCELED,null);
    }
    static void browse(Activity a,int code){
        Intent i=new Intent(Intent.ACTION_GET_CONTENT).setType("*/*")
            .addCategory(Intent.CATEGORY_OPENABLE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        // Prefer the system file browser with its own recent files and app drawer.
        ComponentName ui=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).resolveActivity(a.getPackageManager());
        if(ui!=null&&ui.getPackageName().endsWith(".documentsui")){
            i.setPackage(ui.getPackageName());
            if(i.resolveActivity(a.getPackageManager())==null)i.setPackage(null);
        }
        requests.put(a,code);
        try{a.startActivityForResult(i,BROWSE);}
        catch(RuntimeException e){
            requests.remove(a);
            tree(a,code,null);
        }
    }
    static boolean returned(Activity a,int status,Intent data){
        Integer code=requests.remove(a);
        if(code==null)return true;
        if(status!=Activity.RESULT_OK||data==null||data.getData()==null){
            cancel(a,code);
            return true;
        }
        Uri hint=null;
        try{
            Uri u=data.getData();
            if("content".equals(u.getScheme())&&EXTERNAL.equals(u.getAuthority())
                    &&DocumentsContract.isTreeUri(u)&&u.getPathSegments().size()==2){
                int required=Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        |Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION;
                if((data.getFlags()&required)==required)return FolderPicker.result(a,code,status,data);
                hint=DocumentsContract.buildDocumentUri(EXTERNAL,DocumentsContract.getTreeDocumentId(u));
            }else if(Build.VERSION.SDK_INT>=26&&"content".equals(u.getScheme())){
                if("media".equals(u.getAuthority()))u=MediaStore.getDocumentUri(a,u);
                if(u!=null&&EXTERNAL.equals(u.getAuthority())&&DocumentsContract.isDocumentUri(a,u)){
                    String id=DocumentsContract.getDocumentId(u);
                    String parent=DocumentsContract.Document.MIME_TYPE_DIR.equals(a.getContentResolver().getType(u))
                        ?id:FolderPath.parent(id);
                    if(parent!=null)hint=DocumentsContract.buildDocumentUri(EXTERNAL,parent);
                }
            }
        }catch(RuntimeException ignored){}
        if(hint==null)Toast.makeText(a,"בחרו את תיקיית היעד ואשרו גישה",Toast.LENGTH_SHORT).show();
        tree(a,code,hint);
        return true;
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
