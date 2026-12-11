package ch.anton.stationboard_menubar.model;

import ch.anton.stationboard_menubar.util.TimeFormatter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.OffsetDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Stop(String departure, String platform, Integer delay, Prognosis prognosis) {
    public OffsetDateTime effectiveDeparture() {
        if (prognosis != null && prognosis.departure() != null) {
            return TimeFormatter.parse(prognosis.departure());
        }
        OffsetDateTime scheduled = TimeFormatter.parse(departure);
        return (delay != null) ? scheduled.plusMinutes(delay) : scheduled;
    }
}
