package ch.anton.stationboard_menubar.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Entry(String category, String number, String to, Stop stop) {}
