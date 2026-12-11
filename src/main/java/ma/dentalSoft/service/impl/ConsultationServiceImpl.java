package ma.dentalSoft.service.impl;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ma.dentalSoft.domain.Acte;
import ma.dentalSoft.domain.Consultation;
import ma.dentalSoft.domain.LigneConsultation;
import ma.dentalSoft.domain.RDV;
import ma.dentalSoft.domain.StatutConsultation;
import ma.dentalSoft.domain.StatutRDV;
import ma.dentalSoft.dto.ConsultationDetailsDto;
import ma.dentalSoft.dto.ConsultationDtoMapper;
import ma.dentalSoft.dto.ConsultationStartRequest;
import ma.dentalSoft.dto.ConsultationSummaryDto;
import ma.dentalSoft.dto.ConsultationUpdateRequest;
import ma.dentalSoft.dto.LigneConsultationRequest;
import ma.dentalSoft.dto.RdvDisponibleDto;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.repository.api.ActeRepo;
import ma.dentalSoft.repository.api.ConsultationRepo;
import ma.dentalSoft.repository.api.LigneConsultationRepo;
import ma.dentalSoft.repository.api.RDVRepo;
import ma.dentalSoft.service.api.ConsultationService;
import ma.dentalSoft.service.validation.ConsultationValidator;

/**
 * Workflow consultation + lien RDV (liste disponibles, démarrage, TERMINE à la clôture).
 */
public class ConsultationServiceImpl implements ConsultationService {

    private final ConsultationRepo consultationRepo;
    private final LigneConsultationRepo ligneRepo;
    private final ActeRepo acteRepo;
    private final RDVRepo rdvRepo;
    private final Connection connection;

    public ConsultationServiceImpl(
            ConsultationRepo consultationRepo,
            LigneConsultationRepo ligneRepo,
            ActeRepo acteRepo,
            RDVRepo rdvRepo,
            Connection connection
    ) {
        this.consultationRepo = consultationRepo;
        this.ligneRepo = ligneRepo;
        this.acteRepo = acteRepo;
        this.rdvRepo = rdvRepo;
        this.connection = connection;
    }

    /** Compatibilité tests sans RDV / sans connexion. */
    public ConsultationServiceImpl(
            ConsultationRepo consultationRepo,
            LigneConsultationRepo ligneRepo,
            ActeRepo acteRepo
    ) {
        this(consultationRepo, ligneRepo, acteRepo, null, null);
    }

    public ConsultationServiceImpl(
            ConsultationRepo consultationRepo,
            LigneConsultationRepo ligneRepo,
            ActeRepo acteRepo,
            Connection connection
    ) {
        this(consultationRepo, ligneRepo, acteRepo, null, connection);
    }

    @Override
    public ConsultationDetailsDto findById(Long idConsultation) {
        return ConsultationDtoMapper.toDetails(requireConsultation(idConsultation));
    }

    @Override
    public List<ConsultationSummaryDto> findByPatient(Long idPatient) {
        if (idPatient == null) {
            throw new ServiceException("L'identifiant du patient est obligatoire");
        }
        return consultationRepo.findByPatient(idPatient).stream()
                .map(ConsultationDtoMapper::toSummary)
                .toList();
    }

    @Override
    public List<ConsultationSummaryDto> findByMedecin(Long idMedecin) {
        if (idMedecin == null) {
            throw new ServiceException("L'identifiant du médecin est obligatoire");
        }
        return consultationRepo.findByMedecin(idMedecin).stream()
                .map(ConsultationDtoMapper::toSummary)
                .toList();
    }

    @Override
    public List<ConsultationSummaryDto> findByStatut(StatutConsultation statut) {
        if (statut == null) {
            throw new ServiceException("Le statut est obligatoire");
        }
        return consultationRepo.findByStatut(statut).stream()
                .map(ConsultationDtoMapper::toSummary)
                .toList();
    }

    @Override
    public List<RdvDisponibleDto> listRdvDisponibles(Long idMedecin) {
        if (rdvRepo == null) {
            return List.of();
        }
        // Inclut les RDV jusqu'à aujourd'hui + un peu de marge (agenda du jour / en retard)
        return rdvRepo.findDisponiblesPourConsultation(idMedecin, LocalDate.now().plusDays(30))
                .stream()
                .map(r -> new RdvDisponibleDto(
                        r.getIdRdv(),
                        r.getDate(),
                        r.getHeure(),
                        r.getMotif(),
                        r.getStatut(),
                        r.getIdMedecin(),
                        r.getIdDm(),
                        r.getIdPatient()))
                .toList();
    }

