package ma.dentalSoft.service.impl;

import java.util.List;
import java.util.Objects;

import ma.dentalSoft.domain.Fourniture;
import ma.dentalSoft.domain.MouvementStock;
import ma.dentalSoft.domain.TypeMouvement;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.repository.api.FournitureRepo;
import ma.dentalSoft.repository.api.MouvementStockRepo;
import ma.dentalSoft.service.api.StockService;

public class StockServiceImpl implements StockService {

    private static final int MAX_MOTIF = 255;

    private final FournitureRepo fournitureRepo;
    private final MouvementStockRepo mouvementStockRepo;

    public StockServiceImpl(FournitureRepo fournitureRepo, MouvementStockRepo mouvementStockRepo) {
        this.fournitureRepo = Objects.requireNonNull(fournitureRepo, "Le repository des fournitures est obligatoire");
        this.mouvementStockRepo = Objects.requireNonNull(mouvementStockRepo, "Le repository des mouvements est obligatoire");
    }

    @Override
    public MouvementStock enregistrerEntree(Long idFourniture, int quantite, String motif, Long idUser) {
        return enregistrer(TypeMouvement.ENTREE, idFourniture, quantite, motif, idUser);
    }

    @Override
    public MouvementStock enregistrerSortie(Long idFourniture, int quantite, String motif, Long idUser) {
        return enregistrer(TypeMouvement.SORTIE, idFourniture, quantite, motif, idUser);
    }

    @Override
    public List<MouvementStock> historique() {
        return mouvementStockRepo.findAll();
    }

    @Override
    public List<MouvementStock> historique(Long idFourniture) {
        if (idFourniture == null) {
            throw new ServiceException("L'identifiant de la fourniture est obligatoire");
        }
        return mouvementStockRepo.findByFourniture(idFourniture);
    }

    private MouvementStock enregistrer(
            TypeMouvement type, Long idFourniture, int quantite, String motif, Long idUser) {

        if (idFourniture == null) {
            throw new ServiceException("Veuillez sélectionner une fourniture");
        }
        if (idUser == null) {
            throw new ServiceException("L'utilisateur qui effectue le mouvement est obligatoire");
        }
        if (quantite <= 0) {
            throw new ServiceException("La quantité du mouvement doit être supérieure à 0");
        }
        if (motif != null && motif.length() > MAX_MOTIF) {
            throw new ServiceException("Le motif ne doit pas dépasser " + MAX_MOTIF + " caractères");
        }

        Fourniture fourniture = fournitureRepo.findById(idFourniture);
        if (fourniture == null) {
            throw new ServiceException("Fourniture introuvable");
        }
        if (type == TypeMouvement.SORTIE && quantite > fourniture.getQuantiteStock()) {
            throw new ServiceException("Stock insuffisant : " + fourniture.getQuantiteStock()
                    + " disponible(s), " + quantite + " demandé(s)");
        }

        var mouvement = MouvementStock.builder()
                .type(type)
                .quantite(quantite)
                .motif(motif == null || motif.isBlank() ? null : motif.trim())
                .idFourniture(idFourniture)
                .idUser(idUser)
                .build();

        try {
            // Transaction : insertion du mouvement + mise à jour de la quantité en stock.
            return mouvementStockRepo.enregistrerMouvement(mouvement);
        } catch (RepositoryException e) {
            throw new ServiceException("Impossible d'enregistrer le mouvement : " + e.getMessage(), e);
        }
    }
}