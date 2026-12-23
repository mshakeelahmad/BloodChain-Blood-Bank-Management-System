package bloodchain;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/** The add/edit window. It builds itself from the field list of a table. */
final class FormDialog extends JDialog {
    private static final class Item {
        final Object id; final String text;
        Item(Object id, String text) { this.id = id; this.text = text; }
        @Override public String toString() { return text; }
    }

    private final Entity entity;
    private final Integer id;
    private final Map<String, JComponent> inputs = new LinkedHashMap<String, JComponent>();
    private final JLabel error = Theme.label(" ", Theme.font(13), Theme.RED);
    private boolean saved;

    private FormDialog(Window owner, Entity entity, Integer id) throws Exception {
        super(owner, (id == null ? "Add " : "Edit ") + entity.singular, ModalityType.APPLICATION_MODAL);
        this.entity = entity;
        this.id = id;

        Map<String, Object> current = new HashMap<String, Object>();
        if (id != null) {
            Db.Result r = Db.query("SELECT * FROM " + entity.table + " WHERE " + entity.idColumn + "=?", id);
            if (r.rows.isEmpty()) throw new IllegalStateException("This record no longer exists. Press Refresh.");
            for (int i = 0; i < r.columns.size(); i++) current.put(r.columns.get(i).toLowerCase(), r.rows.get(0)[i]);
        }

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        int slot = 0;
        for (Field f : entity.fields) {
            if (f.type == Field.Type.CHECK && id != null) continue;
            JPanel cell = new JPanel(new BorderLayout(0, 5));
            cell.setOpaque(false);
            JComponent input = input(f, current.get(f.column), id == null);
            inputs.put(f.column, input);
            if (f.type == Field.Type.CHECK) {
                cell.add(input);
                g.gridwidth = 2;
                slot += slot % 2;
            } else {
                cell.add(Theme.label(f.label + (f.required ? " *" : ""), Theme.bold(12), Theme.MUTED), BorderLayout.NORTH);
                JComponent shown = input;
                if (f.type == Field.Type.DATE) {
                    final JTextField t = (JTextField) input;
                    JButton today = Theme.button("Today", Theme.Style.PLAIN);
                    today.addActionListener(new ActionListener() {
                        public void actionPerformed(ActionEvent e) { t.setText(LocalDate.now().toString()); }
                    });
                    JPanel row = new JPanel(new BorderLayout(6, 0));
                    row.setOpaque(false);
                    row.add(t);
                    row.add(today, BorderLayout.EAST);
                    shown = row;
                }
                shown.setPreferredSize(new Dimension(260, 38));
                cell.add(shown);
                g.gridwidth = 1;
            }
            g.gridx = slot % 2;
            g.gridy = slot / 2;
            g.insets = new Insets(0, slot % 2 == 0 ? 0 : 8, 14, slot % 2 == 0 ? 8 : 0);
            grid.add(cell, g);
            slot += g.gridwidth;
        }
        wireDefaults();

        JButton cancel = Theme.button("Cancel", Theme.Style.PLAIN);
        cancel.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { dispose(); }
        });
        JButton ok = Theme.button(id == null ? "Add " + entity.singular : "Save changes", Theme.Style.PRIMARY);
        ok.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { submit(); }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(ok);

        JPanel south = new JPanel(new BorderLayout(0, 10));
        south.setOpaque(false);
        error.setVisible(false);
        south.add(error, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.SOUTH);

        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBackground(Theme.CARD);
        root.setBorder(new EmptyBorder(22, 26, 20, 26));
        root.add(Theme.label(getTitle(), Theme.bold(20), Theme.INK), BorderLayout.NORTH);
        root.add(grid);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);

        getRootPane().setDefaultButton(ok);
        getRootPane().registerKeyboardAction(new ActionListener() {
            public void actionPerformed(ActionEvent e) { dispose(); }
        }, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setResizable(false);
        pack();
        setLocationRelativeTo(owner);
    }

    private JComponent input(Field f, Object value, boolean adding) throws Exception {
        String text = value == null ? "" : value.toString();
        switch (f.type) {
            case CHECK: {
                JCheckBox box = new JCheckBox(f.label, true);
                box.setOpaque(false);
                box.setFont(Theme.font(13));
                box.setForeground(Theme.INK);
                return box;
            }
            case CHOICE: {
                JComboBox<String> c = new JComboBox<String>(f.choices);
                if (!adding && !Arrays.asList(f.choices).contains(text)) c.addItem(text);
                c.setSelectedItem(adding ? f.choices[0] : text);
                return Theme.style(c);
            }
            case REF: {
                JComboBox<Item> c = new JComboBox<Item>();
                c.addItem(new Item(null, "Select..."));
                for (Object[] row : Db.query(f.refSql).rows) {
                    Item item = new Item(row[0], String.valueOf(row[1]));
                    c.addItem(item);
                    if (value != null && ((Number) row[0]).longValue() == ((Number) value).longValue()) c.setSelectedItem(item);
                }
                return Theme.style(c);
            }
            default: {
                if (adding && f.type == Field.Type.DATE && f.required) text = LocalDate.now().toString();
                if (adding && f.column.equals("quantity_ml")) text = "450";
                return Theme.style(new JTextField(text));
            }
        }
    }

    /** On a new request, picking the recipient fills in the blood group they need. */
    private void wireDefaults() {
        if (!entity.table.equals("Request") || id != null) return;
        final JComboBox<?> who = (JComboBox<?>) inputs.get("recipient_id");
        final JComboBox<?> group = (JComboBox<?>) inputs.get("blood_group");
        who.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                Object chosen = ((Item) who.getSelectedItem()).id;
                if (chosen == null) return;
                try {
                    group.setSelectedItem(Db.query("SELECT blood_group_needed FROM Recipient WHERE recipient_id=?", chosen)
                            .rows.get(0)[0]);
                } catch (Exception ex) {
                    showError(ex);
                }
            }
        });
    }

    private Map<String, Object> read() {
        Map<String, Object> out = new HashMap<String, Object>();
        for (Field f : entity.fields) {
            JComponent c = inputs.get(f.column);
            if (c == null) continue;
            Object v = null;
            if (c instanceof JCheckBox) {
                v = ((JCheckBox) c).isSelected();
            } else if (c instanceof JComboBox) {
                Object s = ((JComboBox<?>) c).getSelectedItem();
                v = s instanceof Item ? ((Item) s).id : s;
            } else {
                String s = ((JTextField) c).getText().trim();
                if (!s.isEmpty()) v = parse(f, s);
            }
            if (f.required && (v == null || "".equals(v))) throw new IllegalArgumentException(f.label + " is required.");
            out.put(f.column, v);
        }
        return out;
    }

    private Object parse(Field f, String s) {
        if (f.type == Field.Type.INT) {
            try {
                int n = Integer.parseInt(s);
                if (n >= f.min && n <= f.max) return n;
            } catch (NumberFormatException ignored) {
                // handled by the message below
            }
            throw new IllegalArgumentException(f.label.replaceAll(" \\(.*", "") + " must be a whole number from "
                    + f.min + " to " + f.max + ".");
        }
        if (f.type == Field.Type.DATE) {
            try {
                LocalDate d = LocalDate.parse(s);
                if (d.isAfter(LocalDate.now())) throw new IllegalArgumentException(f.label + " cannot be in the future.");
                return java.sql.Date.valueOf(d);
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException(f.label + " must look like 2026-04-25.");
            }
        }
        if (s.length() > f.maxLength) throw new IllegalArgumentException(f.label + " can be at most " + f.maxLength + " characters.");
        if (f.column.equals("email") && !s.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        if ((f.column.equals("phone") || f.column.equals("contact_no")) && !s.matches("[0-9+\\- ]{6,}")) {
            throw new IllegalArgumentException(f.label + " may contain only digits, spaces, + and -.");
        }
        return s;
    }

    /** Asks before recording a donation from someone who may not be fit to donate yet. */
    private boolean donorOk(Map<String, Object> v) throws Exception {
        if (!entity.table.equals("Donation") || id != null) return true;
        Object[] d = Db.query("SELECT eligibility_status, last_donation_date FROM Donor WHERE donor_id=?", v.get("donor_id")).rows.get(0);
        String why = null;
        if ("Not Eligible".equals(d[0])) why = "This donor is marked Not Eligible.";
        else if (d[1] != null) {
            long days = Math.abs(java.time.temporal.ChronoUnit.DAYS.between(
                    LocalDate.parse((String) d[1]), ((java.sql.Date) v.get("donation_date")).toLocalDate()));
            if (days < 90) why = "This donor's last recorded donation is only " + days + " day(s) from this date.";
        }
        return why == null || JOptionPane.showConfirmDialog(this, why + "\nRecord this donation anyway?",
                "Please check", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private void submit() {
        try {
            Map<String, Object> values = read();
            if (!donorOk(values)) return;
            Repo.save(entity, id, values);
            saved = true;
            dispose();
        } catch (Exception e) {
            showError(e);
        }
    }

    private void showError(Exception e) {
        error.setText("<html><body style='width:420px'>" + Db.friendly(e) + "</body></html>");
        error.setVisible(true);
        pack();
    }

    /** Shows the form; true means something was written to the database. */
    static boolean open(Window owner, Entity entity, Integer id) throws Exception {
        FormDialog d = new FormDialog(owner, entity, id);
        d.setVisible(true);
        return d.saved;
    }
}
