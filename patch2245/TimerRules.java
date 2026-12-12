package com.tzlil.patch;

final class TimerRules {
    static long seconds(String value) {
        if (!value.matches("[0-9]{1,3}:[0-5]?[0-9]:[0-5]?[0-9]"))
            throw new IllegalArgumentException();
        String[] parts = value.split(":");
        long total = Long.parseLong(parts[0]) * 3600
                + Long.parseLong(parts[1]) * 60 + Long.parseLong(parts[2]);
        if (total == 0) throw new IllegalArgumentException();
        return total;
    }

    static int transition(int left, int reason) {
        // The playback engine pauses at the last boundary without a transition.
        return left > 1 && (reason == 0 || reason == 1) ? left - 1 : left;
    }
}
