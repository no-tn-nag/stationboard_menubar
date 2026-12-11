package ch.anton.stationboard_menubar.model;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
@JsonIgnoreProperties(ignoreUnknown = true)
public record LocationsResponse(List<Location> stations) {}
