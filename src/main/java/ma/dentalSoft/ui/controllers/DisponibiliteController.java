
package ma.dentalSoft.ui.controllers;

import java.time.LocalDate;
import java.time.LocalTime;

import lombok.AllArgsConstructor;

import ma.dentalSoft.service.api.DisponibiliteService;

@AllArgsConstructor
public class DisponibiliteController {

    private final DisponibiliteService disponibiliteService;


    public boolean verifierDisponibilite(
            Long idMedecin,
            LocalDate date,
            LocalTime heure
    ) {
        return disponibiliteService.verifierDisponibilite(
                idMedecin,
                date,
                heure
        );
    }
}
