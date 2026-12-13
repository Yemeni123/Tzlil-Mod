package com.tzlil.patch;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import java.io.*;
import java.lang.reflect.Proxy;
import java.security.MessageDigest;
import java.util.*;
import static com.tzlil.patch.PlayerPanel.*;
import static com.tzlil.patch.VolumeTransfer.*;

public final class WholeFolder {
    static final int SOURCE=0x5247,TARGET=0x5248;
    private static final String STORAGE="com.android.externalstorage.documents";
    private static final WeakHashMap<Activity,WholeFolder> pending=new WeakHashMap<>();
    private final boolean move;
    private final String path;
    private Uri source;
    private final List<Node> nodes=new ArrayList<>();
    private int files;
    private WholeFolder(boolean move,String path){this.move=move;this.path=path;}

    public static Object action(Object menu,boolean move)throws Exception{
        Class<?> fn=Class.forName("Y4.a");
        return Proxy.newProxyInstance(fn.getClassLoader(),new Class[]{fn},(proxy,method,args)->{
            switch(method.getName()){
                case "equals":return proxy==args[0];
                case "hashCode":return System.identityHashCode(proxy);
                case "toString":return "Folder action";
            }
            Activity a=FolderPicker.host.get();
            if(a!=null&&!a.isFinishing()){
                Class.forName("g0.Z").getMethod("setValue",Object.class).invoke(get(menu,"p"),false);
                WholeFolder job=new WholeFolder(move,(String)get(menu,"n"));
                new AlertDialog.Builder(a).setTitle(move?"העברת תיקייה שלמה":"העתקת תיקייה שלמה")
                    .setMessage("אשרו את תיקיית המקור ואז בחרו תיקיית יעד. כל הקבצים ותיקיות המשנה ייכללו.\n"+job.path)
                    .setNegativeButton("ביטול",null).setPositiveButton("בחירת מקור",(d,w)->job.pick(a,SOURCE)).show();
            }
            return Class.forName("L4.o").getField("a").get(null);
        });
    }
    private String hint(){
        if(path.startsWith("/storage/emulated/0/"))return "primary:"+path.substring(20);
        if(path.startsWith("/storage/")){
            int split=path.indexOf('/',9);
            if(split>9)return path.substring(9,split)+":"+path.substring(split+1);
        }
        return null;
    }
    private void pick(Activity a,int code){
        if(code==TARGET){
            pending.put(a,this);
            Destination.tree(a,code,null);
            return;
        }
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        TreeGrant.prepare(i);
        if(code==SOURCE&&hint()!=null&&android.os.Build.VERSION.SDK_INT>=26)
            i.putExtra(DocumentsContract.EXTRA_INITIAL_URI,DocumentsContract.buildDocumentUri(STORAGE,hint()));
        pending.put(a,this);
        try{a.startActivityForResult(i,code);}
        catch(RuntimeException e){pending.remove(a);message(a,"לא ניתן לפתוח בוחר תיקיות");}
    }
    static boolean result(Activity a,int code,int status,Intent data){
        WholeFolder job=pending.remove(a);
        if(job==null||status!=Activity.RESULT_OK||data==null)return true;
        try{
            Uri tree=data.getData();
            if(tree==null||!STORAGE.equals(tree.getAuthority())||!DocumentsContract.isTreeUri(tree))throw new IOException();
            String id=DocumentsContract.getTreeDocumentId(tree);
            if(id.endsWith(":")||id.indexOf(':')<1)throw new IOException();
            if(code==SOURCE){
                String expected=job.hint();
                String selected=id.substring(id.indexOf(':')+1);
                if(expected!=null?!new File(expected).equals(new File(id)):
                    !new File(selected).getName().equals(new File(job.path).getName())){
                    message(a,"בחרו את תיקיית המקור שהופיעה בתפריט");return true;
                }
                if(TreeGrant.destination(a,TreeGrant.result(data))==null)return true;
                job.source=DocumentsContract.buildDocumentUriUsingTree(tree,id);
                job.pick(a,TARGET);
            }else{
                String from=DocumentsContract.getDocumentId(job.source);
                if(FolderPath.nested(from,id)){
                    message(a,"בחרו יעד מחוץ לתיקיית המקור");return true;
                }
                if(TreeGrant.destination(a,TreeGrant.result(data))==null)return true;
                Uri parent=DocumentsContract.buildDocumentUriUsingTree(tree,id);
                Context c=a.getApplicationContext();
                message(c,"מעתיק ומאמת את התיקייה…");
                worker.execute(()->job.run(c,parent));
            }
        }catch(Exception e){message(a,"בחרו תיקיית משנה במכשיר או בכרטיס");}
        return true;
    }
    static final class Node{
        final Uri src;
        final String name,mime;
        Uri dest;
        byte[] hash;
        Node(Uri s,String n,String m){src=s;name=n;mime=m;}
        boolean dir(){return Document.MIME_TYPE_DIR.equals(mime);}
    }
    private static List<Node> children(ContentResolver r,Uri dir)throws Exception{
        List<Node> list=new ArrayList<>();
        Uri query=DocumentsContract.buildChildDocumentsUriUsingTree(dir,DocumentsContract.getDocumentId(dir));
        try(Cursor rows=r.query(query,new String[]{Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,Document.COLUMN_MIME_TYPE},null,null,null)){
            if(rows==null||rows.getExtras().getBoolean(DocumentsContract.EXTRA_LOADING)
                    ||rows.getExtras().containsKey(DocumentsContract.EXTRA_ERROR))throw new IOException();
            while(rows.moveToNext()){
                Uri uri=DocumentsContract.buildDocumentUriUsingTree(dir,rows.getString(0));
                list.add(new Node(uri,rows.getString(1),rows.getString(2)));
            }
        }
        return list;
    }
    private static byte[] read(ContentResolver r,Uri uri)throws Exception{
        try(InputStream in=r.openInputStream(uri)){return StreamCheck.digest(in,null,true);}
    }
    private void write(ContentResolver r,Node node,Uri parent,int depth)throws Exception{
        if(depth>128)throw new IOException();
        node.dest=DocumentsContract.createDocument(r,parent,node.mime,node.name);
        if(node.dest==null)throw new IOException();
        nodes.add(node);
        if(node.dir()){
            for(Node child:children(r,node.src))write(r,child,node.dest,depth+1);
        }else{
            try(InputStream in=r.openInputStream(node.src);OutputStream out=r.openOutputStream(node.dest,"w")){
                if(in==null||out==null)throw new IOException();
                node.hash=StreamCheck.digest(in,out,true);
            }
            if(!MessageDigest.isEqual(node.hash,read(r,node.dest)))throw new IOException();
            files++;
        }
    }
    private void run(Context c,Uri parent){
        try{
            ContentResolver r=c.getContentResolver();
            String id=DocumentsContract.getDocumentId(source);
            String name=new File(id.substring(id.indexOf(':')+1)).getName();
            for(Node n:children(r,parent))if(name.equalsIgnoreCase(n.name)){
                message(c,"כבר קיימת תיקייה בשם זה ביעד. בחרו יעד אחר");return;
            }
            write(r,new Node(source,name,Document.MIME_TYPE_DIR),parent,0);
            if(!move){message(c,"התיקייה הועתקה. אומתו "+files+" קבצים");return;}
            H.post(()->{
                Activity host=FolderPicker.host.get();
                if(host==null||host.isFinishing()||host.isDestroyed()){message(c,"העותק אומת והמקור נשמר");return;}
                new AlertDialog.Builder(host).setTitle("השלמת העברה")
                    .setMessage("אומתו "+files+" קבצים. למחוק את תיקיית המקור ואת תוכנה?\n"+id)
                    .setNegativeButton("שמירת המקור",null)
                    .setPositiveButton("מחיקת המקור",(d,w)->worker.execute(()->finishMove(c))).show();
            });
        }catch(Exception e){message(c,"ההעתקה נעצרה. המקור נשמר וייתכן עותק חלקי ביעד");}
    }
    private void finishMove(Context c){
        ContentResolver r=c.getContentResolver();
        try{
            for(Node n:nodes)if(!n.dir()&&(!MessageDigest.isEqual(n.hash,read(r,n.src))||
                    !MessageDigest.isEqual(n.hash,read(r,n.dest))))throw new IOException();
            for(int i=nodes.size()-1;i>=0;i--){
                Node n=nodes.get(i);
                if(n.dir()){
                    if(!children(r,n.src).isEmpty())throw new IOException();
                    try(Cursor cursor=r.query(n.dest,new String[]{Document.COLUMN_MIME_TYPE},null,null,null)){
                        if(cursor==null||!cursor.moveToFirst()||!Document.MIME_TYPE_DIR.equals(cursor.getString(0)))
                            throw new IOException();
                    }
                }
                if(!DocumentsContract.deleteDocument(r,n.src))throw new IOException();
            }
            message(c,"התיקייה הועברה");
        }catch(Exception e){message(c,"מחיקת המקור נעצרה. בדקו את שתי התיקיות");}
    }
}
