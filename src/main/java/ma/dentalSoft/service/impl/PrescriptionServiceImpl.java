
package ma.dentalSoft.service.impl;

import ma.dentalSoft.domain.Prescription;
import ma.dentalSoft.repository.api.PrescriptionRepo;
import ma.dentalSoft.service.api.PrescriptionService;

import java.util.List;

public class PrescriptionServiceImpl implements PrescriptionService {

    private final PrescriptionRepo prescriptionRepo;

    public PrescriptionServiceImpl(PrescriptionRepo prescriptionRepo) {
        this.prescriptionRepo = prescriptionRepo;
    }

    @Override
    public List<Prescription> findAll() {
        return prescriptionRepo.findAll();
    }

    @Override
    public Prescription findById(Integer id) {
        return prescriptionRepo.findById(id);
    }

    @Override
    public Prescription save(Prescription prescription) {
        return prescriptionRepo.save(prescription);
    }

    @Override
    public boolean update(Prescription prescription) {
        return prescriptionRepo.update(prescription);
    }

    @Override
    public boolean deleteById(Integer id) {
        return prescriptionRepo.deleteById(id);
    }
}
