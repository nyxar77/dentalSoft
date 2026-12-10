package ma.dentalSoft.service.impl;

import java.util.List;
import java.util.Objects;

import ma.dentalSoft.domain.CategorieFourniture;
import ma.dentalSoft.domain.Fourniture;
import ma.dentalSoft.exceptions.RepositoryException;
import ma.dentalSoft.exceptions.ServiceException;
import ma.dentalSoft.repository.api.FournitureRepo;
import ma.dentalSoft.service.api.FournitureService;
import ma.dentalSoft.service.validation.FournitureValidator;

public class FournitureServiceImpl implements FournitureService {

    private final FournitureRepo fournitureRepo;

    public FournitureServiceImpl(FournitureRepo fournitureRepo) {
        this.fournitureRepo = Objects.requireNonNull(
                fournitureRepo, "Le repository des fournitures ne peut pas être null");
    }

    @Override
    public List<Fourniture> findAll() {
        return fournitureRepo.findAll();
    }

    @Override
    public Fourniture findById(Long id) {
        if (id == null) {
            throw new ServiceException("L'identifiant de la fourniture est obligatoire");
        }
        return fournitureRepo.findById(id);
    }

    @Override
    public Fourniture save(Fourniture fourniture) {
        FournitureValidator.validate(fourniture);
        fourniture.setNom(fourniture.getNom().trim());
        return fournitureRepo.save(fourniture);
    }

    @Override
    public boolean update(Fourniture fourniture) {
        FournitureValidator.validate(fourniture);
        if (fourniture.getId() == null) {
            throw new ServiceException("L'identifiant de la fourniture est obligatoire pour la modification");
        }
        fourniture.setNom(fourniture.getNom().trim());
        return fournitureRepo.update(fourniture);
    }

    @Override
    public boolean deleteById(Long id) {
        if (id == null) {
            throw new ServiceException("L'identifiant de la fourniture est obligatoire");
        }
        try {
            return fournitureRepo.deleteById(id);
        } catch (RepositoryException e) {
            throw new ServiceException(
                    "Impossible de supprimer cette fourniture : elle est référencée par des mouvements de stock", e);
        }
    }

    @Override
    public List<Fourniture> findByNomLike(String mc) {
        return fournitureRepo.findByNomLike(mc);
    }

    @Override
    public List<Fourniture> findByCategorie(CategorieFourniture categorie) {
        if (categorie == null) {
            throw new ServiceException("La catégorie est obligatoire");
        }
        return fournitureRepo.findByCategorie(categorie);
    }

    @Override
    public List<Fourniture> findStockBas() {
        return fournitureRepo.findStockBas();
    }
}