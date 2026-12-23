package ma.dentalSoft.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ma.dentalSoft.domain.EtatDent;
import ma.dentalSoft.domain.StatutDent;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.repository.api.EtatDentRepo;
import ma.dentalSoft.service.api.EtatDentService;
import ma.dentalSoft.service.validation.EtatDentValidator;

public class EtatDentServiceImpl implements EtatDentService {

    private final EtatDentRepo etatDentRepo;

    public EtatDentServiceImpl(EtatDentRepo etatDentRepo) {
        this.etatDentRepo = Objects.requireNonNull(etatDentRepo, "Le repository des dents est obligatoire");
    }

    @Override
    public List<EtatDent> getOdontogramme(Long idDm) {
        if (idDm == null) {
            throw new ServiceException("Le dossier médical est obligatoire");
        }

        Map<Integer, EtatDent> enregistres = new HashMap<>();
        for (EtatDent etat : etatDentRepo.findByDossier(idDm)) {
            enregistres.put(etat.getNumDent(), etat);
        }

        var odontogramme = new ArrayList<EtatDent>();
        for (Integer numDent : EtatDentValidator.NUMEROS_FDI) {
            var etat = enregistres.get(numDent);
            if (etat == null) {
                etat = EtatDent.builder().numDent(numDent).statut(StatutDent.SAINE).idDm(idDm).build();
            }
            odontogramme.add(etat);
        }
        return odontogramme;
    }

    @Override
    public EtatDent mettreAJour(Long idDm, Integer numDent, StatutDent statut, String remarque) {
        EtatDentValidator.validate(idDm, numDent, statut, remarque);

        var etat = EtatDent.builder()
                .idDm(idDm)
                .numDent(numDent)
                .statut(statut)
                .remarque(remarque == null || remarque.isBlank() ? null : remarque.trim())
                .build();
        try {
            return etatDentRepo.saveOrUpdate(etat);
        } catch (RepositoryException e) {
            throw new ServiceException(
                    "Impossible d'enregistrer la dent " + numDent + " (dossier médical introuvable ?)", e);
        }
    }
}