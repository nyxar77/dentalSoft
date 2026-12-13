
package ma.dentalSoft.service.impl;

import ma.dentalSoft.domain.Certificat;
import ma.dentalSoft.repository.api.CertificatRepo;
import ma.dentalSoft.service.api.CertificatService;

import java.util.List;

public class CertificatServiceImpl implements CertificatService {

    private final CertificatRepo certificatRepo;

    public CertificatServiceImpl(CertificatRepo certificatRepo) {
        this.certificatRepo = certificatRepo;
    }

    @Override
    public List<Certificat> findAll() {
        return certificatRepo.findAll();
    }

    @Override
    public Certificat findById(Integer id) {
        return certificatRepo.findById(id);
    }

    @Override
    public Certificat save(Certificat certificat) {
        return certificatRepo.save(certificat);
    }

    @Override
    public boolean update(Certificat certificat) {
        return certificatRepo.update(certificat);
    }

    @Override
    public boolean deleteById(Integer id) {
        return certificatRepo.deleteById(id);
    }
}
