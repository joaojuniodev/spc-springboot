package br.com.joaojuniodev.spc.liturgicalcalendar.repository;

import br.com.joaojuniodev.spc.liturgicalcalendar.model.LiturgicalCalendar;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface LiturgicalCalendarRepository extends JpaRepository<LiturgicalCalendar, Long>, JpaSpecificationExecutor<LiturgicalCalendar> {

    List<LiturgicalCalendar> findAll(Specification<LiturgicalCalendar> spec);

    Optional<LiturgicalCalendar> findFirstByDateLessThanOrderByDateDesc(LocalDate date);
}