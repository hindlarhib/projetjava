package caisse.service;

import java.math.BigDecimal;

import caisse.dao.CaisseDAO;

import static caisse.service.Caisse.Operation.*;

public class TestM4 {
    static void verifier(boolean ok) { if(!ok) throw new AssertionError(); }
    public static void main(String[] args) throws Exception {
        CaisseDAO dao=new CaisseDAO(true);
        verifier(dao.consulter(null).size()==2);
        verifier(dao.consulter(1).size()==1);
        BigDecimal taux=new BigDecimal("30");
        Caisse c=dao.consulter(1).get(0);
        verifier(c.net(taux).intValueExact()==600);
        dao.enregistrer(1,RECETTE,new BigDecimal("100"));
        dao.enregistrer(1,AJOUT,new BigDecimal("50"));
        dao.enregistrer(1,RETRAIT,new BigDecimal("20"));
        c=dao.consulter(1).get(0);
        verifier(c.solde.intValueExact()==970 && c.net(taux).intValueExact()==640);
        verifier(dao.consulter(2).get(0).solde.intValueExact()==650);
        try { dao.enregistrer(1,RETRAIT,new BigDecimal("131")); throw new AssertionError(); }
        catch(IllegalArgumentException attendu) {}
        try { dao.enregistrer(1,AJOUT,new BigDecimal("971")); throw new AssertionError(); }
        catch(IllegalArgumentException attendu) {}
        System.out.println("OK : consultation, calcul, mouvements, isolation et limites");
    }
}
