package ch.anton.stationboard_menubar;

import ch.anton.stationboard_menubar.api.APIClient;
import ch.anton.stationboard_menubar.model.Departure;
import ch.anton.stationboard_menubar.util.TimeFormatter;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowEvent;
import java.awt.event.WindowFocusListener;
import java.awt.image.BaseMultiResolutionImage;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

public class MenuBarRenderer {

    private static final int ROWS = 8;
    private final JLabel label = new JLabel();
    private final JFrame dropdown = new JFrame();
    private long lastHidden = 0;
    private final APIClient api;
    private final Consumer<String> onStationChanged;
    private volatile String station;

    public MenuBarRenderer(APIClient api, String station, Consumer<String> onStationChanged) throws Exception {
        if (!SystemTray.isSupported()) {
            throw new IllegalStateException("SystemTray is not supported");
        }
        this.api = api;
        this.station = station;
        this.onStationChanged = onStationChanged;
        EventQueue.invokeAndWait(this::setupUi);
    }

    public void draw(List<Departure> departures) {
        String html = toHtml(station, departures);
        EventQueue.invokeLater(() -> {
            label.setText(html);
            dropdown.pack();
        });
    }

    private void setupUi() {
        label.setOpaque(true);
        label.setBackground(Color.BLACK);
        label.setText(toHtml(station, List.of()));          // ← station added

        dropdown.setUndecorated(true);
        dropdown.setAlwaysOnTop(true);
        dropdown.getContentPane().setBackground(Color.BLACK);

        // ↓ this block replaces "dropdown.add(label);"
        JLabel settings = new JLabel("Settings…");
        settings.setForeground(Color.GRAY);
        settings.setBorder(BorderFactory.createEmptyBorder(2, 10, 8, 10));
        settings.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        settings.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { openSettings(); }
        });

        JLabel quit = new JLabel("Quit");
        quit.setForeground(Color.GRAY);
        quit.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        quit.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { System.exit(0); }
        });

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(settings, BorderLayout.WEST);
        footer.add(quit, BorderLayout.EAST);


        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.BLACK);
        panel.add(label, BorderLayout.CENTER);
        panel.add(footer, BorderLayout.SOUTH);
        dropdown.add(panel);
        // ↑ end of new block

        dropdown.pack();
        dropdown.pack();

        dropdown.addWindowFocusListener(new WindowFocusListener() {
            @Override public void windowLostFocus(WindowEvent e) { hideDropdown(); }
            @Override public void windowGainedFocus(WindowEvent e) {}
        });

        TrayIcon trayIcon = new TrayIcon(loadIcon(), "Stationboard");
        trayIcon.setImageAutoSize(false);
        trayIcon.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (dropdown.isVisible()) {
                    hideDropdown();
                } else if (System.currentTimeMillis() - lastHidden > 300) {
                    showDropdown(e.getXOnScreen());
                }
            }
        });

        try {
            SystemTray.getSystemTray().add(trayIcon);
        } catch (AWTException e) {
            throw new RuntimeException(e);
        }
    }

    private void showDropdown(int clickX) {
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int x = clickX - dropdown.getWidth() / 2;
        x = Math.clamp(x, usable.x, usable.x + usable.width - dropdown.getWidth());
        dropdown.setLocation(x, usable.y);   // usable.y = just below the menu bar
        dropdown.setVisible(true);
        dropdown.toFront();
        dropdown.requestFocus();
    }

    private void hideDropdown() {
        dropdown.setVisible(false);
        lastHidden = System.currentTimeMillis();
    }

    private static String toHtml(String station, List<Departure> departures) {
        StringBuilder sb = new StringBuilder();
        sb.append("<html><body style='background-color:#000000; color:#FFC800; "
                        + "font-family:Verdana; font-weight:bold; font-size:12pt; margin:6px'>")
                .append("<table cellspacing='0' cellpadding='2'>")
                .append("<tr><td colspan='3' style='color:#FFFFFF; padding-bottom:6px'>")
                .append(escape(station)).append("</td></tr>");

        for (int i = 0; i < Math.min(ROWS, departures.size()); i++) {
            Departure d = departures.get(i);
            sb.append("<tr>")
                    .append("<td width='60' nowrap>").append(escape(d.line())).append("</td>")
                    .append("<td width='230' nowrap>").append(escape(shorten(d.destination()))).append("</td>")
                    .append("<td width='40' align='right' nowrap>")
                    .append(TimeFormatter.countdown(d.time())).append("</td>")
                    .append("</tr>");
        }
        return sb.append("</table></body></html>").toString();
    }

    private void openSettings() {
        hideDropdown();
        String chosen = StationDialog.ask(api, station);
        if (chosen != null && !chosen.equals(station)) {
            station = chosen;
            label.setText(toHtml(chosen, List.of()));   // show the new name immediately
            dropdown.pack();
            onStationChanged.accept(chosen);
        }
    }

    private static String shorten(String s) {
        s = s.replaceFirst("^Zürich, ", "");
        return s.length() <= 24 ? s : s.substring(0, 23) + "…";
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static Image loadIcon() {
        String color = isDarkMode() ? "white" : "black";
        try {
            BufferedImage x1 = ImageIO.read(MenuBarRenderer.class.getResource("/trayicon-" + color + ".png"));
            BufferedImage x2 = ImageIO.read(MenuBarRenderer.class.getResource("/trayicon-" + color + "@2x.png"));
            return new BaseMultiResolutionImage(x1, x2);   // Java picks the right size per screen
        } catch (IOException e) {
            throw new RuntimeException("Tray icon not found", e);
        }
    }

    private static boolean isDarkMode() {
        try {
            Process p = new ProcessBuilder("defaults", "read", "-g", "AppleInterfaceStyle").start();
            return new String(p.getInputStream().readAllBytes()).trim().equals("Dark");
        } catch (IOException e) {
            return false;
        }
    }
}
