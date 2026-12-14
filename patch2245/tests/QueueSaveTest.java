package com.tzlil.patch;
import java.util.*;
import java.util.concurrent.*;
public class QueueSaveTest {
    public static void main(String[] args)throws Exception{
        List<Integer> ids=Arrays.asList(10,20,30);
        assert QueueSave.valid(ids,2,3);
        assert !QueueSave.valid(Collections.emptyList(),0,0);
        assert !QueueSave.valid(ids,0,4);
        assert !QueueSave.valid(ids,3,3);
        assert !QueueSave.valid(ids,-1,3);
        CountDownLatch gate=new CountDownLatch(1);
        List<Integer> written=Collections.synchronizedList(new ArrayList<>());
        QueueSave.submit(()->{
            try{gate.await();}catch(InterruptedException e){throw new AssertionError(e);}
            written.add(10);
        },false);
        QueueSave.submit(()->written.add(20),false);
        gate.countDown();
        QueueSave.submit(()->written.add(30),true);
        assert written.equals(ids);
        System.out.println("Queue exit checks passed");
    }
}
