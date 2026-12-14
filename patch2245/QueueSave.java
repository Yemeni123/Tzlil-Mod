package com.tzlil.patch;

import java.util.List;
import java.util.concurrent.*;

/** Serialize lifecycle saves in capture order. Explicit queue edits use the native editor. */
public final class QueueSave {
    private static final ExecutorService writer=Executors.newSingleThreadExecutor(r->{
        Thread t=new Thread(r,"persist-queue");
        t.setDaemon(true);
        return t;
    });
    public static boolean valid(List<?> ids,int index,int count){
        return ids!=null && count>0 && count==ids.size() && index>=0 && index<count;
    }
    public static void submit(Runnable save,boolean wait){
        Future<?> result=writer.submit(save);
        if(!wait)return;
        try{result.get(2,TimeUnit.SECONDS);}
        catch(InterruptedException e){Thread.currentThread().interrupt();}
        catch(TimeoutException e){/* Leave the write queued, as with the original timed join. */}
        catch(ExecutionException e){e.getCause().printStackTrace();}
    }
}
