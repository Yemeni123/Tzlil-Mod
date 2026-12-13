package com.tzlil.patch;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.widget.Toast;
import java.util.*;

final class Destination {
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
    static void tree(Activity a,int code,Uri hint){
        Intent tree=treeIntent(hint);
        PackageManager pm=a.getPackageManager();
        Set<String> seen=new HashSet<>();
        seen.add(a.getPackageName());
        for(ResolveInfo r:pm.queryIntentActivities(tree,PackageManager.MATCH_DEFAULT_ONLY))
            seen.add(r.activityInfo.packageName);
        int nativeCount=seen.size()-1;
        ArrayList<Intent> extra=new ArrayList<>();
        for(Intent pick:new Intent[]{new Intent("org.openintents.action.PICK_DIRECTORY"),
                new Intent("com.estrongs.action.PICK_DIRECTORY"),
                new Intent(Intent.ACTION_GET_CONTENT).setType(DocumentsContract.Document.MIME_TYPE_DIR),
                new Intent(Intent.ACTION_GET_CONTENT).setType("resource/folder"),
                new Intent(Intent.ACTION_GET_CONTENT).setType("inode/directory")}){
            for(ResolveInfo r:pm.queryIntentActivities(pick,PackageManager.MATCH_DEFAULT_ONLY|PackageManager.GET_RESOLVED_FILTER)){
                if(pick.getType()!=null&&!directoryFilter(r.filter,pick.getType()))continue;
                ActivityInfo info=r.activityInfo;
                if(!info.exported||!seen.add(info.packageName)||extra.size()>=2)continue;
                extra.add(new Intent(pick).setClassName(info.packageName,info.name));
            }
        }
        if(nativeCount<=1&&extra.isEmpty()){confirm(a,code,hint);return;}
        Intent choose=Intent.createChooser(tree,"בחירת תיקייה באמצעות");
        if(!extra.isEmpty())choose.putExtra(Intent.EXTRA_INITIAL_INTENTS,extra.toArray(new Intent[0]));
        requests.put(a,code);
        try{a.startActivityForResult(choose,BROWSE);}
        catch(RuntimeException e){requests.remove(a);confirm(a,code,hint);}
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
        if(status!=Activity.RESULT_OK||u==null)return FolderPicker.result(a,code,Activity.RESULT_CANCELED,null);
        Uri initial=null;
        try{
            int rw=Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION;
            if(STORAGE.equals(u.getAuthority())&&DocumentsContract.isTreeUri(u)&&u.getPathSegments().size()==2
                &&(data.getFlags()&rw)==rw)return FolderPicker.result(a,code,status,data);
            initial=hint(u);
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
