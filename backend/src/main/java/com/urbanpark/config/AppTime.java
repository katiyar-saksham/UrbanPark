package com.urbanpark.config;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

public final class AppTime {

    public static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static volatile Clock clock = Clock.system(IST);

    private AppTime() {
    }

    public static void setFixedClock(LocalDateTime istDateTime) {
        clock = Clock.fixed(istDateTime.atZone(IST).toInstant(), IST);
    }

    public static void resetClock() {
        clock = Clock.system(IST);
    }

    public static LocalDateTime nowDateTime() {
        return LocalDateTime.now(clock);
    }

    public static LocalDate nowDate() {
        return LocalDate.now(clock);
    }

    public static LocalTime nowTime() {
        return LocalTime.now(clock);
    }
}
