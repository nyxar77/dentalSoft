package ma.dentalSoft.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.domain.LigneConsultation;
import ma.dentalSoft.domain.Patient;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.domain.StatutFacture;
import ma.dentalSoft.dto.CaisseSummaryDTO;
import ma.dentalSoft.dto.FactureCreateDTO;
import ma.dentalSoft.dto.FactureDetailsDTO;
import ma.dentalSoft.dto.PaiementDTO;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.repository.api.ConsultationRepo;
import ma.dentalSoft.repository.api.FactureRepo;
import ma.dentalSoft.repository.api.LigneConsultationRepo;
import ma.dentalSoft.repository.api.PatientRepo;
import ma.dentalSoft.service.api.FactureService;
import ma.dentalSoft.service.export.FacturePdfExporter;
import ma.dentalSoft.service.shared.transaction.JdbcTransactionManager;
import ma.dentalSoft.service.shared.transaction.TransactionCallback;
import ma.dentalSoft.service.validation.FactureValidator;

/**
 * Implémentation complète (Sprint 1 + Sprint 2) du service de facturation, paiements et caisse.
 */
public final class FactureServiceImpl implements FactureService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final FactureRepo factureRepo;
    private final ConsultationRepo consultationRepo;
    private final LigneConsultationRepo ligneConsultationRepo;
    private final PatientRepo patientRepo;
    private final JdbcTransactionManager transactionManager;

    /**
     * Constructeur minimal (compatibilité tests isolés Sprint 1).
     */
    public FactureServiceImpl(FactureRepo factureRepo) {
        this(factureRepo, null, null, null, null);
    }

    /**
     * Constructeur complet assemblé par {@code ApplicationContext} (Sprint 2).
     */
    public FactureServiceImpl(
            FactureRepo factureRepo,
            ConsultationRepo consultationRepo,
            LigneConsultationRepo ligneConsultationRepo,
            PatientRepo patientRepo,
            JdbcTransactionManager transactionManager) {
        this.factureRepo = Objects.requireNonNull(factureRepo, "Le repository des factures ne peut pas être null");
        this.consultationRepo = consultationRepo;
        this.ligneConsultationRepo = ligneConsultationRepo;
        this.patientRepo = patientRepo;
        this.transactionManager = transactionManager;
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
    public List<Facture> findByStatut(StatutFacture statut) {
        if (statut == null) {
            return findAll();
        }
        return factureRepo.findByStatut(statut);
    }

    @Override
    public List<Facture> findImpayees() {
        return factureRepo.findImpayees();
    }

    @Override
    public List<Facture> findByPeriode(LocalDate dateDebut, LocalDate dateFin) {
        if (dateDebut != null && dateFin != null && dateDebut.isAfter(dateFin)) {
            throw new IllegalArgumentException("La date de début ne peut pas être postérieure à la date de fin");
        }
        if (dateDebut == null || dateFin == null) {
            return findAll();
        }
        return factureRepo.findByDateBetween(dateDebut, dateFin);
    }

    @Override
    public Facture creerFacture(FactureCreateDTO request) {
        FactureValidator.validateCreation(request);

        return inTransaction(() -> {
            if (factureRepo.findByConsultationId(request.idConsultation()).isPresent()) {
                throw new IllegalStateException(
                        "Une facture existe déjà pour la consultation " + request.idConsultation());
            }

            var dateFacture = request.date() != null ? request.date() : LocalDate.now();
            var montantTotal = normalizeMoney(request.montantTotal());
            var montantPayeInitial = ZERO;
            var statutInitial = FactureValidator.determinerStatut(montantTotal, montantPayeInitial);

            var facture = Facture.builder()
                    .idConsultation(request.idConsultation())
                    .montantTotal(montantTotal)
                    .montantPaye(montantPayeInitial)
                    .date(dateFacture)
                    .statut(statutInitial != null ? statutInitial : StatutFacture.NON_PAYEE)
                    .build();

            return factureRepo.save(facture);
        });
    }

    @Override
    public Facture genererFactureDepuisConsultation(Long idConsultation) {
        if (idConsultation == null || idConsultation <= 0) {
            throw new IllegalArgumentException("L'identifiant de la consultation est invalide");
        }
        if (consultationRepo == null || ligneConsultationRepo == null) {
            throw new IllegalStateException(
                    "Les repositories de consultation ne sont pas configurés pour le calcul automatique");
        }

        return inTransaction(() -> {
            Consultation consultation = consultationRepo.findById(idConsultation);
            if (consultation == null) {
                throw new IllegalArgumentException("Consultation introuvable : " + idConsultation);
            }
            if (consultation.getStatut() == StatutConsultation.ANNULEE) {
                throw new IllegalStateException(
                        "Impossible de facturer une consultation annulée (#" + idConsultation + ")");
            }
            if (factureRepo.findByConsultationId(idConsultation).isPresent()) {
                throw new IllegalStateException(
                        "Une facture existe déjà pour la consultation " + idConsultation);
            }

            BigDecimal montantTotal = sumLignes(ligneConsultationRepo.findByConsultation(idConsultation));
            FactureValidator.validateMontants(montantTotal, ZERO);

            Facture facture = Facture.builder()
                    .idConsultation(idConsultation)
                    .montantTotal(montantTotal)
                    .montantPaye(ZERO)
                    .date(LocalDate.now())
                    .statut(FactureValidator.determinerStatut(montantTotal, ZERO))
                    .build();

            return factureRepo.save(facture);
        });
    }

    @Override
    public BigDecimal calculerMontantConsultation(Long idConsultation) {
        if (idConsultation == null || idConsultation <= 0) {
            throw new IllegalArgumentException("L'identifiant de la consultation est invalide");
        }
        if (ligneConsultationRepo == null) {
            return ZERO;
        }
        return sumLignes(ligneConsultationRepo.findByConsultation(idConsultation));
    }

    @Override
    public Facture enregistrerPaiement(PaiementDTO paiement) {
        FactureValidator.validatePaiementRequest(paiement);

        return inTransaction(() -> {
            Facture facture = factureRepo.findById(paiement.idFacture());
            if (facture == null) {
                throw new IllegalArgumentException("Facture introuvable : " + paiement.idFacture());
            }

            BigDecimal montantTotal = normalizeMoney(facture.getMontantTotal());
            BigDecimal montantPayeActuel = normalizeMoney(facture.getMontantPaye());
            BigDecimal resteActuel = montantTotal.subtract(montantPayeActuel);

            if (facture.getStatut() == StatutFacture.PAYEE || resteActuel.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalStateException(
                        "La facture #" + facture.getId() + " est déjà entièrement payée");
            }

            BigDecimal versement = normalizeMoney(paiement.montant());
            BigDecimal nouveauMontantPaye = montantPayeActuel.add(versement);
            StatutFacture nouveauStatut = FactureValidator.determinerStatut(montantTotal, nouveauMontantPaye);

            facture.setMontantTotal(montantTotal);
            facture.setMontantPaye(nouveauMontantPaye);
            facture.setStatut(nouveauStatut);

            boolean updated = factureRepo.update(facture);
            if (!updated) {
                throw new ServiceException(
                        "Échec de la mise à jour du paiement pour la facture #" + facture.getId());
            }

            return facture;
        });
    }

    @Override
    public CaisseSummaryDTO calculerResumeCaisse() {
        return summarize(findAll());
    }

    @Override
    public CaisseSummaryDTO calculerResumeCaisse(LocalDate dateDebut, LocalDate dateFin) {
        return summarize(findByPeriode(dateDebut, dateFin));
    }

    @Override
    public FactureDetailsDTO getFactureDetails(Long idFacture) {
        if (idFacture == null || idFacture <= 0) {
            throw new IllegalArgumentException("L'identifiant de la facture est invalide");
        }
        Facture facture = factureRepo.findById(idFacture);
        if (facture == null) {
            throw new IllegalArgumentException("Facture introuvable : " + idFacture);
        }

        Consultation consultation = null;
        Patient patient = null;
        List<LigneConsultation> lignes = List.of();

        if (facture.getIdConsultation() != null) {
            if (consultationRepo != null) {
                consultation = consultationRepo.findById(facture.getIdConsultation());
            }
            if (ligneConsultationRepo != null) {
                List<LigneConsultation> loaded = ligneConsultationRepo.findByConsultation(facture.getIdConsultation());
                lignes = loaded == null ? List.of() : loaded;
            }
            if (consultation != null && consultation.getIdPatient() != null && patientRepo != null) {
                patient = patientRepo.findById(consultation.getIdPatient());
            }
        }

        return new FactureDetailsDTO(facture, consultation, patient, lignes);
    }

    @Override
    public List<Consultation> findConsultationsFacturables() {
        if (consultationRepo == null) {
            return List.of();
        }
        Set<Long> billedConsultationIds = factureRepo.findAll().stream()
                .map(Facture::getIdConsultation)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return consultationRepo.findAll().stream()
                .filter(c -> c.getIdConsultation() != null)
                .filter(c -> c.getStatut() != StatutConsultation.ANNULEE)
                .filter(c -> !billedConsultationIds.contains(c.getIdConsultation()))
                .toList();
    }

    @Override
    public Path exporterFacturePdf(Long idFacture, Path destinationPath) {
        FactureDetailsDTO details = getFactureDetails(idFacture);
        return FacturePdfExporter.export(details, destinationPath);
    }

    private <T> T inTransaction(TransactionCallback<T> action) {
        if (transactionManager == null) {
            try {
                return action.execute();
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new ServiceException("Erreur lors de l'opération de facturation", e);
            }
        }

        try {
            return transactionManager.execute(action);
        } catch (ServiceException e) {
            if (e.getCause() instanceof IllegalArgumentException iae) {
                throw iae;
            }
            if (e.getCause() instanceof IllegalStateException ise) {
                throw ise;
            }
            throw e;
        }
    }

    private static BigDecimal sumLignes(List<LigneConsultation> lignes) {
        if (lignes == null || lignes.isEmpty()) {
            return ZERO;
        }
        BigDecimal total = ZERO;
        for (LigneConsultation ligne : lignes) {
            if (ligne != null && ligne.getMontantLigne() != null) {
                total = total.add(ligne.getMontantLigne());
            }
        }
        return normalizeMoney(total);
    }

    private static CaisseSummaryDTO summarize(List<Facture> factures) {
        int payees = 0;
        int partielles = 0;
        int nonPayees = 0;
        BigDecimal totalFacture = ZERO;
        BigDecimal totalEncaisse = ZERO;
        BigDecimal totalReste = ZERO;

        if (factures != null) {
            for (Facture f : factures) {
                if (f == null) {
                    continue;
                }
                BigDecimal total = normalizeMoney(f.getMontantTotal());
                BigDecimal paye = normalizeMoney(f.getMontantPaye());
                BigDecimal reste = normalizeMoney(f.getResteAPayer());

                totalFacture = totalFacture.add(total);
                totalEncaisse = totalEncaisse.add(paye);
                totalReste = totalReste.add(reste);

                StatutFacture statut = f.getStatut();
                if (statut == StatutFacture.PAYEE) {
                    payees++;
                } else if (statut == StatutFacture.PARTIELLE) {
                    partielles++;
                } else {
                    nonPayees++;
                }
            }
        }

        int count = payees + partielles + nonPayees;
        return new CaisseSummaryDTO(
                count,
                payees,
                partielles,
                nonPayees,
                normalizeMoney(totalFacture),
                normalizeMoney(totalEncaisse),
                normalizeMoney(totalReste));
    }

    private static BigDecimal normalizeMoney(BigDecimal value) {
        return value == null ? ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }
}
