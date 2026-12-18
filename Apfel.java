public class Apfel extends Obst {
    boolean rot;

    public Apfel(int alter, boolean rot) {
        super(alter);
        this.rot = rot;
    }

    public boolean istRot() {
        return this.rot;
    }
}
