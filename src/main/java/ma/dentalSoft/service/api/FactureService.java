package ma.dentalSoft.service.api;

import java.util.List;
import java.util.Optional;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.dto.FactureCreateDTO;

/**
 * Contrat de la couche Service pour le module Facturation, Paiements & Caisse.
 */
public interface FactureService {

    List<Facture> findAll();

    Facture findById(Long idFacture);

    Optional<Facture> findByConsultationId(Long idConsultation);

    Facture creerFacture(FactureCreateDTO request);
}
