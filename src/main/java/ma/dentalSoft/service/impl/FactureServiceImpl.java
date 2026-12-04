package ma.dentalSoft.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.domain.StatutFacture;
import ma.dentalSoft.dto.FactureCreateDTO;
import ma.dentalSoft.repository.api.FactureRepo;
import ma.dentalSoft.service.api.FactureService;
import ma.dentalSoft.service.validation.FactureValidator;

/**
 * Première implémentation du service de facturation (Semaine 1 : création et consultation).
 */
public final class FactureServiceImpl implements FactureService {

    private final FactureRepo factureRepo;

    public FactureServiceImpl(FactureRepo factureRepo) {
        this.factureRepo = Objects.requireNonNull(factureRepo, "Le repository des factures ne peut pas être null");
    }

    @Override
    public List<Facture> findAll() {
        return factureRepo.findAll();
    }

    @Override
    public Facture findById(Long idFacture) {
        return factureRepo.findById(idFacture);
    }

    @Override
    public Optional<Facture> findByConsultationId(Long idConsultation) {
        return factureRepo.findByConsultationId(idConsultation);
    }

    @Override
    public Facture creerFacture(FactureCreateDTO request) {
        FactureValidator.validateCreation(request);

        if (factureRepo.findByConsultationId(request.idConsultation()).isPresent()) {
            throw new IllegalStateException(
                    "Une facture existe déjà pour la consultation " + request.idConsultation());
        }

        var dateFacture = request.date() != null ? request.date() : LocalDate.now();
        var montantPayeInitial = BigDecimal.ZERO;
        var statutInitial = FactureValidator.determinerStatut(request.montantTotal(), montantPayeInitial);

        var facture = Facture.builder()
                .idConsultation(request.idConsultation())
                .montantTotal(request.montantTotal())
                .montantPaye(montantPayeInitial)
                .date(dateFacture)
                .statut(statutInitial != null ? statutInitial : StatutFacture.NON_PAYEE)
                .build();

        return factureRepo.save(facture);
    }
}
