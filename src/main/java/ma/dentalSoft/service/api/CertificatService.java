
package ma.dentalSoft.service.api;

import ma.dentalSoft.domain.Certificat;

import java.util.List;

public interface CertificatService {

    List<Certificat> findAll();

    Certificat findById(Integer id);

    Certificat save(Certificat certificat);

    boolean update(Certificat certificat);

    boolean deleteById(Integer id);
}
