package com.tzlil.patch;
import java.io.*;
import java.util.*;
public class StreamTest {
    public static void main(String[] args)throws Exception{
        byte[] data=new byte[200003];
        new Random(23).nextBytes(data);
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] hash=StreamCheck.digest(new ByteArrayInputStream(data),out);
        assert Arrays.equals(data,out.toByteArray());
        assert Arrays.equals(hash,StreamCheck.digest(new ByteArrayInputStream(out.toByteArray()),null));
        data[66666]^=1;
        assert !Arrays.equals(hash,StreamCheck.digest(new ByteArrayInputStream(data),null));
        try{StreamCheck.digest(new ByteArrayInputStream(new byte[0]),null);throw new AssertionError();}
        catch(EOFException expected){}
        assert StreamCheck.digest(new ByteArrayInputStream(new byte[0]),null,true).length==32;
    }
}
