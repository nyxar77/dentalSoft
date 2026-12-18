package ma.dentalSoft.service.impl;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;
import ma.dentalSoft.dto.ActeCreateRequest;
import ma.dentalSoft.dto.ActeDetailsDto;
import ma.dentalSoft.dto.ActeSummaryDto;
import ma.dentalSoft.dto.ActeUpdateRequest;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.repository.jdbcMySql.ActeRepoImpl;
import ma.dentalSoft.repository.jdbcMySql.RepositoryTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Scénarios du catalogue des actes (ActeService + ActeValidator), contre MySQL, avec rollback. */
class ActeServiceImplTest extends RepositoryTestSupport {

    private ActeServiceImpl service;

    @BeforeEach
    void init() {
        service = new ActeServiceImpl(new ActeRepoImpl(connection));
    }

    // ------------------------------------------------------------------ helpers

    private String newCode() {
        return ("T" + uniq()).toUpperCase();
    }

    private ActeCreateRequest request(String code, String prix) {
        return new ActeCreateRequest(code, "Acte " + code, "Description", new BigDecimal(prix), 30, true);
    }

    private ActeDetailsDto createActe(String prix) {
        return service.create(request(newCode(), prix));
    }

    private void assertRejected(ActeCreateRequest request, String messageFragment) {
        var ex = assertThrows(ServiceException.class, () -> service.create(request));
        assertTrue(ex.getMessage().contains(messageFragment),
                "message inattendu : " + ex.getMessage());
    }

    // ------------------------------------------------------------------ création

    @Test
    void createStoresActeWithTrimmedUppercaseCode() {
        String code = newCode();
        var created = service.create(request("  " + code.toLowerCase() + "  ", "120.00"));

        assertNotNull(created.idActe());
        assertEquals(code, created.code());
        assertMoney("120.00", created.prixDeBase());
        assertTrue(created.actif());
        assertEquals(code, service.findById(created.idActe()).code());
    }

    @Test
    void createWithoutActifFlagDefaultsToActif() {
        var created = service.create(
                new ActeCreateRequest(newCode(), "Acte sans flag", null, new BigDecimal("80"), null, null));
        assertTrue(created.actif());
    }

    @Test
    void createAcceptsZeroPrice() {
        var created = createActe("0");
        assertMoney("0", created.prixDeBase());
    }

    @Test
    void createRejectsDuplicateCode() {
        String code = newCode();
        service.create(request(code, "100.00"));

        var ex = assertThrows(ServiceException.class, () -> service.create(request(code, "200.00")));
        assertTrue(ex.getMessage().contains("existe déjà"), ex.getMessage());
    }

    @Test
    void createRejectsInvalidData() {
        var ex = assertThrows(ServiceException.class, () -> service.create(null));
        assertNotNull(ex.getMessage());

        assertRejected(new ActeCreateRequest(null, "Libellé", null, BigDecimal.TEN, 30, true), "code");
        assertRejected(new ActeCreateRequest("  ", "Libellé", null, BigDecimal.TEN, 30, true), "code");
        assertRejected(new ActeCreateRequest("X".repeat(31), "Libellé", null, BigDecimal.TEN, 30, true),
                "dépasser");
        assertRejected(new ActeCreateRequest(newCode(), " ", null, BigDecimal.TEN, 30, true), "libellé");
        assertRejected(new ActeCreateRequest(newCode(), "Libellé", null, null, 30, true), "prix");
        assertRejected(new ActeCreateRequest(newCode(), "Libellé", null, new BigDecimal("-1"), 30, true),
                "négatif");
        assertRejected(new ActeCreateRequest(newCode(), "Libellé", null, BigDecimal.TEN, 0, true),
                "durée");
    }

    // ------------------------------------------------------------------ lecture

    @Test
    void findByIdAndFindByCodeReturnTheActe() {
        var created = createActe("150.00");

        assertEquals(created.idActe(), service.findById(created.idActe()).idActe());
        assertEquals(created.idActe(), service.findByCode(created.code()).idActe());
        assertEquals(created.idActe(), service.findByCode("  " + created.code() + " ").idActe());
    }

    @Test
    void findByIdRejectsNullAndUnknownIds() {
        assertThrows(ServiceException.class, () -> service.findById(null));

        var ex = assertThrows(ServiceException.class, () -> service.findById(999_999_999L));
        assertTrue(ex.getMessage().contains("Aucun acte"), ex.getMessage());
    }

