public class Bestellung {
    private static int nextId = 1;
    private int id;
    private boolean fertig;
    private Stack<Obst> inhalt;
    private Queue<Obst> gefordert;

    public Bestellung(Queue<Obst> gefordert) {
        this.id = nextId++;
        this.fertig = false;
        this.inhalt = new Stack<Obst>();
        this.gefordert = gefordert;
    }

    public int getId() {
        return this.id;
    }

    public Stack<Obst> get_inhalt_stack() {
        return this.inhalt;
    }

    public Queue<Obst> get_gefordert_queue() {
        return this.gefordert;
    }

    public void fuege_inhalt_hinzu(Obst o) {
        this.inhalt.push(o);
    }

    public Obst get_gefordert() {
        return this.gefordert.front();
    }

    public void entferne_geforderste() {
        this.gefordert.dequeue();
    }

    public boolean get_fertig() {
        return this.fertig;
    }

    public void set_fertig() {
        this.fertig = true;
    }

}