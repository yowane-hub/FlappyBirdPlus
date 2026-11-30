// Importe les classes graphiques Swing et AWT nécessaires pour la fenêtre, le dessin et les événements
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Random;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.Timer;

// PanneauJeu est la zone graphique principale (JPanel) et répond au Timer (ActionListener)
public class PanneauJeu extends JPanel implements ActionListener {

    // Constantes de taille d'écran, hauteur du sol et coût pour continuer après Game Over
    public static final int LARGEUR_ECRAN = 480;
    public static final int HAUTEUR_ECRAN = 640;
    public static final int HAUTEUR_SOL = 100;
    public static final int COUT_CONTINUER = 20;

    // États possibles d'une partie
    private enum EtatPartie {
        PRET,
        JEU,
        PAUSE,
        GAME_OVER
    }

    // État courant et niveau actif
    private EtatPartie etat;
    private Niveau niveauActuel;
    private int tuyauxPassesNiveau;

    // Variables liées au combat contre le boss
    private boolean combatBoss;
    private Boss bossActuel;
    private ArrayList<Projectile> projectiles;

    // Entités du jeu et utilitaires
    private Oiseau oiseau;
    private ArrayList<PaireTuyaux> tuyaux;
    private ArrayList<Bonus> bonusListe;
    private Random random;
    private GestionnaireSauvegarde sauvegarde;

    // Compteurs de bonus temporaires et d'apparition de bonus
    private int framesRalentissement;
    private int framesAvantProchainBonus;

    // Positions, score, record et pièces gagnées dans la partie
    private double solX;
    private int score;
    private int meilleurScore;
    private int piecesGagneesPartie;

    // Variables pour le compte à rebours 3-2-1 après une pause
    private boolean repriseEnCours;
    private int framesCompteRebours;

    // Message temporaire à l'écran ("Parfait ! +2", "+1 Piece !", "Bonus : ...")
    private String dernierBonusTexte;
    private int compteurMessageBonus;

    // Zones cliquables sur l'écran Game Over
    private Rectangle boutonContinuer;
    private Rectangle boutonRejouer;

    // Boucle principale du jeu (~60 FPS, toutes les 16 ms)
    private Timer boucleJeu;

