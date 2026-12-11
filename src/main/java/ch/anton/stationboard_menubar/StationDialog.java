package ch.anton.stationboard_menubar;

import ch.anton.stationboard_menubar.api.APIClient;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class StationDialog {

    /** Opens the dialog and blocks until closed. Returns the chosen station, or null if cancelled. */
    public static String ask(APIClient api, String current) {
        JDialog dialog = new JDialog((Frame) null, "Select station", true);
        JTextField field = new JTextField(current, 24);
        JList<String> list = new JList<>(new DefaultListModel<>());
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setVisibleRowCount(8);
        JLabel status = new JLabel(" ");
        JButton ok = new JButton("OK");
        JButton cancel = new JButton("Cancel");
        ok.setEnabled(false);

        String[] result = {null};

        // search 300 ms after the last keystroke, not on every key
        Timer debounce = new Timer(300, e -> search(api, field.getText().trim(), field, list, status));
        debounce.setRepeats(false);
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { debounce.restart(); }
            @Override public void removeUpdate(DocumentEvent e) { debounce.restart(); }
            @Override public void changedUpdate(DocumentEvent e) {}
        });

        list.addListSelectionListener(e -> ok.setEnabled(list.getSelectedValue() != null));
        list.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && list.getSelectedValue() != null) {
                    result[0] = list.getSelectedValue();
                    dialog.dispose();
                }
            }
        });
        ok.addActionListener(e -> { result[0] = list.getSelectedValue(); dialog.dispose(); });
        cancel.addActionListener(e -> dialog.dispose());

        // layout
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.add(cancel);
        buttons.add(ok);
        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.add(status, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        content.add(field, BorderLayout.NORTH);
        content.add(new JScrollPane(list), BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(ok);   // Enter = OK
        dialog.pack();
        dialog.setLocationRelativeTo(null);          // centre of the screen
        dialog.setAlwaysOnTop(true);

        debounce.start();         // show suggestions for the current station right away
        dialog.setVisible(true);  // blocks here until dispose()
        debounce.stop();
        return result[0];
    }

    private static void search(APIClient api, String query, JTextField field,
                               JList<String> list, JLabel status) {
        DefaultListModel<String> model = (DefaultListModel<String>) list.getModel();
        if (query.length() < 2) {
            model.clear();
            status.setText(" ");
            return;
        }
        status.setForeground(Color.GRAY);
        status.setText("Searching…");

        // network request off the Swing thread, so the dialog doesn't freeze
        new SwingWorker<List<String>, Void>() {
            @Override
            protected List<String> doInBackground() throws Exception {
                return api.searchStations(query);
            }

            @Override
            protected void done() {
                if (!query.equals(field.getText().trim())) return;   // outdated: user kept typing
                model.clear();
                try {
                    List<String> found = get();
                    if (found.isEmpty()) {
                        status.setForeground(Color.RED);
                        status.setText("No station found for \"" + query + "\"");
                    } else {
                        found.forEach(model::addElement);
                        list.setSelectedIndex(0);   // Enter picks the best match
                        status.setText(" ");
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    status.setForeground(Color.RED);
                    status.setText("Search failed – check your internet connection");
                }
            }
        }.execute();
    }
}