package bloodchain;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/** The main window: sidebar on the left, the chosen screen on the right. */
final class MainFrame extends JFrame {
    interface Page {
        String title();
        String subtitle();
        void refresh();
    }

    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final JLabel title = Theme.label(" ", Theme.bold(26), Theme.INK);
    private final JLabel subtitle = Theme.label(" ", Theme.font(13), Theme.MUTED);
    private final List<JToggleButton> nav = new ArrayList<JToggleButton>();

    MainFrame() {
        super("BloodChain - Blood Bank Management");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel side = new JPanel();
        side.setBackground(Theme.SIDEBAR);
        side.setBorder(new EmptyBorder(22, 14, 18, 14));
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setPreferredSize(new Dimension(220, 10));
        side.add(new Logo());
        side.add(Box.createVerticalStrut(28));

        Page[] pages = {new DashboardPage(), new TablePage(Entity.DONOR), new TablePage(Entity.RECIPIENT),
                new TablePage(Entity.BANK), new TablePage(Entity.DONATION), new TablePage(Entity.INVENTORY),
                new TablePage(Entity.REQUEST), new ReportsPage()};
        ButtonGroup group = new ButtonGroup();
        body.setOpaque(false);
        for (final Page p : pages) {
            body.add((Component) p, p.title());
            JToggleButton b = navButton(p.title());
            b.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) { show(p); }
            });
            group.add(b);
            nav.add(b);
            side.add(b);
            side.add(Box.createVerticalStrut(4));
        }
        side.add(Box.createVerticalGlue());
        JLabel status = Theme.label("Connected to MySQL", Theme.font(12), new Color(0x5BD39A));
        status.setBorder(new EmptyBorder(0, 14, 0, 0));
        side.add(status);

        JPanel head = new JPanel(new GridLayout(2, 1));
        head.setOpaque(false);
        head.add(title);
        head.add(subtitle);

        JPanel main = new JPanel(new BorderLayout(0, 18));
        main.setBackground(Theme.BG);
        main.setBorder(new EmptyBorder(22, 26, 22, 26));
        main.add(head, BorderLayout.NORTH);
        main.add(body);

        add(side, BorderLayout.WEST);
        add(main);
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(1080, screen.width), Math.min(660, screen.height)));
        setSize(Math.min(1280, screen.width), Math.min(800, screen.height));
        setLocationRelativeTo(null);
        nav.get(0).setSelected(true);
        show(pages[0]);
    }

    private void show(Page p) {
        title.setText(p.title());
        subtitle.setText(p.subtitle());
        cards.show(body, p.title());
        p.refresh();
    }

    private JToggleButton navButton(final String text) {
        JToggleButton b = new JToggleButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.smooth(g);
                if (isSelected() || getModel().isRollover()) {
                    g2.setColor(isSelected() ? Theme.RED : new Color(0x262B42));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                }
                g2.setColor(isSelected() ? Color.WHITE : new Color(0xB9BED3));
                g2.fillOval(16, getHeight() / 2 - 3, 6, 6);
                g2.setFont(Theme.bold(14));
                g2.drawString(text, 34, getHeight() / 2 + 5);
                g2.dispose();
            }
        };
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        b.setPreferredSize(new Dimension(190, 42));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        return b;
    }

    /** Blood-drop logo and app name. */
    static class Logo extends JComponent {
        Logo() {
            setPreferredSize(new Dimension(190, 44));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = Theme.smooth(g);
            Path2D drop = new Path2D.Double();
            drop.moveTo(24, 4);
            drop.curveTo(29, 13, 37, 20, 37, 28);
            drop.curveTo(37, 45, 11, 45, 11, 28);
            drop.curveTo(11, 20, 19, 13, 24, 4);
            g2.setColor(Theme.RED);
            g2.fill(drop);
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.bold(20));
            g2.drawString("BloodChain", 48, 30);
            g2.dispose();
        }
    }
}