    @Override
    public ConsultationDetailsDto startFromRdv(ConsultationStartRequest request) {
        return inTransaction(() -> {
            Long idRdv = request == null ? null : request.idRdv();
            Long idPatient = request == null ? null : request.idPatient();
            Long idMedecin = request == null ? null : request.idMedecin();
            String note = request == null ? null : request.noteMedecin();

            if (idRdv != null) {
                if (rdvRepo == null) {
                    throw new ServiceException(
                            "Le module RDV n'est pas disponible pour démarrer depuis un rendez-vous");
                }
                RDV rdv = rdvRepo.findById(idRdv);
                if (rdv == null) {
                    throw new ServiceException("Rendez-vous introuvable : " + idRdv);
                }
                if (rdv.getStatut() == StatutRDV.ANNULE || rdv.getStatut() == StatutRDV.TERMINE) {
                    throw new ServiceException(
                            "Impossible de démarrer une consultation sur un RDV "
                                    + rdv.getStatut().name().toLowerCase());
                }
                var existing = consultationRepo.findByRdv(idRdv);
                if (existing != null) {
                    throw new ServiceException(
                            "Une consultation existe déjà pour le rendez-vous " + idRdv);
                }

                // Résoudre patient via jointure si besoin
                if (idPatient == null) {
                    var dispos = rdvRepo.findDisponiblesPourConsultation(rdv.getIdMedecin(), null);
                    idPatient = dispos.stream()
                            .filter(r -> idRdv.equals(r.getIdRdv()))
                            .map(RDV::getIdPatient)
                            .findFirst()
                            .orElse(null);
                }
                if (idPatient == null) {
                    throw new ServiceException(
                            "Impossible de déterminer le patient pour le RDV " + idRdv
                                    + " (dossier médical manquant)");
                }
                if (idMedecin == null) {
                    idMedecin = rdv.getIdMedecin();
                }
            } else {
                ConsultationValidator.validateStart(
                        new ConsultationStartRequest(null, idPatient, idMedecin, note));
            }

            if (idPatient == null || idMedecin == null) {
                throw new ServiceException("Patient et médecin sont obligatoires pour démarrer");
            }

            var consultation = new Consultation(idPatient, idMedecin);
            consultation.setIdRdv(idRdv);
            consultation.setNoteMedecin(note);
            consultation.setDateConsultation(LocalDateTime.now());
            consultation.setStatut(StatutConsultation.EN_COURS);

            var saved = consultationRepo.save(consultation);
            return ConsultationDtoMapper.toDetails(saved);
        });
    }

    @Override
    public ConsultationDetailsDto addLigne(Long idConsultation, LigneConsultationRequest request) {
        ConsultationValidator.validateLigne(request);

        return inTransaction(() -> {
            var consultation = requireConsultation(idConsultation);
            ConsultationValidator.requireEnCours(consultation.getStatut(), "ajouter une ligne à");

            Acte acte = requireActeActif(request.idActe());

            BigDecimal prix = request.prixPatient() != null
                    ? request.prixPatient()
                    : acte.getPrixDeBase();
            if (prix == null || prix.compareTo(BigDecimal.ZERO) < 0) {
                throw new ServiceException("Le prix patient doit être positif ou nul");
            }

            int quantite = request.quantite() == null || request.quantite() < 1 ? 1 : request.quantite();

            var ligne = new LigneConsultation();
            ligne.setIdConsultation(idConsultation);
            ligne.setIdActe(acte.getIdActe());
            ligne.setNumDent(request.numDent());
            ligne.setPrixPatient(prix);
            ligne.setQuantite(quantite);
            ligne.setActe(acte);

            ligneRepo.save(ligne);
            return ConsultationDtoMapper.toDetails(requireConsultation(idConsultation));
        });
    }

    @Override
    public ConsultationDetailsDto removeLigne(Long idConsultation, Long idLigne) {
        if (idLigne == null) {
            throw new ServiceException("L'identifiant de la ligne est obligatoire");
        }
        return inTransaction(() -> {
            var consultation = requireConsultation(idConsultation);
            ConsultationValidator.requireEnCours(consultation.getStatut(), "supprimer une ligne de");

            boolean found = consultation.getLignes().stream()
                    .anyMatch(l -> idLigne.equals(l.getIdLigne()));
            if (!found) {
                throw new ServiceException(
                        "La ligne " + idLigne + " n'appartient pas à la consultation " + idConsultation);
            }

            if (!ligneRepo.deleteById(idLigne)) {
                throw new ServiceException("Échec de la suppression de la ligne " + idLigne);
            }
            return ConsultationDtoMapper.toDetails(requireConsultation(idConsultation));
        });
    }

