package com.urbanpark.config;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

public final class AppTime {

    public static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    public static final Clock CLOCK = Clock.system(IST);

    private AppTime() {
    }

    public static LocalDateTime nowDateTime() {
        return LocalDateTime.now(CLOCK);
    }

    public static LocalDate nowDate() {
        return LocalDate.now(CLOCK);
    }

    public static LocalTime nowTime() {
        return LocalTime.now(CLOCK);
    }
}
