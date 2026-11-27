import java.io.*;

// TOPIC: FILE HANDLING - saves your personal best score in a text file
// (in your home folder: .snakelink/highscore.txt) so it is remembered after closing the game.
public class HighScore {
    private static final File DIR = new File(System.getProperty("user.home"), ".snakelink");
    private static final File FILE = new File(DIR, "highscore.txt");

    public static int load() {
        if (!FILE.exists()) return 0;
        // try-with-resources closes the file automatically
        try (BufferedReader br = new BufferedReader(new FileReader(FILE))) {
            String line = br.readLine();
            return line == null ? 0 : Integer.parseInt(line.trim());
        } catch (IOException | NumberFormatException e) {   // missing/corrupt file -> start from 0
            return 0;
        }
    }

    public static void save(int score) {
        DIR.mkdirs();
        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE))) {
            pw.println(score);
        } catch (IOException e) {
            System.out.println("Could not save high score: " + e.getMessage());
        }
    }
}
