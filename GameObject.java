// TOPIC: ABSTRACT CLASS - cannot create an object of it directly.
// Snake and Food EXTEND it (INHERITANCE) and must give bodies to the abstract methods.
public abstract class GameObject {
    public abstract void reset();        // abstract method: no body here
    public abstract String serialize();  // converts the object to text to send over the network
}
