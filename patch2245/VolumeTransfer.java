package com.tzlil.patch;

import android.app.Activity;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.storage.*;
import android.provider.*;
import android.widget.Toast;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import static com.tzlil.patch.PlayerPanel.*;

final class VolumeTransfer {
    static final int DELETE=0x5246;
    static final ExecutorService worker=Executors.newSingleThreadExecutor();
    static void message(Context c,String s){
        H.post(()->Toast.makeText(c,s,Toast.LENGTH_LONG).show());
    }
    static String volume(Context c,String id){
        for(StorageVolume v:c.getSystemService(StorageManager.class).getStorageVolumes()){
            if(!"mounted".equals(v.getState()))continue;
            if(v.isPrimary()?"primary".equals(id):id.equalsIgnoreCase(v.getUuid()))
                return v.getMediaStoreVolumeName();
        }
        return null;
    }
    // Resolve the actual source volume. Never assume that "external" means primary.
    static String sourceVolume(Context c,Object song,Uri uri) throws Exception {
        if("media".equals(uri.getAuthority())){
            try(Cursor cursor=c.getContentResolver().query(uri,new String[]{"volume_name"},null,null,null)){
                if(cursor!=null&&cursor.moveToFirst()&&!cursor.isNull(0))return cursor.getString(0);
            }
        }
        if("com.android.externalstorage.documents".equals(uri.getAuthority())
                &&DocumentsContract.isDocumentUri(c,uri)){
            return volume(c,DocumentsContract.getDocumentId(uri).split(":",2)[0]);
        }
        File f=new File((String)get(song,"g"));
        if(!f.isAbsolute())return null;
        StorageVolume v=c.getSystemService(StorageManager.class).getStorageVolume(f);
        return v==null?null:v.getMediaStoreVolumeName();
    }
    static void start(Activity a,Object callback,Uri tree,String target,String path)throws Exception{
        Context c=a.getApplicationContext();
        boolean copy=(Boolean)get(callback,"m");
        List<?> songs=new ArrayList<>((List<?>)get(callback,"o"));
        Object model=get(callback,"n");
        message(c,copy?"מכין העתקה…":"מכין העברה…");
        worker.execute(()->{
            ArrayList<Object> same=new ArrayList<>();
            LinkedHashSet<Uri> remove=new LinkedHashSet<>();
            int verified=0,failed=0;
            String reason="";
            for(Object song:songs){
                try{
                    Uri src=(Uri)no(song,"j");
                    if(copy){
                        copyVerified(c,src,song,tree);
                        verified++;
                        continue;
                    }
                    String from=sourceVolume(c,song,src);
                    if(from==null||"external".equals(from))throw new IOException();
                    if(target.equalsIgnoreCase(from)){
                        same.add(song);
                        continue;
                    }
                    Uri media=copy?null:mediaSource(c,src,song);
                    if(!copy && media==null)throw new IOException();
                    copyVerified(c,copy?src:media,song,tree);
                    verified++;
                    if(!copy)remove.add(media);
                }catch(Exception e){
                    failed++;
                    android.util.Log.w("TzlilPatch","Transfer failed",e);
                    reason=e instanceof SecurityException?"אין הרשאה":e instanceof FileNotFoundException?"קובץ לא זמין":
                        e.getMessage()!=null&&e.getMessage().contains("ENOSPC")?"אין מקום פנוי":"שגיאת קריאה, כתיבה או אימות";
                }
            }
            String result="אומתו "+verified+" מתוך "+songs.size()+" קבצים"+(failed>0?" · "+reason:"");
            int count=verified, errors=failed;
            H.post(()->{
                if(!same.isEmpty()){
                    try{
                        Object local=callback.getClass().getConstructor(boolean.class,Object.class,Object.class,int.class)
                            .newInstance(copy,model,same,3);
                        String relative=copy&&!"external_primary".equals(target)?target+":"+path:path;
                        Class.forName("Y4.c").getMethod("b",Object.class).invoke(local,relative);
                    }catch(Exception e){message(c,"לא ניתן להפעיל את הפעולה המקומית");}
                }
                if(copy||count+errors>0)message(c,songs.isEmpty()?"לא נבחרו קבצים":result);
                if(!remove.isEmpty()){
                    Activity current=FolderPicker.host.get();
                    try{
                        if(current==null||current.isFinishing()||current.isDestroyed())throw new IOException();
                        current.startIntentSenderForResult(MediaStore.createDeleteRequest(c.getContentResolver(),remove)
                            .getIntentSender(),DELETE,null,0,0,0);
                    }catch(Exception e){message(c,"לא ניתן לבקש מחיקה. המקור נשאר במקומו");}
                }
            });
        });
    }
    private static Uri mediaSource(Context c,Uri src,Object song)throws Exception{
        if("media".equals(src.getAuthority()))return src;
        if(DocumentsContract.isDocumentUri(c,src))
            return MediaStore.getMediaUri(c,src);
        String path=(String)get(song,"g");
        Uri collection=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        try(Cursor rows=c.getContentResolver().query(collection,new String[]{"_id"},"_data=?",new String[]{path},null)){
            return rows!=null&&rows.getCount()==1&&rows.moveToFirst()?ContentUris.withAppendedId(collection,rows.getLong(0)):null;
        }
    }
    private static void copyVerified(Context c,Uri src,Object song,Uri tree)throws Exception{
        ContentResolver r=c.getContentResolver();
        String name=new File((String)get(song,"g")).getName();
        String type=null;
        if("content".equals(src.getScheme())){
            type=r.getType(src);
            try(Cursor info=r.query(src,new String[]{"_display_name"},null,null,null)){
                if(info!=null&&info.moveToFirst()&&!info.isNull(0))name=info.getString(0);
            }
        }else if(!"file".equals(src.getScheme()))throw new IOException();
        if(name.isEmpty()||name.contains("/")||name.equals(".")||name.equals(".."))throw new IOException();
        if(type==null)type="application/octet-stream";
        Uri root=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
        Uri dest=null;
        boolean ok=false;
        try{
            byte[] expected;
            try(InputStream in=r.openInputStream(src)){
                if(in==null)throw new IOException();
                dest=DocumentsContract.createDocument(r,root,type,name);
                if(dest==null)throw new IOException();
                try(OutputStream out=r.openOutputStream(dest,"w")){
                    if(out==null)throw new IOException();
                    expected=StreamCheck.digest(in,out);
                }
            }
            try(InputStream check=r.openInputStream(dest)){
                if(check==null||!MessageDigest.isEqual(expected,StreamCheck.digest(check,null)))throw new IOException();
            }
            ok=true;
        }finally{
            if(!ok&&dest!=null)DocumentsContract.deleteDocument(r,dest);
        }
    }
}
