package ch.anton.stationboard_menubar.api;

import ch.anton.stationboard_menubar.model.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public class APIClient {
    private final HttpClient client;
    private static final String BASE = "https://transport.opendata.ch/v1/stationboard?station=";
    private final ObjectMapper mapper;
    private static final int LIMIT = 10;
    private static final String LOCATIONS = "https://transport.opendata.ch/v1/locations?type=station&query=";

    private static final Set<String> TRAIN_CATEGORIES = Set.of("S", "SN", "IC", "ICE", "ICN", "IR", "IRE", "RE", "R", "EC", "EN", "RJX", "TGV", "PE");


    public APIClient() {
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.mapper = new ObjectMapper();
    }

    public List<Departure> fetch(String station) throws Exception {
        String encoded = URLEncoder.encode(station, StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder( URI.create(BASE + encoded + "&limit=" + LIMIT)).timeout(Duration.ofSeconds(15)).GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("API returned HTTP " + response.statusCode());
        }
        StationboardResponse parsed = mapper.readValue(response.body(), StationboardResponse.class);
        return parsed.stationboard().stream().map(APIClient::toDeparture).sorted(Comparator.comparing(Departure::time)).toList();
    }

    private static Departure toDeparture(Entry e) {
        return new Departure(lineLabel(e), e.to(), e.stop().effectiveDeparture(), e.stop().platform());
    }

    private static String lineLabel(Entry e) {
        return TRAIN_CATEGORIES.contains(e.category())
                ? e.category() + e.number()
                : e.number();
    }

    public List<String> searchStations(String query) throws Exception {
        String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder(URI.create(LOCATIONS + encoded))
                .timeout(Duration.ofSeconds(10)).GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("API returned HTTP " + response.statusCode());
        }
        LocationsResponse parsed = mapper.readValue(response.body(), LocationsResponse.class);
        if (parsed.stations() == null) return List.of();
        return parsed.stations().stream()
                .filter(s -> s.id() != null && s.name() != null)
                .map(Location::name)
                .toList();
    }
}

