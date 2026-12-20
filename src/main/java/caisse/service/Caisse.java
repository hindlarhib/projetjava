package caisse.service;

import java.math.*;
import static java.math.BigDecimal.ZERO;

public final class Caisse {
    public enum Operation { RECETTE, AJOUT, RETRAIT }
    public final int id;
    public final BigDecimal solde, recettes, avance;

    public Caisse(int id, BigDecimal solde, BigDecimal recettes, BigDecimal avance) {
        this.id = id;
        this.solde = solde;
        this.recettes = recettes;
        this.avance = avance;
    }

    public BigDecimal part(BigDecimal taux) {
        if (taux.signum()<0 || taux.compareTo(new BigDecimal("100"))>0)
            throw new IllegalArgumentException("Taux attendu entre 0 et 100 %.");
        return recettes.multiply(taux).movePointLeft(2).setScale(2,RoundingMode.HALF_UP);
    }

    public BigDecimal net(BigDecimal taux) {
        return recettes.subtract(part(taux)).subtract(avance);
    }

    public Caisse appliquer(Operation op, BigDecimal montant) {
        if (montant.signum()<=0 || montant.scale()>2 || montant.precision()-montant.scale()>12)
            throw new IllegalArgumentException("Montant positif requis, avec deux décimales maximum.");
        boolean ajout = op == Operation.AJOUT;
        if (ajout && solde.compareTo(montant)<0)
            throw new IllegalArgumentException("Solde insuffisant pour cette avance.");
        if (op == Operation.RETRAIT && avance.compareTo(montant)<0)
            throw new IllegalArgumentException("Le retrait dépasse l’avance du jour.");
        BigDecimal delta = ajout ? montant.negate() : montant;
        return new Caisse(id, solde.add(delta),
            recettes.add(op == Operation.RECETTE ? montant : ZERO),
            avance.subtract(op == Operation.RECETTE ? ZERO : delta));
    }
}
