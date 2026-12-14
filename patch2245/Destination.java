package com.tzlil.patch;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.widget.Toast;
import java.util.*;

public final class Destination {
    private static final String STORAGE="com.android.externalstorage.documents";
    static final int BROWSE=0x5249;
    private static final WeakHashMap<Activity,Integer> requests=new WeakHashMap<>();
    private static Intent treeIntent(Uri hint){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        TreeGrant.prepare(i);
        if(hint!=null&&Build.VERSION.SDK_INT>=26)i.putExtra(DocumentsContract.EXTRA_INITIAL_URI,hint);
        return i;
    }
    // A wildcard GET_CONTENT handler can return only files even when queried
    // with inode/directory. Require an explicit directory MIME declaration.
    static boolean directoryFilter(IntentFilter filter,String mime){
        if(filter!=null)for(int n=0;n<filter.countDataTypes();n++)
            if(mime.equals(filter.getDataType(n)))return true;
        return false;
    }
    static SharedPreferences settings(Context c){return c.getSharedPreferences("plus_transfer",0);}
    public static boolean openSetting(String key){
        if(!"plus_destination".equals(key))return false;
        Activity a=FolderPicker.host.get();
        if(a==null||a.isFinishing()||a.isDestroyed())return true;
        SharedPreferences prefs=settings(a);
        String[] labels={"בחירת תיקייה ישירות בסייר Android","מעבר לסיירים אחרים ואז אישור תיקייה"};
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(a)
            .setTitle("יעד להעתקה ולהעברה")
            .setSingleChoiceItems(labels,prefs.getBoolean("browse",false)?1:0,(d,index)->{
                prefs.edit().putBoolean("browse",index==1).apply();
                d.dismiss();
            }).setNegativeButton("ביטול",null).create();
        dialog.getWindow().getDecorView().setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        dialog.show();
        return true;
    }
    static void tree(Activity a,int code,Uri hint){
        if(code==WholeFolder.SOURCE||!settings(a).getBoolean("browse",false)){confirm(a,code,hint);return;}
        // DocumentsUI lists external apps in GET_CONTENT mode only.
        PackageManager pm=a.getPackageManager();
        Intent browse=new Intent(Intent.ACTION_GET_CONTENT).setType("*/*")
            .addCategory(Intent.CATEGORY_OPENABLE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        for(ResolveInfo r:pm.queryIntentActivities(treeIntent(null),PackageManager.MATCH_DEFAULT_ONLY)){
            String pkg=r.activityInfo.packageName;
            if(!pkg.endsWith(".documentsui")||(r.activityInfo.applicationInfo.flags&ApplicationInfo.FLAG_SYSTEM)==0)continue;
            try{
                requests.put(a,code);
                Toast.makeText(a,"בחרו קובץ בתיקיית היעד, או חזרו לבחירת תיקייה ישירה",Toast.LENGTH_LONG).show();
                a.startActivityForResult(browse.setPackage(pkg),BROWSE);
                return;
            }catch(RuntimeException ignored){requests.remove(a);}
        }
        confirm(a,code,hint);
    }
    // Third-party paths are navigation hints only. Require a real tree grant.
    static Uri hint(Uri u){
        if(STORAGE.equals(u.getAuthority())){
            String id=DocumentsContract.isTreeUri(u)?DocumentsContract.getTreeDocumentId(u):DocumentsContract.getDocumentId(u);
            return DocumentsContract.buildDocumentUri(STORAGE,id);
        }
        String path=u.getPath();
        if(path==null)return null;
        String id=null;
        if(path.startsWith("/storage/emulated/0/"))id="primary:"+path.substring(20);
        else if(path.matches("/storage/[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}/.*"))id=path.substring(9,18)+":"+path.substring(19);
        return id==null?null:DocumentsContract.buildDocumentUri(STORAGE,id);
    }
    static boolean result(Activity a,int status,Intent data){
        Integer code=requests.remove(a);
        if(code==null)return true;
        Uri u=data==null?null:data.getData();
        if(status!=Activity.RESULT_OK||u==null){
            new android.app.AlertDialog.Builder(a).setTitle("בחירת תיקיית יעד")
                .setMessage("אפשר לבחור ישירות גם תיקייה ריקה.")
                .setPositiveButton("בחירת תיקייה",(d,w)->confirm(a,code,null))
                .setNegativeButton("ביטול",(d,w)->FolderPicker.result(a,code,Activity.RESULT_CANCELED,null))
                .setOnCancelListener(d->FolderPicker.result(a,code,Activity.RESULT_CANCELED,null)).show();
            return true;
        }
        Uri initial=null;
        try{
            int rw=Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION;
            if(STORAGE.equals(u.getAuthority())&&DocumentsContract.isTreeUri(u)&&u.getPathSegments().size()==2
                &&(data.getFlags()&rw)==rw)return FolderPicker.result(a,code,status,data);
            if(Build.VERSION.SDK_INT>=26&&"media".equals(u.getAuthority()))
                u=android.provider.MediaStore.getDocumentUri(a,u);
            Uri doc=u==null?null:hint(u);
            if(doc!=null){
                String id=DocumentsContract.getDocumentId(doc);
                int colon=id.indexOf(':');
                if(colon>0){
                    int slash=id.lastIndexOf('/');
                    String parent=id.substring(0,slash>colon?slash:colon+1);
                    initial=DocumentsContract.buildDocumentUri(STORAGE,parent);
                }
            }
        }catch(RuntimeException ignored){}
        Toast.makeText(a,"בחרו את התיקייה ואשרו גישה באנדרואיד",Toast.LENGTH_SHORT).show();
        confirm(a,code,initial);
        return true;
    }
    private static void confirm(Activity a,int code,Uri hint){
        try{a.startActivityForResult(treeIntent(hint),code);}
        catch(RuntimeException e){
            Toast.makeText(a,"לא ניתן לפתוח את בוחר התיקיות",Toast.LENGTH_LONG).show();
            FolderPicker.result(a,code,Activity.RESULT_CANCELED,null);
        }
    }
}
