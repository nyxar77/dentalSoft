
package ma.dentalSoft.service.impl;

import java.util.Comparator;
import java.time.LocalDate;
import java.util.List;

import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutRDV;
import ma.dentalSoft.repository.api.RDVRepository;
import ma.dentalSoft.service.api.DisponibiliteService;
import ma.dentalSoft.service.api.RDVService;

public class RDVServiceImpl implements RDVService {

    private final RDVRepository rdvRepository;
    private final DisponibiliteService disponibiliteService;


    public RDVServiceImpl(RDVRepository rdvRepository) {
        this(
                rdvRepository,
                new DisponibiliteServiceImpl(rdvRepository)
        );
    }


    public RDVServiceImpl(
            RDVRepository rdvRepository,
            DisponibiliteService disponibiliteService
    ) {
        if (rdvRepository == null) {
            throw new IllegalArgumentException(
                    "Le repository des rendez-vous ne peut pas être null."
            );
        }

        if (disponibiliteService == null) {
            throw new IllegalArgumentException(
                    "Le service de disponibilité ne peut pas être null."
            );
        }

        this.rdvRepository = rdvRepository;
        this.disponibiliteService = disponibiliteService;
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

        if (rdv.getStatut() == null) {
            rdv.setStatut(StatutRDV.PLANIFIE);
        } else if (rdv.getStatut() != StatutRDV.PLANIFIE) {
            throw new IllegalArgumentException(
                    "Un nouveau rendez-vous doit avoir le statut PLANIFIE."
            );
        }

        boolean disponible =
                disponibiliteService.verifierDisponibilite(
                        rdv.getIdMedecin(),
                        rdv.getDate(),
                        rdv.getHeure()
                );

        if (!disponible) {
            throw new IllegalStateException(
                    "Le médecin possède déjà un rendez-vous "
                            + "à cette date et à cette heure."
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

        if (ancienRdv.getStatut() == StatutRDV.ANNULE
                || ancienRdv.getStatut() == StatutRDV.TERMINE) {
            throw new IllegalStateException(
                    "Impossible de modifier un rendez-vous annulé ou terminé."
            );
        }

        validerRendezVous(rdv);

        boolean conflit =
                rdvRepository.existeAutreRendezVousPourMedecin(
                        rdv.getIdMedecin(),
                        rdv.getDate(),
                        rdv.getHeure(),
                        rdv.getIdRdv()
                );

        if (conflit) {
            throw new IllegalStateException(
                    "Le médecin possède déjà un autre rendez-vous "
                            + "à cette date et à cette heure."
            );
        }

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

    @Override
    public List<RDV> findByDate(LocalDate date) {

        if (date == null) {
            throw new IllegalArgumentException(
                    "La date de l'agenda est obligatoire."
            );
        }

        List<RDV> rendezVous = rdvRepository.findByDate(date);

        rendezVous.sort(
                Comparator.comparing(RDV::getHeure)
        );

        return rendezVous;
    }

    @Override
    public List<RDV> findByPeriod(
            LocalDate dateDebut,
            LocalDate dateFin
    ) {

        if (dateDebut == null || dateFin == null) {
            throw new IllegalArgumentException(
                    "Les dates de début et de fin sont obligatoires."
            );
        }

        if (dateDebut.isAfter(dateFin)) {
            throw new IllegalArgumentException(
                    "La date de début doit précéder la date de fin."
            );
        }

        List<RDV> rendezVous =
                rdvRepository.findByPeriod(dateDebut, dateFin);

        rendezVous.sort(
                Comparator.comparing(RDV::getDate)
                        .thenComparing(RDV::getHeure)
        );

        return rendezVous;
    }

    @Override
    public List<RDV> findByMedecin(Long idMedecin) {

        if (idMedecin == null || idMedecin <= 0) {
            throw new IllegalArgumentException(
                    "L'identifiant du médecin est invalide."
            );
        }

        List<RDV> rendezVous =
                rdvRepository.findByMedecin(idMedecin);

        rendezVous.sort(
                Comparator.comparing(RDV::getDate)
                        .thenComparing(RDV::getHeure)
        );

        return rendezVous;
    }

    @Override
    public List<RDV> findByStatut(StatutRDV statut) {

        if (statut == null) {
            throw new IllegalArgumentException(
                    "Le statut du rendez-vous est obligatoire."
            );
        }

        List<RDV> rendezVous =
                rdvRepository.findByStatut(statut);

        rendezVous.sort(
                Comparator.comparing(RDV::getDate)
                        .thenComparing(RDV::getHeure)
        );

        return rendezVous;
    }

}
