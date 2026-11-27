import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.net.*;
import java.util.Collections;

// The start screen: logo, name box, Host / Join buttons.
// TOPIC: SWING + EVENT HANDLING + EXCEPTION HANDLING (friendly error messages)
public class Launcher extends JFrame {
    private static final Color BG = new Color(18, 20, 40);
    private static final Color TEAL = new Color(0, 220, 170);
    private static final Color AMBER = new Color(255, 170, 0);

    private final JTextField nameField = new JTextField("Player");
    private final JTextField ipField = new JTextField();
    private final JButton hostButton = new JButton("Host Game");
    private final JButton joinButton = new JButton("Join Game");
    private final JLabel status = new JLabel(" ");

    public Launcher() {
        super("SnakeLink");
        setIconImages(AppIcon.all());

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBackground(BG);
        root.setBorder(BorderFactory.createEmptyBorder(24, 48, 24, 48));

        JLabel logo = new JLabel(new ImageIcon(AppIcon.create(110)));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel title = label("SnakeLink", 34, Font.BOLD, Color.WHITE);
        JLabel subtitle = label("LAN Multiplayer Snake", 15, Font.PLAIN, new Color(170, 175, 200));
        JLabel nameLabel = label("Your name", 13, Font.PLAIN, Color.LIGHT_GRAY);
        JLabel ipLabel = label("Host's IP address (only to join)", 13, Font.PLAIN, Color.LIGHT_GRAY);

        styleField(nameField);
        styleField(ipField);
        styleButton(hostButton, TEAL);
        styleButton(joinButton, AMBER);
        status.setAlignmentX(Component.CENTER_ALIGNMENT);
        status.setForeground(new Color(255, 120, 120));

        // TOPIC: EVENT HANDLING - ActionListener on the buttons
        hostButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onHost();
            }
        });
        joinButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                onJoin();
            }
        });

        root.add(logo);
        root.add(title);
        root.add(subtitle);
        root.add(Box.createVerticalStrut(18));
        root.add(nameLabel);
        root.add(Box.createVerticalStrut(4));
        root.add(nameField);
        root.add(Box.createVerticalStrut(14));
        root.add(hostButton);
        root.add(Box.createVerticalStrut(18));
        root.add(ipLabel);
        root.add(Box.createVerticalStrut(4));
        root.add(ipField);
        root.add(Box.createVerticalStrut(8));
        root.add(joinButton);
        root.add(Box.createVerticalStrut(12));
        root.add(status);

        setContentPane(root);
        getRootPane().setDefaultButton(hostButton);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // ---------- button actions ----------

    private void onHost() {
        String name = validName();
        if (name == null) return;
        GameServer server = null;
        try {
            server = new GameServer();                   // may throw if port 5000 is busy
            new Thread(server).start();                  // server runs on its own thread
            Socket s = GameClient.connect("localhost");  // host also plays as Player 1
            new GameClient(s, name, findLocalIp());
            dispose();
        } catch (IOException e) {
            if (server != null) server.stop();
            fail(friendly(e));
        }
    }

    private void onJoin() {
        String name = validName();
        if (name == null) return;
        final String host = ipField.getText().trim();
        if (host.isEmpty() || !host.matches("[A-Za-z0-9.\\-]+")) {
            fail("Enter the host's IP address, e.g. 192.168.1.5");
            return;
        }
        setBusy(true);
        info("Connecting to " + host + "...");
        // connect on a background thread so the window does not freeze
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final Socket s = GameClient.connect(host);
                    SwingUtilities.invokeLater(() -> openClient(s, name));
                } catch (IOException e) {
                    SwingUtilities.invokeLater(() -> {
                        setBusy(false);
                        fail(friendly(e));
                    });
                }
            }
        }).start();
    }

    private void openClient(Socket s, String name) {
        try {
            new GameClient(s, name, null);
            dispose();
        } catch (IOException e) {
            setBusy(false);
            fail(friendly(e));
        }
    }

    // ---------- input validation + messages ----------

    private String validName() {
        String n = nameField.getText().trim();
        if (n.isEmpty() || n.length() > 12 || !n.matches("[A-Za-z0-9 ]+")) {
            fail("Name must be 1-12 letters or numbers.");
            return null;
        }
        return n;
    }

    private static String friendly(IOException e) {
        if (e instanceof BindException)
            return "Port 5000 is already in use. Close other SnakeLink windows and try again.";
        if (e instanceof UnknownHostException)
            return "Host not found. Check the IP address.";
        if (e instanceof SocketTimeoutException)
            return "Timed out. Is the host running, and on the same Wi-Fi?";
        if (e instanceof ConnectException)
            return "Connection refused. Click 'Host Game' on the other computer first.";
        return "Could not connect: " + e.getMessage();
    }

    private void fail(String msg) {
        status.setForeground(new Color(255, 120, 120));
        status.setText("<html><div style='text-align:center;width:260px'>" + msg + "</div></html>");
        pack();
    }

    private void info(String msg) {
        status.setForeground(new Color(170, 175, 200));
        status.setText("<html><div style='text-align:center;width:260px'>" + msg + "</div></html>");
    }

    private void setBusy(boolean busy) {
        hostButton.setEnabled(!busy);
        joinButton.setEnabled(!busy);
    }

    // The computer's LAN IP address (what the other player must type)
    static String findLocalIp() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) return a.getHostAddress();
                }
            }
        } catch (SocketException ignored) { }
        return "unknown (check Wi-Fi settings)";
    }

    // ---------- small styling helpers ----------

    private static JLabel label(String text, int size, int style, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Arial", style, size));
        l.setForeground(color);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        return l;
    }

    private static void styleField(JTextField f) {
        f.setMaximumSize(new Dimension(240, 32));
        f.setPreferredSize(new Dimension(240, 32));
        f.setHorizontalAlignment(JTextField.CENTER);
        f.setBackground(new Color(35, 38, 70));
        f.setForeground(Color.WHITE);
        f.setCaretColor(Color.WHITE);
        f.setAlignmentX(Component.CENTER_ALIGNMENT);
    }

    private static void styleButton(JButton b, Color color) {
        b.setMaximumSize(new Dimension(240, 38));
        b.setPreferredSize(new Dimension(240, 38));
        b.setBackground(color);
        b.setForeground(new Color(15, 18, 35));
        b.setFont(new Font("Arial", Font.BOLD, 15));
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
    }
}
