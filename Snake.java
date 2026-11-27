import java.awt.Point;
import java.util.LinkedList;

// TOPIC: INHERITANCE (extends GameObject) + INTERFACE (implements Movable)
// TOPIC: COLLECTIONS - the body is a LinkedList<Point>. Move = add new head + remove tail.
public class Snake extends GameObject implements Movable {
    private final LinkedList<Point> body = new LinkedList<>();
    private final int startX, startY;       // data type: int
    private final char startDir;            // data type: char ('U','D','L','R')
    private char direction;                 // direction the player wants
    private char lastMoved;                 // direction it really moved last time
    private boolean grow;                   // data type: boolean
    private int score;

    public Snake(int startX, int startY, char startDir) {
        this.startX = startX;
        this.startY = startY;
        this.startDir = startDir;
        reset();
    }

    @Override
    public void reset() {
        body.clear();
        score = 0;
        grow = false;
        direction = startDir;
        lastMoved = startDir;
        int dx = (startDir == 'R') ? 1 : -1;
        for (int i = 0; i < 3; i++) {                       // LOOPING: for loop
            body.add(new Point(startX - i * dx, startY));   // 3 segments long
        }
    }

    // Player can't turn 180 degrees (e.g. Left while moving Right)
    public void setDirection(char d) {
        if (d == 'U' && lastMoved == 'D') return;
        if (d == 'D' && lastMoved == 'U') return;
        if (d == 'L' && lastMoved == 'R') return;
        if (d == 'R' && lastMoved == 'L') return;
        if ("UDLR".indexOf(d) >= 0) direction = d;
    }

    @Override
    public void move() {
        Point head = body.getFirst();
        int nx = head.x, ny = head.y;
        switch (direction) {
            case 'U': ny--; break;
            case 'D': ny++; break;
            case 'L': nx--; break;
            case 'R': nx++; break;
        }
        body.addFirst(new Point(nx, ny));   // add new head
        if (grow) grow = false;             // ate food -> keep the tail (snake grows)
        else body.removeLast();             // normal move -> remove the tail
        lastMoved = direction;
    }

    public void eat() {
        grow = true;
        score += 10;
    }

    public Point head() {
        return body.getFirst();
    }

    public boolean occupies(Point p) {
        return body.contains(p);
    }

    // Did the head hit its own body? (start from index 1 to skip the head itself)
    public boolean hitsSelf() {
        Point h = body.getFirst();
        for (int i = 1; i < body.size(); i++) {
            if (body.get(i).equals(h)) return true;
        }
        return false;
    }

    public int getScore() {
        return score;
    }

    @Override
    public String serialize() {
        StringBuilder sb = new StringBuilder();
        for (Point p : body) {                              // LOOPING: for-each loop
            if (sb.length() > 0) sb.append(';');
            sb.append(p.x).append(',').append(p.y);
        }
        return sb.toString();
    }
}
