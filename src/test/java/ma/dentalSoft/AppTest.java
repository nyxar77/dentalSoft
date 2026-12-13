package ma.dentalSoft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import ma.dentalSoft.config.ApplicationContext;
import ma.dentalSoft.domain.Patient;
import ma.dentalSoft.repository.oracleImpl.PatientRepoImpl;
import ma.dentalSoft.service.api.MedicamentService;
import ma.dentalSoft.service.impl.PatientServiceImpl;
import ma.dentalSoft.service.security.api.AuthService;
import ma.dentalSoft.ui.controllers.ActeController;
import ma.dentalSoft.ui.controllers.ConsultationController;
import ma.dentalSoft.ui.controllers.FactureController;
import ma.dentalSoft.ui.controllers.LoginController;
import ma.dentalSoft.ui.controllers.PatientController;
import ma.dentalSoft.ui.controllers.UserController;
import org.junit.jupiter.api.Test;

class AppTest {

    @Test
    void sortsPatientsByName() {

        var repository = new PatientRepoImpl();
        var service = new PatientServiceImpl(repository);

        List<Patient> sorted = service.getPatientsSortedByName();

        assertEquals(5, sorted.size());
        assertEquals("Amine", sorted.get(0).getNom());
        assertEquals("Tarek", sorted.get(4).getNom());
    }

    @Test
    void wiresAllModuleBeansInApplicationContext() {
        var ctx = ApplicationContext.getInstance();

        assertNotNull(ctx.getBean(PatientController.class));
        assertNotNull(ctx.getBean(UserController.class));
        assertNotNull(ctx.getBean(FactureController.class));
        assertNotNull(ctx.getBean(ActeController.class));
        assertNotNull(ctx.getBean(ConsultationController.class));
        assertNotNull(ctx.getBean(MedicamentService.class));
        assertNotNull(ctx.getBean(AuthService.class));
        assertNotNull(ctx.getBean(LoginController.class));
    }
}