
package ma.dentalSoft.ui.controllers;

import java.time.LocalDate;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;

import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutRDV;
import ma.dentalSoft.service.api.RDVService;

@Data
@AllArgsConstructor
public class RDVController {

    private final RDVService service;

    // Gestion classique des rendez-vous

    public List<RDV> getAllRDV() {
        return service.findAll();
    }

    public RDV findById(Long idRdv) {
        return service.findById(idRdv);
    }

    public RDV save(RDV rdv) {
        return service.creerRendezVous(rdv);
    }

    public boolean update(RDV rdv) {
        return service.modifierRendezVous(rdv);
    }

    public boolean confirmer(Long idRdv) {
        return service.confirmerRendezVous(idRdv);
    }

    public boolean annuler(Long idRdv) {
        return service.annulerRendezVous(idRdv);
    }

    // Consultation de l'Agenda

    public List<RDV> findByDate(LocalDate date) {
        return service.findByDate(date);
    }

    public List<RDV> findByPeriod(LocalDate dateDebut, LocalDate dateFin) {
        return service.findByPeriod(dateDebut, dateFin);
    }

    public List<RDV> findByMedecin(Long idMedecin) {
        return service.findByMedecin(idMedecin);
    }

    public List<RDV> findByStatut(StatutRDV statut) {
        return service.findByStatut(statut);
    }
}
