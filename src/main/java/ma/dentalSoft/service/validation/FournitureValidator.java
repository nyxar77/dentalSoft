package ma.dentalSoft.service.validation;

import java.math.BigDecimal;
import ma.dentalSoft.domain.Fourniture;
import ma.dentalSoft.exceptions.ServiceException;

public final class FournitureValidator {

    private static final int MAX_NOM = 150;
    private static final int MAX_FOURNISSEUR = 150;

    private FournitureValidator() {
    }

    public static void validate(Fourniture fourniture) {
        if (fourniture == null) {
            throw new ServiceException("Les informations de la fourniture sont obligatoires");
        }
        if (fourniture.getNom() == null || fourniture.getNom().isBlank()) {
            throw new ServiceException("Le nom de la fourniture est obligatoire");
        }
        if (fourniture.getNom().length() > MAX_NOM) {
            throw new ServiceException("Le nom ne doit pas dépasser " + MAX_NOM + " caractères");
        }
        if (fourniture.getCategorie() == null) {
            throw new ServiceException("La catégorie de la fourniture est obligatoire");
        }
        if (fourniture.getQuantiteStock() == null || fourniture.getQuantiteStock() < 0) {
            throw new ServiceException("La quantité en stock doit être supérieure ou égale à 0");
        }
        if (fourniture.getSeuilAlerte() == null || fourniture.getSeuilAlerte() < 0) {
            throw new ServiceException("Le seuil d'alerte doit être supérieur ou égal à 0");
        }
        if (fourniture.getPrixUnitaire() == null || fourniture.getPrixUnitaire().compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("Le prix unitaire doit être supérieur ou égal à 0");
        }
        if (fourniture.getFournisseur() != null && fourniture.getFournisseur().length() > MAX_FOURNISSEUR) {
            throw new ServiceException("Le fournisseur ne doit pas dépasser " + MAX_FOURNISSEUR + " caractères");
        }
    }
}