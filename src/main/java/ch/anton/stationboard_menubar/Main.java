package ch.anton.stationboard_menubar;

import ch.anton.stationboard_menubar.api.APIClient;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.prefs.Preferences;

public class Main {

    public static void main(String[] args) throws Exception {
        System.setProperty("apple.awt.UIElement", "true");

        Preferences prefs = Preferences.userNodeForPackage(Main.class);
        String station = prefs.get("station", "Zürich, Morgental");

        APIClient api = new APIClient();
        BoardService service = new BoardService(api, station);
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

        MenuBarRenderer renderer = new MenuBarRenderer(api, station, newStation -> {
            prefs.put("station", newStation);         // remember across restarts
            service.setStation(newStation);
            scheduler.execute(service::refresh);      // fetch right away, off the Swing thread
        });

        scheduler.scheduleAtFixedRate(service::refresh, 0, 30, TimeUnit.SECONDS);
        scheduler.scheduleAtFixedRate(() -> renderer.draw(service.current()), 1, 5, TimeUnit.SECONDS);
    }
}