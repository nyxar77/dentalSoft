
package ma.dentalSoft.service.impl;

import java.time.LocalDate;
import java.time.LocalTime;

import ma.dentalSoft.repository.api.RDVRepository;
import ma.dentalSoft.service.api.DisponibiliteService;

public class DisponibiliteServiceImpl implements DisponibiliteService {

    private final RDVRepository rdvRepository;

    public DisponibiliteServiceImpl(RDVRepository rdvRepository) {
        if (rdvRepository == null) {
            throw new IllegalArgumentException(
                    "Le repository des rendez-vous ne peut pas être null."
            );
        }

        this.rdvRepository = rdvRepository;
    }

    @Override
    public boolean verifierDisponibilite(
            Long idMedecin,
            LocalDate date,
            LocalTime heure
    ) {
        if (idMedecin == null || idMedecin <= 0) {
            throw new IllegalArgumentException(
                    "L'identifiant du médecin est invalide."
            );
        }

        if (date == null) {
            throw new IllegalArgumentException(
                    "La date du rendez-vous est obligatoire."
            );
        }

        if (heure == null) {
            throw new IllegalArgumentException(
                    "L'heure du rendez-vous est obligatoire."
            );
        }

        if (date.isBefore(LocalDate.now())) {
            return false;
        }


        return !rdvRepository.existeRendezVousPourMedecin(
                idMedecin,
                date,
                heure
        );
    }
}
