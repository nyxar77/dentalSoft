package ma.dentalSoft.service.validation;

import java.util.ArrayList;
import java.util.List;

import ma.dentalSoft.domain.StatutDent;
import ma.dentalSoft.exceptions.ServiceException;

/**
 * Règles de validation de l'odontogramme (numérotation FDI : 11-18, 21-28, 31-38, 41-48).
 */
public final class EtatDentValidator {

    private static final int MAX_REMARQUE = 500;

    /** Les 32 dents dans l'ordre d'affichage : rangée du haut (18→11, 21→28), rangée du bas (48→41, 31→38). */
    public static final List<Integer> NUMEROS_FDI = construireNumerosFdi();

    private EtatDentValidator() {
    }

    public static boolean isNumeroFdiValide(Integer numDent) {
        if (numDent == null || numDent < 11 || numDent > 48) {
            return false;
        }
        var dent = numDent % 10;
        return dent >= 1 && dent <= 8;
    }

    public static void validate(Long idDm, Integer numDent, StatutDent statut, String remarque) {
        if (idDm == null) {
            throw new ServiceException("Le dossier médical est obligatoire");
        }
        if (!isNumeroFdiValide(numDent)) {
            throw new ServiceException("Numéro de dent invalide (FDI : 11-18, 21-28, 31-38, 41-48)");
        }
        if (statut == null) {
            throw new ServiceException("Le statut de la dent est obligatoire");
        }
        if (remarque != null && remarque.length() > MAX_REMARQUE) {
            throw new ServiceException("La remarque ne doit pas dépasser " + MAX_REMARQUE + " caractères");
        }
    }

    private static List<Integer> construireNumerosFdi() {
        var numeros = new ArrayList<Integer>();
        for (var i = 8; i >= 1; i--) numeros.add(10 + i);
        for (var i = 1; i <= 8; i++) numeros.add(20 + i);
        for (var i = 8; i >= 1; i--) numeros.add(40 + i);
        for (var i = 1; i <= 8; i++) numeros.add(30 + i);
        return List.copyOf(numeros);
    }
}