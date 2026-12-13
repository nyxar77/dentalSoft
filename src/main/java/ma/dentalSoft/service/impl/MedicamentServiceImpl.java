package ma.dentalSoft.service.impl;

import ma.dentalSoft.domain.Medicament;
import ma.dentalSoft.repository.api.MedicamentRepo;
import ma.dentalSoft.service.api.MedicamentService;

import java.util.List;

public class MedicamentServiceImpl implements MedicamentService {

    private final MedicamentRepo medicamentRepo;

    public MedicamentServiceImpl(MedicamentRepo medicamentRepo) {
        this.medicamentRepo = medicamentRepo;
    }

    @Override
    public List<Medicament> findAll() {
        return medicamentRepo.findAll();
    }

    @Override
    public Medicament findById(Integer id) {
        return medicamentRepo.findById(id);
    }

    @Override
    public Medicament save(Medicament medicament) {
        return medicamentRepo.save(medicament);
    }

    @Override
    public boolean update(Medicament medicament) {
        return medicamentRepo.update(medicament);
    }

    @Override
    public boolean deleteById(Integer id) {
        return medicamentRepo.deleteById(id);
    }

    @Override
    public List<Medicament> findByNomLike(String mc) {
        return medicamentRepo.findByNomLike(mc);
    }
}