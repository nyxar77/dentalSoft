
package ma.dentalSoft.service.api;

import ma.dentalSoft.domain.Prescription;

import java.util.List;

public interface PrescriptionService {

    List<Prescription> findAll();

    Prescription findById(Integer id);

    Prescription save(Prescription prescription);

    boolean update(Prescription prescription);

    boolean deleteById(Integer id);
}
