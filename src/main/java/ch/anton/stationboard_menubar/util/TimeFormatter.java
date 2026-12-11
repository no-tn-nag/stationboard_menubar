package ch.anton.stationboard_menubar.util;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

public class TimeFormatter {

    private static final DateTimeFormatter IN_PATTERN = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXX");

    public static OffsetDateTime parse(String s) {
        return OffsetDateTime.parse(s, IN_PATTERN);
    }

    public static String countdown(OffsetDateTime dep) {
        long min = Duration.between(OffsetDateTime.now(), dep).toMinutes();
        return min <= 0 ? "now" : min + "'";
    }
}
