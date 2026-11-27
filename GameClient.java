import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.util.ArrayList;

// TOPIC: SWING (JFrame, JPanel, JLabel, JButton) + AWT (Graphics2D, Color, Point, layouts)
// TOPIC: INHERITANCE - GameClient extends JFrame, BoardPanel extends JPanel
// TOPIC: MULTITHREADING - network reading runs on its own thread (implements Runnable)
public class GameClient extends JFrame implements Runnable {
    private static final int CELL = 20;
    private static final int GRID = GameServer.GRID;
    private static final Color BG = new Color(14, 16, 32);
    private static final Color P1 = new Color(0, 220, 170), P1_HEAD = new Color(170, 255, 235);
    private static final Color P2 = new Color(255, 170, 0), P2_HEAD = new Color(255, 225, 150);

    private final Socket socket;
    private final PrintWriter out;
    private final BufferedReader in;
    private final String hostIp;                        // only set for the host (shown while waiting)

    private final JLabel infoLabel = new JLabel("Connecting...", SwingConstants.CENTER);
    private final JLabel timerLabel = new JLabel("Time: --", SwingConstants.CENTER);
    private final JLabel scoreLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel bestLabel = new JLabel("", SwingConstants.CENTER);
    private final JButton restartButton = new JButton("Restart");
    private final BoardPanel board = new BoardPanel();

    // game state (updated only on the Swing thread)
    private int myId = -1, score0, score1, secs, best;
    private boolean gameOver, savedThisRound;
    private volatile boolean connected = true;
    private String winner = "", notice = "", name0 = "Player 1", name1 = "Player 2";
    private Point food;
    private ArrayList<Point> body0 = new ArrayList<>();
    private ArrayList<Point> body1 = new ArrayList<>();

