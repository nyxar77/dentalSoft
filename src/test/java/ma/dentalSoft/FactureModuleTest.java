package ma.dentalSoft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import ma.dentalSoft.domain.Facture;
import ma.dentalSoft.domain.StatutFacture;
import ma.dentalSoft.dto.FactureCreateDTO;
import ma.dentalSoft.dto.PaiementDTO;
import ma.dentalSoft.repository.api.FactureRepo;
import ma.dentalSoft.service.impl.FactureServiceImpl;
import ma.dentalSoft.service.validation.FactureValidator;
import ma.dentalSoft.ui.controllers.FactureController;
import org.junit.jupiter.api.Test;

class FactureModuleTest {

    @Test
    void computesResteAPayerAndDeterminesStatutCorrectly() {
        var total = new BigDecimal("500.00");

        assertEquals(StatutFacture.NON_PAYEE, FactureValidator.determinerStatut(total, BigDecimal.ZERO));
        assertEquals(StatutFacture.PARTIELLE, FactureValidator.determinerStatut(total, new BigDecimal("200.00")));
        assertEquals(StatutFacture.PAYEE, FactureValidator.determinerStatut(total, new BigDecimal("500.00")));

        var facture = Facture.builder()
                .id(1L)
                .montantTotal(total)
                .montantPaye(new BigDecimal("150.00"))
                .date(LocalDate.of(2026, 12, 4))
                .statut(StatutFacture.PARTIELLE)
                .idConsultation(10L)
                .build();

        assertEquals(new BigDecimal("350.00"), facture.getResteAPayer());
    }

    @Test
    void rejectsOverpaymentAndInvalidPaiementAmounts() {
        assertThrows(
                IllegalArgumentException.class,
                () -> FactureValidator.validateMontants(new BigDecimal("300.00"), new BigDecimal("350.00"))
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> FactureValidator.validatePaiementRequest(new PaiementDTO(1L, BigDecimal.ZERO))
        );
    }

    @Test
    void createsFactureAndPreventsDuplicateConsultationBilling() {
        var repo = new InMemoryFactureRepo();
        var service = new FactureServiceImpl(repo);
        var controller = new FactureController(service);

        var created = controller.creerFacture(
                new FactureCreateDTO(42L, new BigDecimal("800.00"), LocalDate.of(2026, 12, 4))
        );

        assertNotNull(created.getId());
        assertEquals(StatutFacture.NON_PAYEE, created.getStatut());
        assertEquals(new BigDecimal("800.00"), created.getResteAPayer());
        assertEquals(1, controller.listerFactures().size());

        assertThrows(
                IllegalStateException.class,
                () -> controller.creerFacture(
                        new FactureCreateDTO(42L, new BigDecimal("800.00"), LocalDate.of(2026, 12, 4))
                )
        );
    }

    private static final class InMemoryFactureRepo implements FactureRepo {
        private final Map<Long, Facture> store = new LinkedHashMap<>();
        private long sequence = 1L;

        @Override
        public List<Facture> findAll() {
            return new ArrayList<>(store.values());
        }

        @Override
        public Facture findById(Long identity) {
            return store.get(identity);
        }

        @Override
        public Optional<Facture> findByConsultationId(Long idConsultation) {
            return store.values().stream()
                    .filter(f -> idConsultation.equals(f.getIdConsultation()))
                    .findFirst();
        }

        @Override
        public Facture save(Facture newElement) {
            newElement.setId(sequence++);
            store.put(newElement.getId(), newElement);
            return newElement;
        }

        @Override
        public boolean update(Facture newValuesElement) {
            if (newValuesElement == null || !store.containsKey(newValuesElement.getId())) {
                return false;
            }
            store.put(newValuesElement.getId(), newValuesElement);
            return true;
        }

        @Override
        public boolean delete(Facture element) {
            return element != null && deleteById(element.getId());
        }

        @Override
        public boolean deleteById(Long identity) {
            return store.remove(identity) != null;
        }
    }
}
