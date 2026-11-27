import java.awt.Point;
import java.io.*;
import java.net.*;

// TOPIC: MULTITHREADING - this class is a Runnable (game loop thread).
//        ClientHandler extends Thread (one listener thread per player).
// TOPIC: EXCEPTION HANDLING - try/catch/finally around all network code.
// TOPIC: STATIC & FINAL - constants below.
public class GameServer implements Runnable {
    public static final int PORT = 5001;            // static final = constant
    public static final int GRID = 30;
    private static final int GAME_SECONDS = 60;
    private static final int TICK_MS = 120;         // game speed

    private final ServerSocket serverSocket;
    private final Snake[] snakes = new Snake[2];
    private final PrintWriter[] outs = new PrintWriter[2];
    private final boolean[] connected = new boolean[2];
    private final String[] names = {"Player 1", "Player 2"};
    private final Food food = new Food(GRID);
    private boolean gameOver = false;
    private String winner = "";                     // "0", "1" or "D" (draw)
    private long endTime;
    private int finalSeconds;

    // 'throws IOException' passes the problem (e.g. port already in use) to the caller
    public GameServer() throws IOException {
        serverSocket = new ServerSocket(PORT);
        snakes[0] = new Snake(5, 15, 'R');
        snakes[1] = new Snake(24, 15, 'L');
    }

    public void stop() {
        try {
            serverSocket.close();
        } catch (IOException ignored) { }
    }

    @Override
    public void run() {                             // runs on the game-loop thread
        try {
            for (int i = 0; i < 2; i++) {           // wait for both players
                Socket s = serverSocket.accept();
                PrintWriter w = new PrintWriter(s.getOutputStream(), true);
                synchronized (this) {
                    outs[i] = w;
                    connected[i] = true;
                }
                w.println("ID|" + i);
                new ClientHandler(s, i).start();    // start() creates a new thread
            }
            serverSocket.close();                   // no 3rd player; frees the port
            synchronized (this) { newRound(); }

            boolean someoneConnected = true;
            while (someoneConnected) {              // GAME LOOP
                Thread.sleep(TICK_MS);
                synchronized (this) {               // only one thread changes data at a time
                    if (!gameOver) update();
                    broadcast();
                    someoneConnected = connected[0] || connected[1];
                }
            }
        } catch (IOException | InterruptedException e) {
            System.out.println("Server stopped: " + e.getMessage());
        }
    }

    private void newRound() {
        snakes[0].reset();
        snakes[1].reset();
        food.respawn(snakes[0], snakes[1]);
        gameOver = false;
        winner = "";
        endTime = System.currentTimeMillis() + GAME_SECONDS * 1000L;
    }

    private void update() {
        for (Snake s : snakes) s.move();            // real-time movement

        for (Snake s : snakes) {                    // food
            if (s.head().equals(food.getPosition())) {
                s.eat();
                food.respawn(snakes[0], snakes[1]);
            }
        }

        boolean dead0 = isDead(0);                  // collision detection
        boolean dead1 = isDead(1);
        if (dead0 || dead1) {
            endGame(dead0 && dead1 ? "D" : (dead0 ? "1" : "0"));
        } else if (secondsLeft() <= 0) {            // game timer finished
            int a = snakes[0].getScore(), b = snakes[1].getScore();
            endGame(a == b ? "D" : (a > b ? "0" : "1"));
        }
    }

    private boolean isDead(int i) {
        Snake me = snakes[i], other = snakes[1 - i];
        Point h = me.head();
        boolean hitWall = h.x < 0 || h.y < 0 || h.x >= GRID || h.y >= GRID;
        return hitWall || me.hitsSelf() || other.occupies(h);
    }

    private void endGame(String w) {
        finalSeconds = secondsLeft();
        gameOver = true;
        winner = w;
    }

    private int secondsLeft() {
        long ms = endTime - System.currentTimeMillis();
        return (int) Math.max(0, Math.ceil(ms / 1000.0));
    }

    // Send the whole game state to both players as one line of text
    private void broadcast() {
        int secs = gameOver ? finalSeconds : secondsLeft();
        String msg = "S|" + secs
                + "|" + snakes[0].getScore()
                + "|" + snakes[1].getScore()
                + "|" + (gameOver ? 1 : 0)
                + "|" + winner
                + "|" + food.serialize()
                + "|" + snakes[0].serialize()
                + "|" + snakes[1].serialize()
                + "|" + names[0]
                + "|" + names[1];
        for (PrintWriter o : outs) {
            if (o != null) o.println(msg);
        }
    }

    // Keep only letters/numbers/spaces, max 12 chars (INPUT VALIDATION on the server too)
    private static String clean(String raw) {
        String s = raw.replaceAll("[^A-Za-z0-9 ]", "").trim();
        if (s.length() > 12) s = s.substring(0, 12).trim();
        return s;
    }

    private synchronized void handleInput(int id, String cmd) {
        if (cmd.startsWith("NAME|")) {
            String n = clean(cmd.substring(5));
            if (!n.isEmpty()) names[id] = n;
            if (names[0].equalsIgnoreCase(names[1])) names[1] = names[1] + " 2";
        } else if (cmd.equals("RESTART")) {
            if (gameOver && connected[0] && connected[1]) newRound();   // only after the game ended
        } else if (!gameOver && cmd.length() == 1) {
            snakes[id].setDirection(cmd.charAt(0));                     // U, D, L, R
        }                                                               // anything else is ignored
    }

    private synchronized void playerLeft(int id) {
        connected[id] = false;
        int other = 1 - id;
        if (!gameOver && connected[other]) endGame(String.valueOf(other));   // the other player wins
        if (outs[other] != null && connected[other]) outs[other].println("MSG|Opponent left the game.");
    }

    // TOPIC: MULTITHREADING - extends Thread. One of these per connected player.
    private class ClientHandler extends Thread {
        private final Socket socket;
        private final int id;

        ClientHandler(Socket socket, int id) {
            this.socket = socket;
            this.id = id;
        }

        @Override
        public void run() {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                String line;
                while ((line = in.readLine()) != null) {
                    handleInput(id, line.trim());
                }
            } catch (IOException e) {
                System.out.println("Player " + (id + 1) + " connection error");
            } finally {                             // finally ALWAYS runs
                playerLeft(id);
                try { socket.close(); } catch (IOException ignored) { }
            }
        }
    }
}
