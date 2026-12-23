package bloodchain;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/** Live summary of the database. */
final class DashboardPage extends JPanel implements MainFrame.Page {
    private final JLabel[] values = new JLabel[4];
    private final JLabel[] notes = new JLabel[4];
    private final Chart chart = new Chart();
    private final DefaultTableModel pending = model("Recipient", "Blood", "Units", "Date");
    private final DefaultTableModel recent = model("Donor", "Blood", "Blood bank", "Date", "ml");

    DashboardPage() {
        super(new BorderLayout(0, 16));
        setOpaque(false);

        String[] names = {"Donors", "Units in stock", "Pending requests", "Donations"};
        Color[] accents = {Theme.BLUE, Theme.RED, Theme.AMBER, Theme.GREEN};
        JPanel stats = new JPanel(new GridLayout(1, 4, 16, 0));
        stats.setOpaque(false);
        for (int i = 0; i < 4; i++) {
            final Color accent = accents[i];
            Theme.Card card = new Theme.Card(new GridLayout(3, 1)) {
                @Override protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = Theme.smooth(g);
                    g2.setColor(accent);
                    g2.fillRoundRect(0, 22, 5, getHeight() - 44, 5, 5);
                    g2.dispose();
                }
            };
            values[i] = Theme.label("0", Theme.bold(32), Theme.INK);
            notes[i] = Theme.label(" ", Theme.font(12), Theme.MUTED);
            card.add(Theme.label(names[i], Theme.bold(13), Theme.MUTED));
            card.add(values[i]);
            card.add(notes[i]);
            stats.add(card);
        }
        stats.setPreferredSize(new Dimension(10, 130));

        Theme.Card chartCard = new Theme.Card(new BorderLayout(0, 8));
        chartCard.add(Theme.label("Stock by blood group (units)", Theme.bold(15), Theme.INK), BorderLayout.NORTH);
        chartCard.add(chart);

        JPanel middle = new JPanel(new GridLayout(1, 2, 16, 0));
        middle.setOpaque(false);
        middle.add(chartCard);
        middle.add(tableCard("Pending requests", pending));

        JPanel lower = new JPanel(new GridLayout(2, 1, 0, 16));
        lower.setOpaque(false);
        lower.add(middle);
        lower.add(tableCard("Recent donations", recent));

        add(stats, BorderLayout.NORTH);
        add(lower);
    }

    private static DefaultTableModel model(String... headers) {
        return new DefaultTableModel(headers, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private Theme.Card tableCard(String title, DefaultTableModel m) {
        JTable t = new JTable(m);
        Theme.style(t);
        t.setRowHeight(32);
        t.setRowSelectionAllowed(false);
        Theme.Card card = new Theme.Card(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(14, 12, 12, 12));
        JLabel l = Theme.label(title, Theme.bold(15), Theme.INK);
        l.setBorder(new EmptyBorder(0, 8, 0, 0));
        card.add(l, BorderLayout.NORTH);
        card.add(Theme.scroll(t));
        return card;
    }

    public String title() { return "Dashboard"; }
    public String subtitle() { return "What is in your BloodChain database right now"; }

    public void refresh() {
        try {
            values[0].setText("" + Db.number("SELECT COUNT(*) FROM Donor"));
            notes[0].setText(Db.number("SELECT COUNT(*) FROM Donor WHERE eligibility_status='Eligible'") + " eligible to donate");
            values[1].setText("" + Db.number("SELECT COALESCE(SUM(units_available),0) FROM BloodInventory"));
            notes[1].setText("across " + Db.number("SELECT COUNT(*) FROM BloodBank") + " blood bank(s)");
            values[2].setText("" + Db.number("SELECT COUNT(*) FROM Request WHERE status='Pending'"));
            notes[2].setText("from " + Db.number("SELECT COUNT(*) FROM Recipient") + " registered recipient(s)");
            values[3].setText("" + Db.number("SELECT COUNT(*) FROM Donation"));
            notes[3].setText(Db.number("SELECT COALESCE(SUM(quantity_ml),0) FROM Donation") + " ml collected");

            Map<String, Integer> data = new LinkedHashMap<String, Integer>();
            for (String g : Entity.GROUPS) data.put(g, 0);
            for (Object[] row : Db.query("SELECT blood_group, SUM(units_available) FROM BloodInventory GROUP BY blood_group").rows) {
                if (row[0] != null && row[1] != null) data.put(row[0].toString(), ((Number) row[1]).intValue());
            }
            chart.data = data;
            chart.repaint();

            fill(pending, "SELECT r.full_name, q.blood_group, q.units_required, q.request_date FROM Request q "
                    + "LEFT JOIN Recipient r ON q.recipient_id=r.recipient_id WHERE q.status='Pending' ORDER BY q.request_date");
            fill(recent, "SELECT d.full_name, d.blood_group, b.bank_name, n.donation_date, n.quantity_ml FROM Donation n "
                    + "JOIN Donor d ON n.donor_id=d.donor_id JOIN BloodBank b ON n.bank_id=b.bank_id "
                    + "ORDER BY n.donation_date DESC, n.donation_id DESC LIMIT 8");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, Db.friendly(e), "BloodChain", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void fill(DefaultTableModel m, String sql) throws Exception {
        m.setRowCount(0);
        for (Object[] row : Db.query(sql).rows) m.addRow(row);
    }

    private static final class Chart extends JComponent {
        Map<String, Integer> data = new LinkedHashMap<String, Integer>();

        @Override protected void paintComponent(Graphics g) {
            if (data.isEmpty()) return;
            Graphics2D g2 = Theme.smooth(g);
            int max = 1;
            for (int v : data.values()) max = Math.max(max, v);
            int slot = getWidth() / data.size(), base = getHeight() - 22, height = base - 22, i = 0;
            for (Map.Entry<String, Integer> e : data.entrySet()) {
                int w = Math.min(34, slot - 8), x = i++ * slot + (slot - w) / 2;
                int h = e.getValue() <= 0 ? 3 : Math.max(6, (int) ((long) height * e.getValue() / max));
                g2.setColor(e.getValue() <= 0 ? Theme.LINE : Theme.RED);
                g2.fillRoundRect(x, base - h, w, h, 8, 8);
                g2.setFont(Theme.bold(12));
                FontMetrics fm = g2.getFontMetrics();
                String v = String.valueOf(e.getValue());
                g2.setColor(Theme.INK);
                g2.drawString(v, x + (w - fm.stringWidth(v)) / 2, base - h - 5);
                g2.setColor(Theme.MUTED);
                g2.drawString(e.getKey(), x + (w - fm.stringWidth(e.getKey())) / 2, base + 17);
            }
            g2.dispose();
        }
    }
}