    // Constructeur de PanneauJeu
    public PanneauJeu() {
        // Initialise les listes et le générateur aléatoire
        this.random = new Random();
        this.tuyaux = new ArrayList<>();
        this.projectiles = new ArrayList<>();
        this.bonusListe = new ArrayList<>();

        // Charge la sauvegarde locale dès l'ouverture du jeu
        this.sauvegarde = new GestionnaireSauvegarde();
        this.sauvegarde.charger();
        this.meilleurScore = this.sauvegarde.getMeilleurScore();

        // Définit les rectangles des boutons "Continuer" et "Rejouer"
        this.boutonContinuer = new Rectangle(115, 415, 250, 44);
        this.boutonRejouer = new Rectangle(115, 470, 250, 44);

        // Prépare la partie en mode PRET
        demarrerNouvellePartie();

        // Permet au panneau de recevoir les événements clavier
        setFocusable(true);

        // Écouteur clavier pour les raccourcis du jeu
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();

                // Espace : relance si Game Over, sinon saute/démarre
                if (code == KeyEvent.VK_SPACE) {
                    if (etat == EtatPartie.GAME_OVER) {
                        demarrerNouvellePartie();
                    } else {
                        if (!repriseEnCours) {
                            actionSautOuDemarrage();
                        }
                    }
                } else if (code == KeyEvent.VK_P || code == KeyEvent.VK_ESCAPE) {
                    // P ou Echap : met en pause ou lance le compte à rebours 3-2-1
                    basculerPause();
                } else if (code == KeyEvent.VK_C && etat == EtatPartie.GAME_OVER) {
                    // C sur Game Over : tente de continuer avec 20 pièces
                    tenterContinuerAvecPieces();
                } else if (code == KeyEvent.VK_R && etat == EtatPartie.GAME_OVER) {
                    // R sur Game Over : démarre une nouvelle partie
                    demarrerNouvellePartie();
                } else if (code == KeyEvent.VK_S) {
                    // S : sauvegarde manuelle sur le disque
                    enregistrerProgressionSurDisque();
                    dernierBonusTexte = "Sauvegarde effectuee !";
                    compteurMessageBonus = 45;
                }
            }
        });

        // Écouteur souris pour les clics sur l'écran Game Over ou pour sauter
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                int mx = e.getX();
                int my = e.getY();

                if (etat == EtatPartie.GAME_OVER) {
                    if (boutonContinuer.contains(mx, my)) {
                        tenterContinuerAvecPieces();
                    } else {
                        if (boutonRejouer.contains(mx, my)) {
                            demarrerNouvellePartie();
                        }
                    }
                } else {
                    if (!repriseEnCours) {
                        actionSautOuDemarrage();
                    }
                }
            }
        });

        // Crée et démarre le Timer (16 ms entre chaque tic)
        this.boucleJeu = new Timer(16, this);
        this.boucleJeu.start();
    }

    // Met à jour le meilleur score si battu et écrit (meilleurScore, totalPieces) dans le fichier
    private void enregistrerProgressionSurDisque() {
        if (this.score > this.meilleurScore) {
            this.meilleurScore = this.score;
        }
        int piecesActuelles = 0;
        if (this.oiseau != null) {
            piecesActuelles = this.oiseau.getPieces();
        }
        this.sauvegarde.sauvegarder(this.meilleurScore, piecesActuelles);
    }

    // Réinitialise les éléments d'une partie au Niveau 1 tout en gardant les pièces cumulées
    private void demarrerNouvellePartie() {
        this.niveauActuel = Niveau.pourNumero(1);
        this.tuyauxPassesNiveau = 0;
        this.combatBoss = false;
        this.bossActuel = null;
        this.projectiles.clear();
        this.bonusListe.clear();

        this.framesRalentissement = 0;
        this.framesAvantProchainBonus = 240;

        int piecesSauvegardees = this.sauvegarde.getTotalPieces();
        if (this.oiseau == null) {
            this.oiseau = new Oiseau(110.0, 250.0, piecesSauvegardees);
        } else {
            this.oiseau.reinitialiserPourNouvellePartie(110.0, 250.0, this.oiseau.getPieces());
        }

        this.tuyaux.clear();
        this.solX = 0.0;
        this.score = 0;
        this.piecesGagneesPartie = 0;

        this.repriseEnCours = false;
        this.framesCompteRebours = 0;
        this.dernierBonusTexte = "";
        this.compteurMessageBonus = 0;
        this.etat = EtatPartie.PRET;

        // Crée 3 paires de tuyaux de départ
        for (int i = 0; i < 3; i++) {
            ajouterNouvellePaire(LARGEUR_ECRAN + i * 220);
        }
    }

    // Fait apparaître aléatoirement un bonus (BOUCLIER, AIMANT ou RALENTISSEMENT) à droite
    private void faireApparaitreBonus() {
        int hauteurZoneJeu = HAUTEUR_ECRAN - HAUTEUR_SOL;
        int yBonus = 80 + this.random.nextInt(Math.max(1, hauteurZoneJeu - 160));

        int choix = this.random.nextInt(3);
        Bonus.TypeBonus typeChoisi;
        if (choix == 0) {
            typeChoisi = Bonus.TypeBonus.BOUCLIER;
        } else {
            if (choix == 1) {
                typeChoisi = Bonus.TypeBonus.AIMANT;
            } else {
                typeChoisi = Bonus.TypeBonus.RALENTISSEMENT;
            }
        }

        Bonus nouveauBonus = new Bonus(typeChoisi, LARGEUR_ECRAN + 20, yBonus, 2.2);
        this.bonusListe.add(nouveauBonus);
        this.framesAvantProchainBonus = 360 + this.random.nextInt(180);
    }

    // Applique l'effet du bonus ramassé
    private void appliquerBonus(Bonus.TypeBonus type) {
        if (type == Bonus.TypeBonus.BOUCLIER) {
            this.oiseau.activerBouclier();
            this.dernierBonusTexte = "Bonus : Bouclier actif !";
            this.compteurMessageBonus = 55;
        } else {
            if (type == Bonus.TypeBonus.AIMANT) {
                this.oiseau.activerAimantCinqSecondes();
                this.dernierBonusTexte = "Bonus : Aimant (5s) !";
                this.compteurMessageBonus = 55;
            } else {
                this.framesRalentissement = 300;
                this.dernierBonusTexte = "Bonus : Ralentissement (5s) !";
                this.compteurMessageBonus = 55;
            }
        }
    }

    // Démarre le combat contre le boss du niveau courant
    private void demarrerCombatBoss() {
        this.combatBoss = true;
        this.tuyaux.clear();
        this.projectiles.clear();
        int hauteurZoneJeu = HAUTEUR_ECRAN - HAUTEUR_SOL;
        this.bossActuel = new Boss(this.niveauActuel.getNumero(), hauteurZoneJeu);

        this.dernierBonusTexte = "ALERTE BOSS ! Esquivez ses tirs !";
        this.compteurMessageBonus = 75;
    }

    // Passe au niveau suivant et sauvegarde la progression
    private void passerAuNiveauSuivant() {
        int prochainNumero = this.niveauActuel.getNumero() + 1;
        this.niveauActuel = Niveau.pourNumero(prochainNumero);
        this.tuyauxPassesNiveau = 0;
        this.combatBoss = false;
        this.bossActuel = null;
        this.projectiles.clear();

        for (int i = 0; i < 3; i++) {
            ajouterNouvellePaire(LARGEUR_ECRAN + i * 220);
        }

        enregistrerProgressionSurDisque();
        this.dernierBonusTexte = "Niveau " + this.niveauActuel.getNumero() + " : " + this.niveauActuel.getNomDecor();
        this.compteurMessageBonus = 75;
    }

    // Dépense 20 pièces pour récupérer 1 vie et reprendre la partie après un Game Over
    private void tenterContinuerAvecPieces() {
        if (this.oiseau.depenserPieces(COUT_CONTINUER)) {
            this.oiseau.recupererVie();
            this.oiseau.replacerApresChoc(110.0, 230.0);
            this.oiseau.activerInvincibiliteDeuxSecondes();

            this.projectiles.clear();
            this.bonusListe.clear();
            if (!this.combatBoss) {
                this.tuyaux.clear();
                for (int i = 0; i < 3; i++) {
                    ajouterNouvellePaire(LARGEUR_ECRAN + i * 220);
                }
            }

            enregistrerProgressionSurDisque();
            this.etat = EtatPartie.JEU;
            this.dernierBonusTexte = "1 Vie recuperee !";
            this.compteurMessageBonus = 45;
        } else {
            this.dernierBonusTexte = "Pas assez de pieces (20 requis)";
            this.compteurMessageBonus = 50;
        }
    }

    // Bascule entre JEU et PAUSE (ou lance le compte à rebours 3-2-1 depuis PAUSE)
    private void basculerPause() {
        if (this.etat == EtatPartie.JEU && !this.repriseEnCours) {
            this.etat = EtatPartie.PAUSE;
        } else {
            if (this.etat == EtatPartie.PAUSE && !this.repriseEnCours) {
                this.repriseEnCours = true;
                this.framesCompteRebours = 180;
            }
        }
    }

    // Ajoute une paire de tuyaux avec une hauteur aléatoire et éventuellement une pièce
    private void ajouterNouvellePaire(double positionX) {
        int hauteurZoneJeu = HAUTEUR_ECRAN - HAUTEUR_SOL;
        int ecartTrou = this.niveauActuel.getEcartTrou();
        int margeHautBas = 60;

        int minHaut = margeHautBas;
        int maxHaut = hauteurZoneJeu - ecartTrou - margeHautBas;
        int amplitude = Math.max(1, maxHaut - minHaut + 1);
        int hauteurTuyauHaut = minHaut + this.random.nextInt(amplitude);

        double vitesseTuyau = this.niveauActuel.getVitesse();
        boolean avecPiece = this.random.nextInt(100) < 65;

        PaireTuyaux paire = new PaireTuyaux(
            positionX,
            64,
            hauteurTuyauHaut,
            ecartTrou,
            hauteurZoneJeu,
            vitesseTuyau,
            avecPiece
        );
        this.tuyaux.add(paire);
    }

    // Lance la partie si elle était en attente ("PRET"), puis fait sauter l'oiseau
    private void actionSautOuDemarrage() {
        if (this.etat == EtatPartie.PRET) {
            this.etat = EtatPartie.JEU;
        }
        if (this.etat == EtatPartie.JEU) {
            this.oiseau.flap();
        }
    }

    // Gère un choc : utilise le bouclier si présent, sinon retire 1 vie
    private void gererChoc() {
        if (this.oiseau.consommerBouclier()) {
            this.oiseau.replacerApresChoc(110.0, 230.0);
            this.dernierBonusTexte = "Bouclier brise ! Vie sauvee";
            this.compteurMessageBonus = 55;
            return;
        }

        this.oiseau.perdreVie();

        if (this.score > this.meilleurScore) {
            this.meilleurScore = this.score;
        }

        if (this.oiseau.getVies() <= 0) {
            enregistrerProgressionSurDisque();
            this.etat = EtatPartie.GAME_OVER;
            return;
        }

        this.oiseau.activerInvincibiliteDeuxSecondes();
        this.oiseau.replacerApresChoc(110.0, 230.0);
        this.dernierBonusTexte = "Choc ! Invincible 2s";
        this.compteurMessageBonus = 50;
    }

    // Détermine la médaille selon le score final
    private String obtenirMedaille(int scoreFinal) {
        if (scoreFinal >= 100) {
            return "PLATINE";
        } else {
            if (scoreFinal >= 50) {
                return "OR";
            } else {
                if (scoreFinal >= 25) {
                    return "ARGENT";
                } else {
                    if (scoreFinal >= 10) {
                        return "BRONZE";
                    } else {
                        return "AUCUNE";
                    }
                }
            }
        }
    }

    // Boucle de mise à jour appelée à chaque tic du Timer (~60 fois/sec)
    @Override
    public void actionPerformed(ActionEvent e) {
        // Gère le compte à rebours 3-2-1 lors de la reprise après pause
        if (this.repriseEnCours) {
            this.framesCompteRebours--;
            if (this.framesCompteRebours <= 0) {
                this.repriseEnCours = false;
                this.etat = EtatPartie.JEU;
            }
            repaint();
            return;
        }

        // Fige la logique si le jeu est en PAUSE ou en GAME_OVER
        if (this.etat == EtatPartie.PAUSE || this.etat == EtatPartie.GAME_OVER) {
            repaint();
            return;
        }

        // Calcule le facteur de vitesse (0.6 si Ralentissement actif, sinon 1.0)
        double facteurVitesse = 1.0;
        if (this.framesRalentissement > 0) {
            this.framesRalentissement--;
            facteurVitesse = 0.6;
        }

        // Fait défiler les rayures du sol vers la gauche
        double vitesseSol = this.niveauActuel.getVitesse() * facteurVitesse;
        this.solX = this.solX - vitesseSol;
        if (this.solX <= -24) {
            this.solX = 0.0;
        }

        // Réduit la durée d'affichage du message bonus
        if (this.compteurMessageBonus > 0) {
            this.compteurMessageBonus--;
            if (this.compteurMessageBonus == 0) {
                this.dernierBonusTexte = "";
            }
        }

        // Logique de jeu active uniquement en mode JEU
        if (this.etat == EtatPartie.JEU) {
            this.oiseau.mettreAJour();
            Rectangle oiseauBox = this.oiseau.getHitbox();

            // Gère l'apparition périodique des bonus
            if (this.framesAvantProchainBonus > 0) {
                this.framesAvantProchainBonus--;
            } else {
                faireApparaitreBonus();
            }

            // Met à jour et vérifie le ramassage des bonus
            for (int i = this.bonusListe.size() - 1; i >= 0; i--) {
                Bonus b = this.bonusListe.get(i);
                b.mettreAJour();

                if (oiseauBox.intersects(b.getHitbox())) {
                    appliquerBonus(b.getType());
                    this.bonusListe.remove(i);
                } else {
                    if (b.estHorsEcran()) {
                        this.bonusListe.remove(i);
                    }
                }
            }

            // Combat contre le boss ou défilement des tuyaux
            if (this.combatBoss && this.bossActuel != null) {
                this.bossActuel.mettreAJour();

                if (this.bossActuel.peutTirer()) {
                    this.projectiles.add(this.bossActuel.creerProjectile());
                }

                for (int i = this.projectiles.size() - 1; i >= 0; i--) {
                    Projectile proj = this.projectiles.get(i);
                    proj.mettreAJour();

                    if (!this.oiseau.estInvincible() && oiseauBox.intersects(proj.getHitbox())) {
                        this.projectiles.remove(i);
                        gererChoc();
                        break;
                    }

                    // Projectile esquivé : blesse le boss et ajoute des points
                    if ((proj.getX() + proj.getLargeur()) < this.oiseau.getX()) {
                        this.bossActuel.subirDegats(1);
                        this.score = this.score + 2;
                        if (this.score > this.meilleurScore) {
                            this.meilleurScore = this.score;
                        }
                        this.projectiles.remove(i);

                        // Si le boss est vaincu : bonus score + pièces + niveau suivant
                        if (this.bossActuel.estVaincu()) {
                            this.score = this.score + 10;
                            if (this.score > this.meilleurScore) {
                                this.meilleurScore = this.score;
                            }
                            this.oiseau.gagnerPieces(3);
                            this.piecesGagneesPartie = this.piecesGagneesPartie + 3;
                            enregistrerProgressionSurDisque();
                            passerAuNiveauSuivant();
                            break;
                        }
                    } else {
                        if (proj.estHorsEcran()) {
                            this.projectiles.remove(i);
                        }
                    }
                }
            } else {
                // Parcours des tuyaux et pièces en mode normal
                for (int i = 0; i < this.tuyaux.size(); i++) {
                    PaireTuyaux paire = this.tuyaux.get(i);
                    paire.mettreAJour();

                    Rectangle pieceBox = paire.getHitboxPiece();
                    if (!pieceBox.isEmpty()) {
                        boolean ramasseParAimant = false;
                        if (this.oiseau.aAimantActif()) {
                            double dx = (pieceBox.x + pieceBox.width / 2.0) - (this.oiseau.getX() + this.oiseau.getLargeur() / 2.0);
                            double dy = (pieceBox.y + pieceBox.height / 2.0) - (this.oiseau.getY() + this.oiseau.getHauteur() / 2.0);
                            double distance = Math.hypot(dx, dy);
                            if (distance <= 150.0) {
                                ramasseParAimant = true;
                            }
                        }

                        if (oiseauBox.intersects(pieceBox) || ramasseParAimant) {
                            paire.ramasserPiece();
                            this.oiseau.gagnerPieces(1);
                            this.piecesGagneesPartie++;
                            enregistrerProgressionSurDisque();
                            this.dernierBonusTexte = "+1 Piece !";
                            this.compteurMessageBonus = 35;
                        }
                    }

                    // Attribution des points (+1 ou +2 passage parfait) et avancement dans le niveau
                    boolean depasseTuyau = (paire.getX() + paire.getLargeurTuyau()) < this.oiseau.getX();
                    if (!paire.isPointAttribue() && depasseTuyau) {
                        paire.marquerPointAttribue();

                        int pointsGagnes = paire.calculerPointsPassage(this.oiseau);
                        this.score = this.score + pointsGagnes;

                        if (this.score > this.meilleurScore) {
                            this.meilleurScore = this.score;
                        }

                        if (pointsGagnes == 2) {
                            this.dernierBonusTexte = "Parfait ! +2";
                            this.compteurMessageBonus = 45;
                        }

                        this.tuyauxPassesNiveau++;
                        if (this.tuyauxPassesNiveau >= this.niveauActuel.getTuyauxObjectif()) {
                            demarrerCombatBoss();
                            break;
                        }
                    }

                    // Collision avec tuyaux
                    boolean toucheTuyau = oiseauBox.intersects(paire.getHitboxHaut())
                        || oiseauBox.intersects(paire.getHitboxBas());
                    if (!this.oiseau.estInvincible() && toucheTuyau) {
                        gererChoc();
                        break;
                    }
                }

                // Remplace les tuyaux sortis à gauche par de nouveaux tuyaux à droite
                if (!this.tuyaux.isEmpty()) {
                    PaireTuyaux premierePaire = this.tuyaux.get(0);
                    if ((premierePaire.getX() + premierePaire.getLargeurTuyau()) < 0) {
                        this.tuyaux.remove(0);
                        double dernierX = this.tuyaux.get(this.tuyaux.size() - 1).getX();
                        ajouterNouvellePaire(dernierX + 220);
                    }
                }
            }

            // Collisions plafond et sol
            int limiteSolY = HAUTEUR_ECRAN - HAUTEUR_SOL - this.oiseau.getHauteur();
            if (this.oiseau.getY() < 0) {
                this.oiseau.replacerApresChoc(this.oiseau.getX(), 0.0);
                if (!this.oiseau.estInvincible()) {
                    gererChoc();
                }
            } else {
                if (this.oiseau.getY() >= limiteSolY) {
                    this.oiseau.replacerApresChoc(this.oiseau.getX(), limiteSolY);
                    if (!this.oiseau.estInvincible()) {
                        gererChoc();
                    }
                }
            }
        }

        // Demande à Swing de redessiner le panneau
        repaint();
    }

    // Dessine la scène et les écrans selon l'état actuel
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        int ySol = HAUTEUR_ECRAN - HAUTEUR_SOL;

        // 1. Ciel
        g.setColor(this.niveauActuel.getCouleurCiel());
        g.fillRect(0, 0, LARGEUR_ECRAN, ySol);

        // 2. Tuyaux, bonus et projectiles
        for (PaireTuyaux paire : this.tuyaux) {
            paire.dessiner(g);
        }

        for (Bonus b : this.bonusListe) {
            b.dessiner(g);
        }

        if (this.combatBoss && this.bossActuel != null) {
            this.bossActuel.dessiner(g);
        }

        for (Projectile proj : this.projectiles) {
            proj.dessiner(g);
        }

        // 3. Sol et rayures
        g.setColor(this.niveauActuel.getCouleurSol());
        g.fillRect(0, ySol, LARGEUR_ECRAN, HAUTEUR_SOL);

        g.setColor(this.niveauActuel.getCouleurHerbe());
        g.fillRect(0, ySol, LARGEUR_ECRAN, 18);

        g.setColor(this.niveauActuel.getCouleurHerbe().darker());
        for (int x = (int) this.solX; x < LARGEUR_ECRAN + 24; x += 24) {
            g.fillRect(x, ySol, 10, 18);
        }

        // 4. Oiseau
        this.oiseau.dessiner(g);

        // 5. HUD (score, vies, pièces, bonus actifs, niveau)
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 34));
        g.drawString(String.valueOf(this.score), LARGEUR_ECRAN / 2 - 15, 55);

        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        StringBuilder coeurs = new StringBuilder("Vies : ");
        for (int i = 0; i < 3; i++) {
            if (i < this.oiseau.getVies()) {
                coeurs.append("♥ ");
            } else {
                coeurs.append("♡ ");
            }
        }
        g.drawString(coeurs.toString(), 20, 35);
        g.drawString("Pieces : " + this.oiseau.getPieces(), 20, 58);

        int yIndicateur = 78;
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        if (this.oiseau.aBouclier()) {
            g.setColor(new Color(120, 210, 255));
            g.drawString("[Bouclier actif]", 20, yIndicateur);
            yIndicateur += 16;
        }
        if (this.oiseau.aAimantActif()) {
            g.setColor(new Color(255, 140, 220));
            g.drawString("[Aimant : " + ((this.oiseau.getFramesAimant() + 59) / 60) + "s]", 20, yIndicateur);
            yIndicateur += 16;
        }
        if (this.framesRalentissement > 0) {
            g.setColor(new Color(110, 245, 215));
            g.drawString("[Lent : " + ((this.framesRalentissement + 59) / 60) + "s]", 20, yIndicateur);
        }

        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.drawString("NIV " + this.niveauActuel.getNumero(), LARGEUR_ECRAN - 95, 35);
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        if (this.combatBoss && this.bossActuel != null) {
            g.drawString("Boss PV : " + this.bossActuel.getPvActuels() + "/" + this.bossActuel.getPvMax(), LARGEUR_ECRAN - 125, 55);
        } else {
            g.drawString(
                this.tuyauxPassesNiveau + "/" + this.niveauActuel.getTuyauxObjectif() + " tuyaux",
                LARGEUR_ECRAN - 115,
                55
            );
        }

        if (!this.dernierBonusTexte.isEmpty()) {
            g.setColor(new Color(255, 245, 120));
            g.setFont(new Font("SansSerif", Font.BOLD, 18));
            g.drawString(this.dernierBonusTexte, 75, 105);
        }

        // 6. Écran "Prêt ?"
        if (this.etat == EtatPartie.PRET) {
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 26));
            g.drawString("Pret ? (Espace ou Clic)", 88, 185);
            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g.drawString(this.niveauActuel.getNomDecor() + " | Pause : P | Sauver : S", 82, 212);
        }

        // 7. Écran de Pause / Reprise 3-2-1
        if (this.etat == EtatPartie.PAUSE) {
            g.setColor(new Color(0, 0, 0, 140));
            g.fillRect(0, 0, LARGEUR_ECRAN, HAUTEUR_ECRAN);

            g.setColor(Color.WHITE);
            if (this.repriseEnCours) {
                int chiffre = Math.max(1, (this.framesCompteRebours + 59) / 60);
                g.setFont(new Font("SansSerif", Font.BOLD, 56));
                g.drawString(String.valueOf(chiffre), LARGEUR_ECRAN / 2 - 18, 290);
                g.setFont(new Font("SansSerif", Font.PLAIN, 18));
                g.drawString("Reprise...", LARGEUR_ECRAN / 2 - 42, 330);
            } else {
                g.setFont(new Font("SansSerif", Font.BOLD, 34));
                g.drawString("PAUSE", LARGEUR_ECRAN / 2 - 62, 260);
                g.setFont(new Font("SansSerif", Font.PLAIN, 18));
                g.drawString("Appuyez sur P pour reprendre (3-2-1)", 85, 305);
            }
        }

        // 8. Écran Game Over
        if (this.etat == EtatPartie.GAME_OVER) {
            g.setColor(new Color(0, 0, 0, 165));
            g.fillRect(0, 0, LARGEUR_ECRAN, HAUTEUR_ECRAN);

            g.setColor(new Color(245, 232, 190));
            g.fillRoundRect(75, 140, 330, 395, 20, 20);
            g.setColor(new Color(120, 85, 40));
            g.drawRoundRect(75, 140, 330, 395, 20, 20);

            g.setColor(new Color(190, 40, 40));
            g.setFont(new Font("SansSerif", Font.BOLD, 32));
            g.drawString("GAME OVER", 145, 190);

            g.setColor(Color.DARK_GRAY);
            g.setFont(new Font("SansSerif", Font.BOLD, 20));
            g.drawString("Score : " + this.score, 110, 240);
            g.drawString("Meilleur : " + this.meilleurScore, 110, 272);
            g.drawString("Medaille : " + obtenirMedaille(this.score), 110, 304);
            g.drawString("Pieces gagnees : +" + this.piecesGagneesPartie, 110, 336);

            if (this.oiseau.getPieces() >= COUT_CONTINUER) {
                g.setColor(new Color(235, 165, 25));
            } else {
                g.setColor(Color.GRAY);
            }
            g.fillRoundRect(boutonContinuer.x, boutonContinuer.y, boutonContinuer.width, boutonContinuer.height, 10, 10);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 17));
            g.drawString("Continuer (" + COUT_CONTINUER + " pieces) [C]", 128, 443);

            g.setColor(new Color(76, 175, 80));
            g.fillRoundRect(boutonRejouer.x, boutonRejouer.y, boutonRejouer.width, boutonRejouer.height, 10, 10);
            g.setColor(Color.WHITE);
            g.drawString("Rejouer [Espace / R]", 152, 498);
        }
    }

    // Point d'entrée : crée la fenêtre Swing et affiche PanneauJeu
    public static void main(String[] args) {
        JFrame fenetre = new JFrame("Flappy Bird+ - Jour 10");
        fenetre.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        fenetre.setResizable(false);

        PanneauJeu panneau = new PanneauJeu();
        panneau.setPreferredSize(new Dimension(LARGEUR_ECRAN, HAUTEUR_ECRAN));

        fenetre.add(panneau);
        fenetre.pack();
        fenetre.setLocationRelativeTo(null);
        fenetre.setVisible(true);
        panneau.requestFocusInWindow();
    }
}