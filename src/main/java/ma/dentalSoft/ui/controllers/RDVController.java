
package ma.dentalSoft.ui.controllers;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;

import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.service.api.RDVService;

@Data
@AllArgsConstructor
public class RDVController {

    private final RDVService service;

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
}
