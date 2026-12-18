public class Geschaeft {

    Bestellung aktuelBestellung;
    Queue<Bestellung> alleBestellungen;
    List<Obst> lager;
    Stack<Bestellung> abgefertigeteBestellungen;

    public Geschaeft() {
        this.aktuelBestellung = null;
        this.alleBestellungen = new Queue<Bestellung>();
        this.lager = new List<Obst>();
        this.abgefertigeteBestellungen = new Stack<Bestellung>();
    }

    public void fuegeObstInsLager(Obst o) {
        this.lager.append(o);
    }

    public void fuegeBestellungHinzu(Bestellung b) {
        this.alleBestellungen.enqueue(b);
    }

    public void bearbeiteBestellung() {
        if (aktuelBestellung == null && !alleBestellungen.isEmpty()) {
            aktuelBestellung = alleBestellungen.front();
            alleBestellungen.dequeue();
        } else if (aktuelBestellung == null && alleBestellungen.isEmpty()) {
            System.out.println("Keine Bestellung mehr übrig");
            return;
        }

        int versuche = 0;
        while (aktuelBestellung.get_gefordert() != null && !aktuelBestellung.get_fertig() && versuche < 40) {
            Obst gewolltes = aktuelBestellung.get_gefordert();
            lager.toFirst();
            while (lager.hasAccess()) {
                Obst aktuellesLagerObst = lager.getContent();
                boolean passt = gewolltes.getClass() == aktuellesLagerObst.getClass();
                if (passt && gewolltes instanceof Apfel && aktuellesLagerObst instanceof Apfel) {
                    passt = ((Apfel) gewolltes).istRot() == ((Apfel) aktuellesLagerObst).istRot();
                }
                if (passt) {
                    lager.remove();
                    aktuelBestellung.fuege_inhalt_hinzu(aktuellesLagerObst);
                    aktuelBestellung.entferne_geforderste();
                    break;
                } else {
                    lager.next();
                }
            }
            versuche++;
        }
        aktuelBestellung.set_fertig();
        abgefertigeteBestellungen.push(aktuelBestellung);
        aktuelBestellung = null;
    }

    public static void main(String[] args) {
        Geschaeft geschaeft = new Geschaeft();
        geschaeft.fuegeObstInsLager(new Apfel(0, false));
        geschaeft.fuegeObstInsLager(new Apfel(2, true));
        Queue<Obst> bestellungs_inhalt = new Queue<Obst>();
        bestellungs_inhalt.enqueue(new Apfel(0, true));
        Bestellung b = new Bestellung(bestellungs_inhalt);
        geschaeft.fuegeBestellungHinzu(b);
        geschaeft.bearbeiteBestellung();
    }
}
