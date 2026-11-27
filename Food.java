import java.awt.Point;
import java.util.Random;

// TOPIC: INHERITANCE (extends) + ACCESS MODIFIERS (private fields, public methods)
public class Food extends GameObject {
    private Point position;                 // private = only this class can touch it
    private final int gridSize;             // final = value can't change after constructor
    private final Random random = new Random();

    public Food(int gridSize) {
        this.gridSize = gridSize;
        reset();
    }

    @Override
    public void reset() {
        position = new Point(random.nextInt(gridSize), random.nextInt(gridSize));
    }

    // Put food at a random cell that is NOT on any snake (LOOPING: do-while)
    public void respawn(Snake a, Snake b) {
        do {
            reset();
        } while (a.occupies(position) || b.occupies(position));
    }

    public Point getPosition() {            // public getter (encapsulation)
        return position;
    }

    @Override
    public String serialize() {
        return position.x + "," + position.y;
    }
}
