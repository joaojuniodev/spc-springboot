package br.com.joaojuniodev.spc.mass.repository;

import br.com.joaojuniodev.spc.mass.model.Mass;
import br.com.joaojuniodev.spc.common.enums.NameOfTheCommunityOrParishEnum;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MassRepository extends JpaRepository<Mass, Long>, JpaSpecificationExecutor<Mass> {

    List<Mass> findAll(Specification<Mass> spec);

    @Query("""
        SELECT m.dateTime
        FROM Mass m
        ORDER BY FUNCTION('TIME', m.dateTime) ASC
    """)
    List<LocalDateTime> findAllMassesDates();

    @Query("""
        SELECT m.dateTime
        FROM Mass m
        WHERE m.nameCommunityOrParish = :nameCommunityOrParish
        ORDER BY FUNCTION('TIME', m.dateTime) ASC
    """)
    List<LocalDateTime> findAllMassesDatesByCommunityOrParish(
        @Param("nameCommunityOrParish") NameOfTheCommunityOrParishEnum nameCommunityOrParish
    );
}
