package bloodchain;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.*;
import java.util.Properties;

/** First screen: the MySQL login. */
final class ConnectDialog extends JDialog {
    private static final File SETTINGS = new File(System.getProperty("user.home"), ".bloodchain.properties");

    private final JTextField host, port, user;
    private final JPasswordField password;
    private final JCheckBox remember = new JCheckBox("Remember password on this computer");
    private final JLabel error = Theme.label(" ", Theme.font(12), Theme.RED);
    private boolean connected;

    private ConnectDialog() {
        super((Frame) null, "Connect to MySQL", true);
        Properties p = load();
        host = Theme.style(new JTextField(p.getProperty("host", "localhost"), 20));
        port = Theme.style(new JTextField(p.getProperty("port", "3306"), 6));
        user = Theme.style(new JTextField(p.getProperty("user", "root"), 20));
        password = Theme.style(new JPasswordField(p.getProperty("password", ""), 20));
        remember.setSelected(p.containsKey("password"));
        remember.setOpaque(false);
        remember.setFont(Theme.font(12));

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 5));
        form.setOpaque(false);
        form.add(new MainFrame.Logo() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.smooth(g);
                g2.setColor(Theme.SIDEBAR);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        });
        add(form, "Server", host);
        add(form, "Port", port);
        add(form, "Username", user);
        add(form, "Password (your MySQL password)", password);
        form.add(remember);

        JButton connect = Theme.button("Connect", Theme.Style.PRIMARY);
        connect.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { connect(); }
        });

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(error, BorderLayout.NORTH);
        south.add(connect, BorderLayout.SOUTH);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(Theme.CARD);
        root.setBorder(new EmptyBorder(24, 32, 24, 32));
        root.add(form);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().setDefaultButton(connect);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);
    }

    private void add(JPanel form, String label, JTextField field) {
        form.add(Theme.label(label, Theme.bold(12), Theme.MUTED));
        field.setPreferredSize(new Dimension(300, 38));
        form.add(field);
    }

    private void connect() {
        try {
            boolean ready = Db.connect(host.getText().trim(), port.getText().trim(), user.getText().trim(),
                    new String(password.getPassword()));
            if (!ready) {
                int answer = JOptionPane.showConfirmDialog(this,
                        "The BloodChain database was not found on this server.\nCreate it now from your SQL script?",
                        "Create database", JOptionPane.YES_NO_OPTION);
                if (answer != JOptionPane.YES_OPTION) return;
                Db.createFromScript();
            }
            save();
            connected = true;
            dispose();
        } catch (Exception e) {
            error.setText("<html><body style='width:290px'>" + Db.friendly(e) + "</body></html>");
            pack();
        }
    }

    private static Properties load() {
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(SETTINGS)) {
            p.load(in);
        } catch (IOException ignored) {
            // first run: no saved settings yet
        }
        return p;
    }

    private void save() {
        Properties p = new Properties();
        p.setProperty("host", host.getText().trim());
        p.setProperty("port", port.getText().trim());
        p.setProperty("user", user.getText().trim());
        if (remember.isSelected()) p.setProperty("password", new String(password.getPassword()));
        try (OutputStream out = new FileOutputStream(SETTINGS)) {
            p.store(out, "BloodChain connection");
        } catch (IOException ignored) {
            // the app still works; the login just is not remembered
        }
    }

    static boolean open() {
        ConnectDialog d = new ConnectDialog();
        d.setVisible(true);
        return d.connected;
    }
}
