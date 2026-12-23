package bloodchain;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.ComboPopup;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/** Colours, fonts and the custom-painted components that give the app its look. */
public final class Theme {
    public static final Color BG = new Color(0xF5F6FA);
    public static final Color CARD = Color.WHITE;
    public static final Color INK = new Color(0x1B2033);
    public static final Color MUTED = new Color(0x737A91);
    public static final Color LINE = new Color(0xE6E8F0);
    public static final Color RED = new Color(0xD7263D);
    public static final Color RED_DARK = new Color(0xB51E32);
    public static final Color RED_SOFT = new Color(0xFDECEF);
    public static final Color GREEN = new Color(0x138A5B);
    public static final Color GREEN_SOFT = new Color(0xE3F6ED);
    public static final Color AMBER = new Color(0xA86B00);
    public static final Color AMBER_SOFT = new Color(0xFFF3D6);
    public static final Color BLUE = new Color(0x2F6FEB);
    public static final Color SIDEBAR = new Color(0x171B2C);

    private static final String FAMILY = pickFont();

    private static String pickFont() {
        java.util.List<String> have = java.util.Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String f : new String[]{"Segoe UI", "SF Pro Text", "Helvetica Neue", "Noto Sans"}) {
            if (have.contains(f)) return f;
        }
        return Font.SANS_SERIF;
    }

    public static Font font(int size) { return new Font(FAMILY, Font.PLAIN, size); }
    public static Font bold(int size) { return new Font(FAMILY, Font.BOLD, size); }

    public static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g2;
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    /** A white rounded panel. */
    public static class Card extends JPanel {
        public Card(LayoutManager layout) {
            super(layout);
            setOpaque(false);
            setBorder(new EmptyBorder(18, 20, 18, 20));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setColor(CARD);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.setColor(LINE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.dispose();
        }
    }

    public enum Style { PRIMARY, PLAIN, DANGER, SUCCESS }

    public static JButton button(String text, final Style style) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g);
                boolean hover = getModel().isRollover() && isEnabled();
                Color fill, ink, line = null;
                if (style == Style.PRIMARY) { fill = hover ? RED_DARK : RED; ink = Color.WHITE; }
                else if (style == Style.SUCCESS) { fill = hover ? GREEN.darker() : GREEN; ink = Color.WHITE; }
                else if (style == Style.DANGER) { fill = hover ? RED_SOFT : CARD; ink = RED; line = new Color(0xF3C3CA); }
                else { fill = hover ? BG : CARD; ink = INK; line = LINE; }
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                if (isFocusOwner()) line = BLUE;
                if (line != null) {
                    g2.setColor(line);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                }
                g2.setColor(ink);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        b.setFont(bold(13));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(9, 18, 9, 18));
        return b;
    }

    /** Rounded outline that turns blue while the field has focus. */
    private static final class RoundBorder extends AbstractBorder {
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = smooth(g);
            g2.setColor(c.isFocusOwner() ? BLUE : new Color(0xD5D8E4));
            g2.drawRoundRect(x, y, w - 1, h - 1, 10, 10);
            g2.dispose();
        }
        @Override public Insets getBorderInsets(Component c) { return new Insets(8, 12, 8, 12); }
        @Override public Insets getBorderInsets(Component c, Insets i) { i.set(8, 12, 8, 12); return i; }
    }

    private static void repaintOnFocus(final JComponent c) {
        c.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { c.repaint(); }
            @Override public void focusLost(FocusEvent e) { c.repaint(); }
        });
    }

    public static <T extends JTextField> T style(T field) {
        field.setFont(font(14));
        field.setForeground(INK);
        field.setBackground(CARD);
        field.setCaretColor(INK);
        field.setBorder(new RoundBorder());
        repaintOnFocus(field);
        return field;
    }

    /** A text field with grey hint text while empty. */
    public static JTextField searchField(final String hint) {
        return style(new JTextField(20) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty()) {
                    Graphics2D g2 = smooth(g);
                    g2.setColor(MUTED);
                    g2.setFont(getFont());
                    g2.drawString(hint, getInsets().left, (getHeight() + g2.getFontMetrics().getAscent()) / 2 - 2);
                    g2.dispose();
                }
            }
        });
    }

    public static <T> JComboBox<T> style(final JComboBox<T> combo) {
        combo.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton b = new JButton() {
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = smooth(g);
                        g2.setColor(MUTED);
                        g2.setStroke(new BasicStroke(1.8f));
                        int x = getWidth() / 2, y = getHeight() / 2;
                        g2.drawPolyline(new int[]{x - 4, x, x + 4}, new int[]{y - 2, y + 2, y - 2}, 3);
                        g2.dispose();
                    }
                };
                b.setBorder(BorderFactory.createEmptyBorder());
                b.setContentAreaFilled(false);
                return b;
            }
            @Override public void paintCurrentValueBackground(Graphics g, Rectangle r, boolean focus) {
                g.setColor(CARD);
                g.fillRect(r.x, r.y, r.width, r.height);
            }
            @Override public void paintCurrentValue(Graphics g, Rectangle r, boolean focus) {
                // Never paint the grey focus block; the blue outline already shows focus.
                super.paintCurrentValue(g, r, false);
            }
            @Override protected ComboPopup createPopup() {
                BasicComboPopup p = new BasicComboPopup(comboBox);
                p.setBorder(BorderFactory.createLineBorder(LINE));
                return p;
            }
        });
        combo.setFont(font(14));
        combo.setBackground(CARD);
        combo.setForeground(INK);
        combo.setBorder(new AbstractBorder() {
            @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
                Graphics2D g2 = smooth(g);
                g2.setColor(c.isFocusOwner() ? BLUE : new Color(0xD5D8E4));
                g2.drawRoundRect(x, y, w - 1, h - 1, 10, 10);
                g2.dispose();
            }
            @Override public Insets getBorderInsets(Component c) { return new Insets(4, 8, 4, 4); }
        });
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                    boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setBorder(new EmptyBorder(4, 4, 4, 4));
                setBackground(selected && index >= 0 ? RED_SOFT : CARD);
                setForeground(INK);
                return this;
            }
        });
        repaintOnFocus(combo);
        return combo;
    }

    /** Draws status words as coloured pills and blood groups in red. */
    private static final class CellRenderer extends DefaultTableCellRenderer {
        private Color pillBack, pillInk;
        @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                                 boolean focus, int row, int column) {
            super.getTableCellRendererComponent(t, value, selected, false, row, column);
            String s = value == null ? "" : value.toString();
            pillBack = null;
            if (s.equals("Eligible") || s.equals("Approved")) { pillBack = GREEN_SOFT; pillInk = GREEN; }
            else if (s.equals("Pending")) { pillBack = AMBER_SOFT; pillInk = AMBER; }
            else if (s.equals("Rejected") || s.equals("Not Eligible")) { pillBack = RED_SOFT; pillInk = RED; }
            boolean blood = s.matches("(A|B|AB|O)[+-]");
            setText(pillBack == null ? s : "");
            putClientProperty("pill", s);
            setFont(blood ? bold(13) : font(13));
            setForeground(blood ? RED : INK);
            setBackground(selected ? RED_SOFT : CARD);
            setHorizontalAlignment(LEFT);
            setBorder(new EmptyBorder(0, 10, 0, 10));
            setToolTipText(s.length() > 12 ? s : null);
            return this;
        }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (pillBack == null) return;
            Graphics2D g2 = smooth(g);
            String s = (String) getClientProperty("pill");
            g2.setFont(bold(12));
            FontMetrics fm = g2.getFontMetrics();
            int w = fm.stringWidth(s) + 20, y = (getHeight() - 22) / 2;
            g2.setColor(pillBack);
            g2.fillRoundRect(8, y, w, 22, 22, 22);
            g2.setColor(pillInk);
            g2.drawString(s, 18, y + 11 + fm.getAscent() / 2 - 1);
            g2.dispose();
        }
    }

    public static void style(JTable t) {
        t.setFont(font(13));
        t.setRowHeight(40);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(LINE);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionBackground(RED_SOFT);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setFillsViewportHeight(true);
        t.setBackground(CARD);
        t.setDefaultRenderer(Object.class, new CellRenderer());
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setBackground(BG);
        h.setPreferredSize(new Dimension(10, 38));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(table, v, false, false, r, c);
                setFont(bold(12));
                setForeground(MUTED);
                setBackground(BG);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return this;
            }
        });
    }

    public static JScrollPane scroll(Component view) {
        JScrollPane s = new JScrollPane(view);
        s.setBorder(BorderFactory.createEmptyBorder());
        s.getViewport().setBackground(CARD);
        s.setBackground(CARD);
        for (JScrollBar bar : new JScrollBar[]{s.getVerticalScrollBar(), s.getHorizontalScrollBar()}) {
            bar.setUI(new BasicScrollBarUI() {
                @Override protected void configureScrollBarColors() { thumbColor = new Color(0xCBCFDD); trackColor = CARD; }
                @Override protected JButton createDecreaseButton(int o) { return none(); }
                @Override protected JButton createIncreaseButton(int o) { return none(); }
                private JButton none() {
                    JButton b = new JButton();
                    b.setPreferredSize(new Dimension(0, 0));
                    return b;
                }
                @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
                    Graphics2D g2 = smooth(g);
                    g2.setColor(thumbColor);
                    g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
                    g2.dispose();
                }
            });
            bar.setPreferredSize(new Dimension(10, 10));
            bar.setUnitIncrement(16);
        }
        return s;
    }
}
