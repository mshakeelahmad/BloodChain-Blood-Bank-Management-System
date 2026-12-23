package bloodchain;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/** The SELECT queries from the project's SQL script, run live and shown with their SQL. */
final class ReportsPage extends JPanel implements MainFrame.Page {
    private static final String[][] REPORTS = {
            {"All donors", "SELECT *\nFROM Donor;"},
            {"Eligible donors", "SELECT *\nFROM Donor\nWHERE eligibility_status='Eligible';"},
            {"A+ donors", "SELECT *\nFROM Donor\nWHERE blood_group='A+';"},
            {"Total donations", "SELECT COUNT(*) AS Total_Donations\nFROM Donation;"},
            {"Blood inventory", "SELECT *\nFROM BloodInventory;"},
            {"Stock above 20 units", "SELECT *\nFROM BloodInventory\nWHERE units_available > 20;"},
            {"Who donated where", "SELECT Donor.full_name, BloodBank.bank_name\nFROM Donation\n"
                    + "JOIN Donor ON Donation.donor_id = Donor.donor_id\n"
                    + "JOIN BloodBank ON Donation.bank_id = BloodBank.bank_id;"},
            {"Pending requests", "SELECT *\nFROM Request\nWHERE status='Pending';"},
            {"Recipients and requests", "SELECT Recipient.full_name, Request.blood_group\nFROM Recipient\n"
                    + "JOIN Request ON Recipient.recipient_id = Request.recipient_id;"},
            {"Units per blood group", "SELECT blood_group, SUM(units_available) AS Total_Units\nFROM BloodInventory\n"
                    + "GROUP BY blood_group;"}
    };

    private final JList<String> list;
    private final JTextArea sql = new JTextArea(5, 40);
    private final DefaultTableModel model = new DefaultTableModel() {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    ReportsPage() {
        super(new BorderLayout(16, 0));
        setOpaque(false);
        String[] names = new String[REPORTS.length];
        for (int i = 0; i < names.length; i++) names[i] = REPORTS[i][0];
        list = new JList<String>(names);
        list.setFont(Theme.font(14));
        list.setFixedCellHeight(40);
        list.setSelectionBackground(Theme.RED_SOFT);
        list.setSelectionForeground(Theme.RED);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                super.getListCellRendererComponent(l, v, i, s, false);
                setBorder(new EmptyBorder(0, 12, 0, 12));
                return this;
            }
        });
        list.addListSelectionListener(new ListSelectionListener() {
            public void valueChanged(ListSelectionEvent e) { if (!e.getValueIsAdjusting()) refresh(); }
        });

        Theme.Card menu = new Theme.Card(new BorderLayout());
        menu.setBorder(new EmptyBorder(10, 8, 10, 8));
        menu.add(Theme.scroll(list));
        menu.setPreferredSize(new Dimension(230, 10));

        sql.setEditable(false);
        sql.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        sql.setBackground(Theme.SIDEBAR);
        sql.setForeground(new Color(0xE7E9F5));
        sql.setBorder(new EmptyBorder(12, 16, 12, 16));

        JTable table = new JTable(model);
        Theme.style(table);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        Theme.Card result = new Theme.Card(new BorderLayout());
        result.setBorder(new EmptyBorder(8, 8, 8, 8));
        result.add(Theme.scroll(table));

        JPanel right = new JPanel(new BorderLayout(0, 16));
        right.setOpaque(false);
        right.add(sql, BorderLayout.NORTH);
        right.add(result);

        add(menu, BorderLayout.WEST);
        add(right);
        this.table = table;
    }

    private final JTable table;

    public String title() { return "Reports"; }
    public String subtitle() { return "Your project queries, run against live data"; }

    public void refresh() {
        if (list.getSelectedIndex() < 0) { list.setSelectedIndex(0); return; }
        String query = REPORTS[list.getSelectedIndex()][1];
        sql.setText(query);
        try {
            Db.Result r = Db.query(query.replace(";", ""));
            model.setDataVector(r.rows.toArray(new Object[0][]), r.columns.toArray());
            for (int c = 0; c < table.getColumnCount(); c++) {
                FontMetrics fm = table.getFontMetrics(Theme.bold(13));
                int w = fm.stringWidth(table.getColumnName(c)) + 26;
                for (int row = 0; row < table.getRowCount(); row++) {
                    w = Math.max(w, fm.stringWidth(String.valueOf(table.getValueAt(row, c))) + 30);
                }
                table.getColumnModel().getColumn(c).setPreferredWidth(Math.min(Math.max(w, 80), 260));
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, Db.friendly(e), "BloodChain", JOptionPane.ERROR_MESSAGE);
        }
    }
}
