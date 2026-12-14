package com.application.lms.codelabProgress.utils;

public final class AveragesCodelabsProgress {

    private AveragesCodelabsProgress() {
    }

    public static int toPercentage(long done, long total) {
        if (total == 0) {
            return 0;
        }
        return (int) Math.round(done * 100.0 / total);
    }
}
