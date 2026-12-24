package caisse.dao;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;
import caisse.service.Caisse;
import caisse.service.Caisse.Operation;

public class CaisseDAO {
    private final Map<Integer,Caisse> demo = new TreeMap<>();
    private final boolean simulation;
    public CaisseDAO(boolean simulation) {
        this.simulation = simulation;
        if (simulation) {
            demo.put(1,new Caisse(1,new BigDecimal("900"),new BigDecimal("1000"),new BigDecimal("100")));
            demo.put(2,new Caisse(2,new BigDecimal("650"),new BigDecimal("650"),BigDecimal.ZERO));
        }
    }

    private Connection ouvrir() throws SQLException {
        String url = System.getenv().getOrDefault("M4_URL","jdbc:mysql://127.0.0.1:3306/m4_demo");
        return DriverManager.getConnection(url+"?connectTimeout=3000&socketTimeout=8000",
            System.getenv().getOrDefault("M4_USER","root"),System.getenv().getOrDefault("M4_PASSWORD",""));
    }

    private List<Caisse> lire(Connection cn, Integer id) throws SQLException {
        String sql = "SELECT c.id_reparateur,c.solde,"+
            "COALESCE(SUM(CASE WHEN operation='RECETTE' THEN montant ELSE 0 END),0),"+
            "COALESCE(SUM(CASE WHEN operation='AJOUT' THEN montant WHEN operation='RETRAIT' THEN -montant ELSE 0 END),0) "+
            "FROM caisse c LEFT JOIN m4_mouvement m ON c.id_reparateur=m.id_reparateur AND m.jour=CURRENT_DATE "+
            (id==null ? "" : "WHERE c.id_reparateur=? ")+
            "GROUP BY c.id_reparateur,c.solde ORDER BY c.id_reparateur";
        List<Caisse> lignes = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            if (id!=null) ps.setInt(1,id);
            try(ResultSet r=ps.executeQuery()) {
                while(r.next()) lignes.add(new Caisse(r.getInt(1),r.getBigDecimal(2),r.getBigDecimal(3),r.getBigDecimal(4)));
            }
        }
        return lignes;
    }

    public synchronized List<Caisse> consulter(Integer id) throws SQLException {
        if (simulation) {
            if (id==null) return new ArrayList<>(demo.values());
            return demo.containsKey(id) ? Collections.singletonList(demo.get(id)) : Collections.emptyList();
        }
        try(Connection cn=ouvrir()) { return lire(cn,id); }
    }

    public synchronized void enregistrer(int id, Operation op, BigDecimal montant) throws SQLException {
        if (simulation) {
            if (!demo.containsKey(id)) throw new SQLException("Caisse introuvable.");
            demo.put(id,demo.get(id).appliquer(op,montant));
            return;
        }
        try(Connection cn=ouvrir()) {
            cn.setAutoCommit(false);
            // Verrou commun avec les mises à jour du solde par M5.
            try(PreparedStatement lock=cn.prepareStatement("SELECT solde FROM caisse WHERE id_reparateur=? FOR UPDATE");
                PreparedStatement insert=cn.prepareStatement("INSERT INTO m4_mouvement(id_reparateur,jour,operation,montant) VALUES (?,CURRENT_DATE,?,?)");
                PreparedStatement update=cn.prepareStatement("UPDATE caisse SET solde=? WHERE id_reparateur=?")) {
                lock.setInt(1,id);
                try(ResultSet r=lock.executeQuery()) {
                    if(!r.next()) throw new SQLException("Caisse introuvable.");
                }
                Caisse nouvelle=lire(cn,id).get(0).appliquer(op,montant);
                insert.setInt(1,id);
                insert.setString(2,op.name());
                insert.setBigDecimal(3,montant);
                insert.executeUpdate();
                update.setBigDecimal(1,nouvelle.solde);
                update.setInt(2,id);
                update.executeUpdate();
                cn.commit();
            } catch(SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }
}
