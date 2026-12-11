package ch.anton.stationboard_menubar;

import ch.anton.stationboard_menubar.api.APIClient;
import ch.anton.stationboard_menubar.model.Departure;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;

public class BoardService {
    private static final Duration GRACE = Duration.ofSeconds(30);
    private static final Duration STALE_AFTER = Duration.ofMinutes(2);
    private final APIClient client;
    private volatile String station;
    private volatile List<Departure> departures = List.of();
    private volatile Instant lastSuccess = null;

    public BoardService(APIClient client, String station) {
        this.client = client;
        this.station = station;
    }

    public void setStation(String station) {
        this.station = station;
        this.departures = List.of();     // don't show the old station's departures
    }

    public void refresh() {
        String s = station;
        try {
            List<Departure> fresh = client.fetch(s);
            if (s.equals(station)) {
                departures = fresh;
                lastSuccess = Instant.now();
            }
        } catch (Exception e) {
            System.err.println("Refresh failed: " + e);
        }
    }

    public List<Departure> current() {
        OffsetDateTime cutoff = OffsetDateTime.now().minus(GRACE);
        return departures.stream().filter(d -> d.time().isAfter(cutoff)).toList();
    }

    public boolean isStale() {
        Instant last = lastSuccess;
        return last == null || Duration.between(last, Instant.now()).compareTo(STALE_AFTER) > 0;
    }


}
