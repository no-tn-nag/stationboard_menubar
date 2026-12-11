package ch.anton.stationboard_menubar.model;

import java.time.OffsetDateTime;

public record Departure(String line, String destination, OffsetDateTime time, String platform) {}
