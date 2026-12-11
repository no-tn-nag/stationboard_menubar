package ch.anton.stationboard_menubar.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Prognosis(String departure, String platform) {}
