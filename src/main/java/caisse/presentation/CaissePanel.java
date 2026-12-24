package caisse.presentation;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;

import caisse.dao.CaisseDAO;
import caisse.service.Caisse;
import caisse.service.Caisse.Operation;

public class CaissePanel extends JPanel {
    private static final long serialVersionUID=1L;
    private final CaisseDAO dao;
    private final Integer filtre;
    private final JLabel bilan=new JLabel(" ");
    private final JTextField montant=new JTextField(8);
    private static final SpinnerNumberModel tauxCommun=new SpinnerNumberModel(Integer.getInteger("m4.taux",30).intValue(),0,100,1);
    private final JSpinner taux=new JSpinner(tauxCommun);
    private final JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT));
    private final DefaultTableModel lignes=new DefaultTableModel(new String[]{
        "Réparateur","Solde (DH)","Recettes","Avance nette","Part propriétaire","Net à verser"},0) {
        public boolean isCellEditable(int i,int j) { return false; }
    };

    public CaissePanel(boolean estProprietaire, int idReparateur) {
        this(estProprietaire,idReparateur,new CaisseDAO(false));
    }

    private CaissePanel(boolean patron,int id,CaisseDAO stockage) {
        super(new BorderLayout(0,14));
        dao=stockage;
        filtre=patron ? null : id;
        setBorder(BorderFactory.createEmptyBorder(22,22,22,22));
        JLabel titre=new JLabel(patron ? "Toutes les caisses" : "Ma caisse  /  N° "+id);
        titre.setFont(titre.getFont().deriveFont(Font.BOLD,23f));
        titre.setForeground(new Color(20,61,82));
        JPanel haut=new JPanel(new BorderLayout());
        haut.add(titre);
        JPanel options=new JPanel();
        options.add(new JLabel("Taux propriétaire (%)"));
        taux.setEnabled(patron);
        options.add(taux);
        JButton actualiser=new JButton("Actualiser");
        actualiser.addActionListener(e->charger(null));
        options.add(actualiser);
        haut.add(options,BorderLayout.EAST);
        add(haut,BorderLayout.NORTH);
        JTable tableau=new JTable(lignes);
        tableau.setRowHeight(34);
        tableau.getTableHeader().setReorderingAllowed(false);
        tableau.setFillsViewportHeight(true);
        add(new JScrollPane(tableau));
        JPanel bas=new JPanel(new BorderLayout(0,10));
        bilan.setFont(bilan.getFont().deriveFont(Font.BOLD,15f));
        bas.add(bilan,BorderLayout.NORTH);
        if(!patron) {
            actions.add(new JLabel("Montant (DH)"));
            actions.add(montant);
            bouton("Encaisser",Operation.RECETTE);
            bouton("Ajouter une avance",Operation.AJOUT);
            bouton("Retirer une avance",Operation.RETRAIT);
            bas.add(actions);
        }
        bas.add(new JLabel("Aujourd’hui en DH   •   Net = recettes − part propriétaire − avance nette   •   Le solde inclut les prêts."),BorderLayout.SOUTH);
        add(bas,BorderLayout.SOUTH);
        taux.addChangeListener(e->charger(null));
        charger(null);
    }

    private void bouton(String texte,Operation op) {
        JButton b=new JButton(texte);
        b.addActionListener(e->charger(op));
        actions.add(b);
    }

    private boolean occupe;
    private void charger(Operation op) {
        if(occupe) return;
        String valeur=montant.getText().trim().replace(',','.');
        if(op!=null && !valeur.matches("[0-9]{1,12}([.][0-9]{1,2})?")) {
            bilan.setText("Saisis un montant, par exemple 125,50.");
            return;
        }
        occupe=true;
        bilan.setText("Chargement…");
        for(Component c:actions.getComponents()) c.setEnabled(false);
        new SwingWorker<List<Caisse>,Void>() {
            boolean valide;
            protected List<Caisse> doInBackground() throws Exception {
                if(op!=null) {
                    dao.enregistrer(filtre,op,new BigDecimal(valeur));
                    valide=true;
                }
                return dao.consulter(filtre);
            }
            protected void done() {
                lignes.setRowCount(0);
                if(valide) montant.setText("");
                try {
                    BigDecimal total=BigDecimal.ZERO;
                    BigDecimal t=new BigDecimal(taux.getValue().toString());
                    for(Caisse c:get()) {
                        lignes.addRow(new Object[]{c.id,c.solde,c.recettes,c.avance,c.part(t),c.net(t)});
                        total=total.add(c.part(t));
                    }
                    bilan.setText(lignes.getRowCount()==0 ? "Aucune caisse. Vérifie les identifiants." :
                        (valide ? "Enregistré.   " : "")+"Part propriétaire du jour à "+t+" %   •   "+total+" DH");
                } catch(Exception e) {
                    Throwable cause=e.getCause()==null ? e : e.getCause();
                    bilan.setText((valide ? "Enregistré. Actualise la vue. " : "Erreur • ")+cause.getMessage());
                    bilan.setToolTipText(bilan.getText());
                } finally {
                    occupe=false;
                    for(Component c:actions.getComponents()) c.setEnabled(true);
                }
            }
        }.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(()->{
            boolean demo=args.length==0 || !"mysql".equalsIgnoreCase(args[0]);
            CaisseDAO source=new CaisseDAO(demo);
            JFrame f=new JFrame("M4  /  Caisses  —  "+(demo?"Démo en mémoire":"MySQL • Test local"));
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            JTabbedPane onglets=new JTabbedPane();
            onglets.addTab("Propriétaire",new CaissePanel(true,0,source));
            onglets.addTab("Réparateur 1",new CaissePanel(false,1,source));
            onglets.addTab("Réparateur 2",new CaissePanel(false,2,source));
            onglets.addChangeListener(e->((CaissePanel)onglets.getSelectedComponent()).charger(null));
            f.add(onglets);
            f.setSize(950,460);
            f.setLocationRelativeTo(null);
            f.setVisible(true);
        });
    }
}
