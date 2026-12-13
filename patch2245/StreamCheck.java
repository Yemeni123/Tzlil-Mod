package com.tzlil.patch;
import java.io.*;
import java.security.MessageDigest;

final class StreamCheck {
    static byte[] digest(InputStream in,OutputStream out)throws Exception{
        return digest(in,out,false);
    }
    static byte[] digest(InputStream in,OutputStream out,boolean allowEmpty)throws Exception{
        MessageDigest hash=MessageDigest.getInstance("SHA-256");
        byte[] block=new byte[65536];
        long total=0;
        for(int n;(n=in.read(block))!=-1;){
            if(out!=null)out.write(block,0,n);
            hash.update(block,0,n);
            total+=n;
        }
        if(total==0&&!allowEmpty)throw new EOFException();
        return hash.digest();
    }
}
