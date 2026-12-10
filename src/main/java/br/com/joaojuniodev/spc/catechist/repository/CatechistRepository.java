package br.com.joaojuniodev.spc.catechist.repository;

import br.com.joaojuniodev.spc.catechist.model.Catechist;
import br.com.joaojuniodev.spc.common.enums.NameOfTheCommunityOrParishEnum;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CatechistRepository extends JpaRepository<Catechist, Long>, JpaSpecificationExecutor<Catechist> {

    List<Catechist> findAll(Specification<Catechist> spec);

    @Query("SELECT c FROM Catechist c WHERE c.step.id = :stepId")
    List<Catechist> findByStepId(@Param("stepId") Long stepId);

    Optional<Catechist> findByUser_Id(Long userId);
}