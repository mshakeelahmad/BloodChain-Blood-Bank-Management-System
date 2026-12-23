package bloodchain;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** A screen for one table: list, search, filter, add, edit and delete. */
final class TablePage extends JPanel implements MainFrame.Page {
    private final Entity entity;
    private final DefaultTableModel model;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTextField search = Theme.searchField("Search...");
    private JComboBox<String> filter;
    /** Width the columns want, in pixels. */
    private int needed;
    private final JLabel count = Theme.label(" ", Theme.font(12), Theme.MUTED);

    TablePage(Entity entity) {
        super(new BorderLayout(0, 16));
        this.entity = entity;
        setOpaque(false);

        model = new DefaultTableModel(entity.headers, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
            @Override public Class<?> getColumnClass(int c) { return Object.class; }
        };
        table = new JTable(model);
        Theme.style(table);
        sorter = new TableRowSorter<DefaultTableModel>(model);
        for (int i = 0; i < entity.headers.length; i++) {
            sorter.setComparator(i, new java.util.Comparator<Object>() {
                public int compare(Object a, Object b) {
                    if (a instanceof Number && b instanceof Number) {
                        return Long.compare(((Number) a).longValue(), ((Number) b).longValue());
                    }
                    return String.valueOf(a).compareToIgnoreCase(String.valueOf(b));
                }
            });
        }
        table.setRowSorter(sorter);
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.rowAtPoint(e.getPoint()) >= 0) edit();
            }
        });
        table.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "remove");
        table.getActionMap().put("remove", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { remove(); }
        });

        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilter(); }
            public void removeUpdate(DocumentEvent e) { applyFilter(); }
            public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        search.setPreferredSize(new Dimension(230, 38));
        left.add(search);
        if (entity.filterColumn >= 0) {
            filter = new JComboBox<String>();
            filter.addItem("All");
            for (String v : entity.filterValues) filter.addItem(v);
            Theme.style(filter);
            filter.setPreferredSize(new Dimension(120, 38));
            filter.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) { applyFilter(); }
            });
            left.add(Box.createHorizontalStrut(8));
            left.add(filter);
        }

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        if (entity.table.equals("Request")) {
            right.add(button("Approve", Theme.Style.SUCCESS, new Runnable() { public void run() { decide(true); } }));
            right.add(button("Reject", Theme.Style.DANGER, new Runnable() { public void run() { decide(false); } }));
        }
        right.add(button("Refresh", Theme.Style.PLAIN, new Runnable() { public void run() { refresh(); } }));
        right.add(button("Edit", Theme.Style.PLAIN, new Runnable() { public void run() { edit(); } }));
        right.add(button("Delete", Theme.Style.DANGER, new Runnable() { public void run() { remove(); } }));
        right.add(button("+ Add", Theme.Style.PRIMARY, new Runnable() { public void run() { add(); } }));

        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);

        Theme.Card card = new Theme.Card(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(8, 8, 10, 8));
        JScrollPane scroll = Theme.scroll(table);
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { fitMode(); }
        });
        card.add(scroll);
        count.setBorder(new EmptyBorder(0, 10, 0, 0));
        card.add(count, BorderLayout.SOUTH);

        add(bar, BorderLayout.NORTH);
        add(card);
    }

    private JButton button(String text, Theme.Style style, final Runnable action) {
        JButton b = Theme.button(text, style);
        b.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { action.run(); }
        });
        return b;
    }

    public String title() { return entity.title; }
    public String subtitle() { return entity.subtitle; }

    public void refresh() {
        try {
            Integer keep = selectedId();
            Db.Result r = Db.query(entity.listSql);
            model.setRowCount(0);
            for (Object[] row : r.rows) model.addRow(row);
            applyFilter();
            fitColumns();
            for (int i = 0; keep != null && i < table.getRowCount(); i++) {
                if (((Number) table.getValueAt(i, 0)).intValue() == keep) table.setRowSelectionInterval(i, i);
            }
        } catch (Exception e) {
            fail(e);
        }
    }

    /** Sizes columns to their contents; scrolls sideways if the window is too narrow. */
    private void fitColumns() {
        int total = 0;
        for (int c = 0; c < table.getColumnCount(); c++) {
            FontMetrics fm = table.getFontMetrics(Theme.bold(13));
            int w = fm.stringWidth(entity.headers[c]) + 20;
            for (int r = 0; r < table.getRowCount(); r++) {
                Object v = table.getValueAt(r, c);
                if (v != null) w = Math.max(w, fm.stringWidth(v.toString()) + 22);
            }
            w = c == 0 ? 44 : Math.min(Math.max(w, 60), 260);
            table.getColumnModel().getColumn(c).setPreferredWidth(w);
            total += w;
        }
        needed = total;
        fitMode();
    }

    private void fitMode() {
        Component parent = table.getParent();
        table.setAutoResizeMode(parent != null && parent.getWidth() > 0 && parent.getWidth() < needed
                ? JTable.AUTO_RESIZE_OFF : JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.revalidate();
    }

    private void applyFilter() {
        List<RowFilter<Object, Object>> all = new ArrayList<RowFilter<Object, Object>>();
        String text = search.getText().trim();
        if (!text.isEmpty()) all.add(RowFilter.<Object, Object>regexFilter("(?i)" + Pattern.quote(text)));
        if (filter != null && filter.getSelectedIndex() > 0) {
            all.add(RowFilter.<Object, Object>regexFilter("^" + Pattern.quote((String) filter.getSelectedItem()) + "$",
                    entity.filterColumn));
        }
        sorter.setRowFilter(all.isEmpty() ? null : RowFilter.andFilter(all));
        count.setText(table.getRowCount() + " of " + model.getRowCount() + " records  \u00B7  double-click a row to edit");
    }

    private Integer selectedId() {
        int row = table.getSelectedRow();
        return row < 0 ? null : ((Number) table.getValueAt(row, 0)).intValue();
    }

    private Integer needSelection() {
        Integer id = selectedId();
        if (id == null) info("Click a row in the table first.");
        return id;
    }

    private void info(String message) {
        JOptionPane.showMessageDialog(this, message, "BloodChain", JOptionPane.INFORMATION_MESSAGE);
    }

    private void fail(Exception e) {
        JOptionPane.showMessageDialog(this, Db.friendly(e), "BloodChain", JOptionPane.ERROR_MESSAGE);
    }

    private void add() { form(null); }

    private void edit() {
        Integer id = needSelection();
        if (id == null) return;
        if (entity.table.equals("Request") && !"Pending".equals(table.getValueAt(table.getSelectedRow(), 6))) {
            info("Only Pending requests can be edited.");
            return;
        }
        form(id);
    }

    private void form(Integer id) {
        try {
            if (FormDialog.open(SwingUtilities.getWindowAncestor(this), entity, id)) refresh();
        } catch (Exception e) {
            fail(e);
        }
    }

    private void remove() {
        Integer id = needSelection();
        if (id == null) return;
        try {
            String message = "Delete " + entity.singular.toLowerCase() + " #" + id + " permanently?";
            if (entity == Entity.DONOR) {
                message += also(id, "Donation", "donor_id", "donation");
            } else if (entity == Entity.RECIPIENT) {
                message += also(id, "Request", "recipient_id", "request");
            } else if (entity == Entity.BANK) {
                message += also(id, "Donation", "bank_id", "donation") + also(id, "BloodInventory", "bank_id", "stock row")
                        + also(id, "Request", "bank_id", "request");
            } else if (entity == Entity.DONATION || entity == Entity.REQUEST) {
                message += "\nStock levels stay as they are; correct them on the Inventory page if needed.";
            }
            if (JOptionPane.showConfirmDialog(this, message, "Confirm delete", JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
            Repo.delete(entity, id);
            refresh();
        } catch (Exception e) {
            fail(e);
        }
    }

    private String also(int id, String table, String column, String noun) throws Exception {
        long n = Db.number("SELECT COUNT(*) FROM " + table + " WHERE " + column + "=?", id);
        return n == 0 ? "" : "\nThis also deletes " + n + " linked " + noun + "(s).";
    }

    private void decide(boolean approve) {
        Integer id = needSelection();
        if (id == null) return;
        try {
            String question = approve ? "Approve request #" + id + " and take the units out of stock?"
                    : "Reject request #" + id + "?";
            if (JOptionPane.showConfirmDialog(this, question, "Confirm", JOptionPane.YES_NO_OPTION)
                    != JOptionPane.YES_OPTION) return;
            if (approve) Repo.approve(id); else Repo.reject(id);
            refresh();
        } catch (Exception e) {
            fail(e);
        }
    }
}