    @Test
    void findByCodeRejectsBlankAndUnknownCodes() {
        assertThrows(ServiceException.class, () -> service.findByCode(null));
        assertThrows(ServiceException.class, () -> service.findByCode("   "));
        assertThrows(ServiceException.class, () -> service.findByCode("CODE_INEXISTANT_" + uniq()));
    }

    @Test
    void findActifsExcludesInactiveActes() {
        var actif = createActe("100.00");
        var inactif = service.create(new ActeCreateRequest(
                newCode(), "Acte inactif", null, new BigDecimal("100.00"), 30, false));

        assertTrue(ids(service.findActifs()).contains(actif.idActe()));
        assertFalse(ids(service.findActifs()).contains(inactif.idActe()));
        assertTrue(ids(service.findAll()).contains(actif.idActe()));
        assertTrue(ids(service.findAll()).contains(inactif.idActe()));
    }

    @Test
    void findByLibelleLikeIsCaseInsensitive() {
        String token = "Zq" + uniq();
        var created = service.create(new ActeCreateRequest(
                newCode(), "Pose " + token, null, new BigDecimal("90.00"), 20, true));

        assertTrue(ids(service.findByLibelleLike(token.toLowerCase())).contains(created.idActe()));
        assertTrue(service.findByLibelleLike("introuvable-" + uniq()).isEmpty());
    }

    private List<Long> ids(List<ActeSummaryDto> actes) {
        return actes.stream().map(ActeSummaryDto::idActe).toList();
    }

    // ------------------------------------------------------------------ mise à jour

    @Test
    void updateChangesTheActe() {
        var created = createActe("100.00");
        String newCode = newCode();

        var updated = service.update(new ActeUpdateRequest(
                created.idActe(), newCode, "Nouveau libellé", "Nouvelle description",
                new BigDecimal("175.50"), 45, false));

        assertEquals(newCode, updated.code());
        assertEquals("Nouveau libellé", updated.libelle());
        assertMoney("175.50", updated.prixDeBase());
        assertFalse(updated.actif());

        var reloaded = service.findById(created.idActe());
        assertEquals("Nouveau libellé", reloaded.libelle());
        assertEquals(45, reloaded.dureeEstimeeMin());
        assertFalse(reloaded.actif());
    }

    @Test
    void updateKeepingItsOwnCodeIsAllowed() {
        var created = createActe("100.00");

        var updated = service.update(new ActeUpdateRequest(
                created.idActe(), created.code(), "Libellé modifié", null,
                new BigDecimal("110.00"), 30, true));

        assertEquals(created.code(), updated.code());
        assertEquals("Libellé modifié", updated.libelle());
    }

    @Test
    void updateRejectsTheCodeOfAnotherActe() {
        var first = createActe("100.00");
        var second = createActe("200.00");

        var ex = assertThrows(ServiceException.class, () -> service.update(new ActeUpdateRequest(
                second.idActe(), first.code(), "Libellé", null, new BigDecimal("200.00"), 30, true)));
        assertTrue(ex.getMessage().contains("déjà"), ex.getMessage());
        assertEquals(second.code(), service.findById(second.idActe()).code());
    }

    @Test
    void updateRejectsMissingOrUnknownId() {
        assertThrows(ServiceException.class, () -> service.update(null));
        assertThrows(ServiceException.class, () -> service.update(new ActeUpdateRequest(
                null, newCode(), "Libellé", null, BigDecimal.TEN, 30, true)));
        assertThrows(ServiceException.class, () -> service.update(new ActeUpdateRequest(
                999_999_999L, newCode(), "Libellé", null, BigDecimal.TEN, 30, true)));
    }

    @Test
    void updateRejectsNegativePrice() {
        var created = createActe("100.00");

        assertThrows(ServiceException.class, () -> service.update(new ActeUpdateRequest(
                created.idActe(), created.code(), "Libellé", null, new BigDecimal("-5"), 30, true)));
        assertMoney("100.00", service.findById(created.idActe()).prixDeBase());
    }

    // ------------------------------------------------------------------ suppression

    @Test
    void deleteRemovesTheActe() {
        var created = createActe("100.00");

        assertTrue(service.deleteById(created.idActe()));
        assertThrows(ServiceException.class, () -> service.findById(created.idActe()));
    }

    @Test
    void deleteRejectsNullAndUnknownIds() {
        assertThrows(ServiceException.class, () -> service.deleteById(null));
        assertThrows(ServiceException.class, () -> service.deleteById(999_999_999L));
    }
}
