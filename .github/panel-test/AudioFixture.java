package com.tzlil.patch;
import android.content.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.*;
import java.nio.*;
public class AudioFixture extends ContentProvider {
    public boolean onCreate(){return true;}
    public String getType(Uri u){return "audio/wav";}
    public android.database.Cursor query(Uri u,String[] p,String s,String[] args,String sort){return null;}
    public int delete(Uri u,String s,String[] args){return 0;}
    public int update(Uri u,ContentValues v,String s,String[] args){return 0;}
    public Uri insert(Uri u,ContentValues v){return null;}
    public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
        File file=new File(getContext().getFilesDir(),"tone.wav");
        int n=8000*20;
        ByteBuffer b=ByteBuffer.allocate(44+n*2).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36+n*2).put("WAVEfmt ".getBytes()).putInt(16)
            .putShort((short)1).putShort((short)1).putInt(8000).putInt(16000)
            .putShort((short)2).putShort((short)16).put("data".getBytes()).putInt(n*2);
        for(int i=0;i<n;i++)b.putShort((short)(500*Math.sin(i*0.3)));
        try(FileOutputStream out=new FileOutputStream(file)){out.write(b.array());}
        catch(IOException e){throw new FileNotFoundException();}
        return ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY);
    }
}