    // Connect with a 4-second timeout so a wrong IP does not hang forever
    public static Socket connect(String host) throws IOException {
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(host, GameServer.PORT), 4000);
        } catch (IOException e) {
            s.close();
            throw e;
        }
        return s;
    }

    public GameClient(Socket socket, String playerName, String hostIp) throws IOException {
        super("SnakeLink - LAN Multiplayer Snake");
        this.socket = socket;
        this.hostIp = hostIp;
        out = new PrintWriter(socket.getOutputStream(), true);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        best = HighScore.load();                        // FILE HANDLING: read saved best score
        buildGui();
        send("NAME|" + playerName);
        new Thread(this).start();                       // start listening to the server
    }

    private void buildGui() {
        setIconImages(AppIcon.all());

        JPanel top = new JPanel(new GridLayout(2, 2));  // layout manager
        top.setBackground(new Color(24, 27, 52));
        for (JLabel l : new JLabel[]{infoLabel, timerLabel, scoreLabel, bestLabel}) {
            l.setForeground(Color.WHITE);
            l.setFont(new Font("Arial", Font.BOLD, 14));
            l.setBorder(BorderFactory.createEmptyBorder(5, 4, 5, 4));
            top.add(l);
        }
        scoreLabel.setText("0 - 0");
        bestLabel.setText("Best: " + best);

        restartButton.setFocusable(false);              // keep keyboard focus on the board
        restartButton.setBackground(P1);
        restartButton.setForeground(new Color(15, 18, 35));
        restartButton.setFont(new Font("Arial", Font.BOLD, 14));
        restartButton.setOpaque(true);
        // TOPIC: EVENT HANDLING - ActionListener for the button click
        restartButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                send("RESTART");
            }
        });

        add(top, BorderLayout.NORTH);
        add(board, BorderLayout.CENTER);
        add(restartButton, BorderLayout.SOUTH);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
        setVisible(true);
        board.requestFocusInWindow();
    }

    private void send(String cmd) {
        out.println(cmd);
    }

    // Runs on the network thread: read one line at a time from the server
    @Override
    public void run() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                handle(line);
            }
        } catch (IOException e) {
            System.out.println("Connection lost: " + e.getMessage());
        } finally {
            connected = false;
            SwingUtilities.invokeLater(() -> {
                infoLabel.setText("Disconnected");
                restartButton.setEnabled(false);
                if (notice.isEmpty()) notice = "Connection to the host was lost.";
                board.repaint();
            });
        }
    }

    private void handle(String line) {
        try {
            String[] p = line.split("\\|", -1);
            if (p[0].equals("ID")) {
                final int id = Integer.parseInt(p[1]);
                SwingUtilities.invokeLater(() -> {
                    myId = id;
                    infoLabel.setText("You: " + (id == 0 ? "Teal snake" : "Amber snake"));
                });
            } else if (p[0].equals("MSG")) {
                final String m = p[1];
                SwingUtilities.invokeLater(() -> {
                    notice = m;
                    board.repaint();
                });
            } else if (p[0].equals("S")) {
                final int t = Integer.parseInt(p[1]);
                final int s0 = Integer.parseInt(p[2]);
                final int s1 = Integer.parseInt(p[3]);
                final boolean over = p[4].equals("1");
                final String win = p[5];
                final Point f = parsePoint(p[6]);
                final ArrayList<Point> b0 = parseBody(p[7]);
                final ArrayList<Point> b1 = parseBody(p[8]);
                final String n0 = p[9];
                final String n1 = p[10];
                // Swing is not thread-safe: update the screen on the Swing (event dispatch) thread
                SwingUtilities.invokeLater(() -> {
                    secs = t; score0 = s0; score1 = s1;
                    gameOver = over; winner = win;
                    food = f; body0 = b0; body1 = b1;
                    name0 = n0; name1 = n1;
                    scoreLabel.setText(name0 + ": " + score0 + "   " + name1 + ": " + score1);
                    timerLabel.setText("Time: " + secs + "s");
                    if (gameOver && !savedThisRound) {
                        savedThisRound = true;
                        int mine = (myId == 0) ? score0 : score1;
                        if (mine > best) {                  // new personal best -> save to file
                            best = mine;
                            HighScore.save(best);
                            bestLabel.setText("Best: " + best);
                        }
                    }
                    if (!gameOver) savedThisRound = false;
                    board.repaint();
                });
            }
        } catch (RuntimeException e) {                  // bad/corrupt message: ignore it, don't crash
            System.out.println("Ignored bad message: " + line);
        }
    }

    private Point parsePoint(String s) {
        String[] xy = s.split(",");
        return new Point(Integer.parseInt(xy[0]), Integer.parseInt(xy[1]));
    }

    private ArrayList<Point> parseBody(String s) {
        ArrayList<Point> list = new ArrayList<>();
        if (s.isEmpty()) return list;
        for (String part : s.split(";")) {              // LOOPING: for-each
            list.add(parsePoint(part));
        }
        return list;
    }

    // TOPIC: SWING drawing - paintComponent(Graphics) draws the whole game board
    private class BoardPanel extends JPanel {
        BoardPanel() {
            setPreferredSize(new Dimension(GRID * CELL, GRID * CELL));
            setBackground(BG);
            setFocusable(true);
            // TOPIC: EVENT HANDLING - KeyListener (KeyAdapter) for arrow keys / WASD
            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_UP:    case KeyEvent.VK_W: send("U"); break;
                        case KeyEvent.VK_DOWN:  case KeyEvent.VK_S: send("D"); break;
                        case KeyEvent.VK_LEFT:  case KeyEvent.VK_A: send("L"); break;
                        case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: send("R"); break;
                    }
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            g2.setColor(new Color(255, 255, 255, 14));          // faint grid
            for (int i = 0; i <= GRID; i++) {
                g2.drawLine(i * CELL, 0, i * CELL, GRID * CELL);
                g2.drawLine(0, i * CELL, GRID * CELL, i * CELL);
            }

            if (food == null) {                                  // second player has not joined yet
                drawCentered(g2, "Waiting for opponent...", 26, Font.BOLD, Color.WHITE, 280);
                if (hostIp != null) {
                    drawCentered(g2, "Your friend joins with IP: " + hostIp, 18, Font.PLAIN, P1, 325);
                    drawCentered(g2, "(same Wi-Fi / network, port " + GameServer.PORT + ")", 14, Font.PLAIN,
                            Color.LIGHT_GRAY, 350);
                }
                return;
            }

            g2.setColor(new Color(255, 70, 90));                 // food
            g2.fillOval(food.x * CELL + 3, food.y * CELL + 3, CELL - 6, CELL - 6);

            drawSnake(g2, body0, P1, P1_HEAD);
            drawSnake(g2, body1, P2, P2_HEAD);

            if (gameOver || !connected) {
                String msg;
                if (!connected) msg = "DISCONNECTED";
                else if (winner.equals("D")) msg = "DRAW!";
                else msg = winner.equals(String.valueOf(myId)) ? "YOU WIN!" : "YOU LOSE!";
                g2.setColor(new Color(0, 0, 0, 170));
                g2.fillRect(0, 210, getWidth(), 180);
                drawCentered(g2, msg, 44, Font.BOLD, Color.WHITE, 285);
                String sub = notice.isEmpty() ? "Press Restart to play again" : notice;
                drawCentered(g2, sub, 18, Font.PLAIN, Color.LIGHT_GRAY, 335);
            }
        }

        private void drawCentered(Graphics2D g2, String text, int size, int style, Color c, int y) {
            g2.setFont(new Font("Arial", style, size));
            g2.setColor(c);
            int x = (getWidth() - g2.getFontMetrics().stringWidth(text)) / 2;
            g2.drawString(text, x, y);
        }

        private void drawSnake(Graphics2D g2, ArrayList<Point> body, Color c, Color headColor) {
            for (int i = 0; i < body.size(); i++) {
                Point p = body.get(i);
                g2.setColor(i == 0 ? headColor : c);             // head is lighter
                g2.fillRoundRect(p.x * CELL + 1, p.y * CELL + 1, CELL - 2, CELL - 2, 8, 8);
            }
        }
    }
}
