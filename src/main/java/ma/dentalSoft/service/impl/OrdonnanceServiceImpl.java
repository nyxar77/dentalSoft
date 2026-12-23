
package ma.dentalSoft.service.impl;

import ma.dentalSoft.domain.Ordonnance;
import ma.dentalSoft.repository.api.OrdonnanceRepo;
import ma.dentalSoft.service.api.OrdonnanceService;

import java.util.List;

public class OrdonnanceServiceImpl implements OrdonnanceService {

    private final OrdonnanceRepo ordonnanceRepo;

    public OrdonnanceServiceImpl(OrdonnanceRepo ordonnanceRepo) {
        this.ordonnanceRepo = ordonnanceRepo;
    }

    @Override
    public List<Ordonnance> findAll() {
        return ordonnanceRepo.findAll();
    }

    @Override
    public Ordonnance findById(Integer id) {
        return ordonnanceRepo.findById(id);
    }

    @Override
    public Ordonnance save(Ordonnance ordonnance) {
        return ordonnanceRepo.save(ordonnance);
    }

    @Override
    public boolean update(Ordonnance ordonnance) {
        return ordonnanceRepo.update(ordonnance);
    }

    @Override
    public boolean deleteById(Integer id) {
        return ordonnanceRepo.deleteById(id);
    }
}