    @Override
    public ConsultationDetailsDto update(ConsultationUpdateRequest request) {
        if (request == null || request.idConsultation() == null) {
            throw new ServiceException("L'identifiant de la consultation est obligatoire");
        }

        return inTransaction(() -> {
            var consultation = requireConsultation(request.idConsultation());
            ConsultationValidator.requireEnCours(consultation.getStatut(), "modifier");

            if (request.noteMedecin() != null) {
                consultation.setNoteMedecin(request.noteMedecin());
            }
            consultationRepo.update(consultation);

            if (request.lignes() != null) {
                ligneRepo.deleteByConsultation(consultation.getIdConsultation());
                for (LigneConsultationRequest lr : request.lignes()) {
                    ConsultationValidator.validateLigne(lr);
                    Acte acte = requireActeActif(lr.idActe());
                    BigDecimal prix = lr.prixPatient() != null ? lr.prixPatient() : acte.getPrixDeBase();
                    int quantite = lr.quantite() == null || lr.quantite() < 1 ? 1 : lr.quantite();

                    var ligne = new LigneConsultation();
                    ligne.setIdConsultation(consultation.getIdConsultation());
                    ligne.setIdActe(acte.getIdActe());
                    ligne.setNumDent(lr.numDent());
                    ligne.setPrixPatient(prix);
                    ligne.setQuantite(quantite);
                    ligneRepo.save(ligne);
                }
            }
            return ConsultationDtoMapper.toDetails(requireConsultation(request.idConsultation()));
        });
    }

    @Override
    public ConsultationDetailsDto terminer(Long idConsultation) {
        return inTransaction(() -> {
            var consultation = requireConsultation(idConsultation);
            ConsultationValidator.requireEnCours(consultation.getStatut(), "clôturer");
            consultation.setStatut(StatutConsultation.TERMINEE);
            if (!consultationRepo.update(consultation)) {
                throw new ServiceException("Échec de la clôture de la consultation " + idConsultation);
            }

            // Lien RDV : passage à TERMINE dans la même transaction
            if (consultation.getIdRdv() != null && rdvRepo != null) {
                boolean ok = rdvRepo.updateStatut(consultation.getIdRdv(), StatutRDV.TERMINE);
                if (!ok) {
                    throw new ServiceException(
                            "Consultation clôturée mais échec de la mise à jour du RDV "
                                    + consultation.getIdRdv());
                }
            }
            return ConsultationDtoMapper.toDetails(requireConsultation(idConsultation));
        });
    }

    @Override
    public ConsultationDetailsDto annuler(Long idConsultation) {
        return inTransaction(() -> {
            var consultation = requireConsultation(idConsultation);
            ConsultationValidator.requireEnCours(consultation.getStatut(), "annuler");
            consultation.setStatut(StatutConsultation.ANNULEE);
            if (!consultationRepo.update(consultation)) {
                throw new ServiceException("Échec de l'annulation de la consultation " + idConsultation);
            }
            // RDV non forcé à ANNULE ici (choix métier : laisser le secrétariat gérer)
            return ConsultationDtoMapper.toDetails(requireConsultation(idConsultation));
        });
    }

    private Consultation requireConsultation(Long id) {
        if (id == null) {
            throw new ServiceException("L'identifiant de la consultation est obligatoire");
        }
        var consultation = consultationRepo.findById(id);
        if (consultation == null) {
            throw new ServiceException("Consultation introuvable : " + id);
        }
        return consultation;
    }

    private Acte requireActeActif(Long idActe) {
        Acte acte = acteRepo.findById(idActe);
        if (acte == null) {
            throw new ServiceException("Acte introuvable : " + idActe);
        }
        if (Boolean.FALSE.equals(acte.getActif())) {
            throw new ServiceException("L'acte '" + acte.getCode() + "' n'est plus actif");
        }
        return acte;
    }

    private <T> T inTransaction(SqlSupplier<T> work) {
        if (connection == null) {
            try {
                return work.get();
            } catch (ServiceException e) {
                throw e;
            } catch (Exception e) {
                throw new ServiceException("Erreur pendant l'opération de consultation", e);
            }
        }

        boolean previousAutoCommit;
        try {
            previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
        } catch (SQLException e) {
            throw new ServiceException("Impossible de démarrer la transaction", e);
        }

        try {
            T result = work.get();
            connection.commit();
            return result;
        } catch (ServiceException e) {
            safeRollback();
            throw e;
        } catch (Exception e) {
            safeRollback();
            throw new ServiceException("Erreur pendant l'opération de consultation", e);
        } finally {
            try {
                connection.setAutoCommit(previousAutoCommit);
            } catch (SQLException e) {
                System.err.println("Impossible de restaurer autoCommit : " + e.getMessage());
            }
        }
    }

    private void safeRollback() {
        try {
            if (connection != null) {
                connection.rollback();
            }
        } catch (SQLException e) {
            System.err.println("Rollback échoué : " + e.getMessage());
        }
    }

    @FunctionalInterface
    private interface SqlSupplier<T> {
        T get() throws Exception;
    }
}
