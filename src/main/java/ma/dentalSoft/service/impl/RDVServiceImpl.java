
package ma.dentalSoft.service.impl;

import java.time.LocalDate;
import java.util.List;

import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutRDV;
import ma.dentalSoft.repository.api.RDVRepository;
import ma.dentalSoft.service.api.RDVService;

public class RDVServiceImpl implements RDVService {

    private final RDVRepository rdvRepository;


    public RDVServiceImpl(RDVRepository rdvRepository) {
        if (rdvRepository == null) {
            throw new IllegalArgumentException(
                    "Le repository des rendez-vous ne peut pas être null."
            );
        }

        this.rdvRepository = rdvRepository;
    }

    @Override
    public List<RDV> findAll() {
        return rdvRepository.findAll();
    }

    @Override
    public RDV findById(Long idRdv) {
        if (idRdv == null || idRdv <= 0) {
            throw new IllegalArgumentException(
                    "L'identifiant du rendez-vous est invalide."
            );
        }

        return rdvRepository.findById(idRdv);
    }

    @Override
    public RDV creerRendezVous(RDV rdv) {
        validerRendezVous(rdv);

        // Un nouveau rendez-vous est planifié par défaut.
        if (rdv.getStatut() == null) {
            rdv.setStatut(StatutRDV.PLANIFIE);
        } else if (rdv.getStatut() != StatutRDV.PLANIFIE) {
            throw new IllegalArgumentException(
                    "Un nouveau rendez-vous doit avoir le statut PLANIFIE."
            );
        }

        return rdvRepository.save(rdv);
    }

    @Override
    public boolean modifierRendezVous(RDV rdv) {
        if (rdv == null || rdv.getIdRdv() == null
                || rdv.getIdRdv() <= 0) {
            throw new IllegalArgumentException(
                    "Le rendez-vous ou son identifiant est invalide."
            );
        }

        RDV ancienRdv = rdvRepository.findById(rdv.getIdRdv());

        if (ancienRdv == null) {
            return false;
        }

        // Un rendez-vous annulé ou terminé ne peut plus être modifié.
        if (ancienRdv.getStatut() == StatutRDV.ANNULE
                || ancienRdv.getStatut() == StatutRDV.TERMINE) {
            throw new IllegalStateException(
                    "Impossible de modifier un rendez-vous annulé ou terminé."
            );
        }

        validerRendezVous(rdv);

        // La modification des informations ne change pas le statut.
        rdv.setStatut(ancienRdv.getStatut());

        return rdvRepository.update(rdv);
    }

    @Override
    public boolean confirmerRendezVous(Long idRdv) {
        RDV rdv = findById(idRdv);

        if (rdv == null) {
            return false;
        }

        if (rdv.getStatut() != StatutRDV.PLANIFIE) {
            throw new IllegalStateException(
                    "Seul un rendez-vous planifié peut être confirmé."
            );
        }

        return rdvRepository.updateStatut(
                idRdv,
                StatutRDV.CONFIRME
        );
    }

    @Override
    public boolean annulerRendezVous(Long idRdv) {
        RDV rdv = findById(idRdv);

        if (rdv == null) {
            return false;
        }

        if (rdv.getStatut() == StatutRDV.ANNULE) {
            return false;
        }

        if (rdv.getStatut() == StatutRDV.TERMINE) {
            throw new IllegalStateException(
                    "Un rendez-vous terminé ne peut pas être annulé."
            );
        }

        return rdvRepository.updateStatut(
                idRdv,
                StatutRDV.ANNULE
        );
    }

    /**
     * Vérifie les informations obligatoires d'un rendez-vous.
     *
     * @param rdv rendez-vous à vérifier
     */
    private void validerRendezVous(RDV rdv) {
        if (rdv == null) {
            throw new IllegalArgumentException(
                    "Le rendez-vous ne peut pas être null."
            );
        }

        if (rdv.getDate() == null) {
            throw new IllegalArgumentException(
                    "La date du rendez-vous est obligatoire."
            );
        }

        if (rdv.getDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "La date du rendez-vous ne peut pas être dans le passé."
            );
        }

        if (rdv.getHeure() == null) {
            throw new IllegalArgumentException(
                    "L'heure du rendez-vous est obligatoire."
            );
        }

        if (rdv.getIdSecretaire() == null
                || rdv.getIdSecretaire() <= 0) {
            throw new IllegalArgumentException(
                    "L'identifiant de la secrétaire est obligatoire."
            );
        }

        if (rdv.getIdMedecin() == null
                || rdv.getIdMedecin() <= 0) {
            throw new IllegalArgumentException(
                    "L'identifiant du médecin est obligatoire."
            );
        }

        if (rdv.getIdDm() == null || rdv.getIdDm() <= 0) {
            throw new IllegalArgumentException(
                    "L'identifiant du dossier médical est obligatoire."
            );
        }

        if (rdv.getMotif() != null) {
            rdv.setMotif(rdv.getMotif().trim());
        }
    }
}
