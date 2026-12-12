package com.tzlil.patch;

public class TimerTest {
    public static void main(String[] args) {
        assert TimerRules.seconds("01:02:03") == 3723;
        assert TimerRules.seconds("0:0:1") == 1;
        for (String bad : new String[]{"0:0:0","00:60:00","00:00:60","-1:0:1","0:1:0:","1000:1:0"}) {
            try {
                TimerRules.seconds(bad);
                throw new AssertionError(bad);
            } catch (IllegalArgumentException expected) {}
        }
        int count = 3;
        for (int reason : new int[]{2,2,3,2}) count = TimerRules.transition(count,reason);
        assert count == 3;
        count = TimerRules.transition(count,1);
        assert count == 2;
        assert TimerRules.transition(count,2) == 2;
        assert TimerRules.transition(count,0) == 1;
        assert TimerRules.transition(1,2) == 1;
        assert TimerRules.transition(0,1) == 0;
    }
}
