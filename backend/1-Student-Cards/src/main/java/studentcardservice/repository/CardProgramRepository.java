package studentcardservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import studentcardservice.entity.CardProgram;

// Gives save, findAll, findById, delete... for programs without writing SQL
public interface CardProgramRepository extends JpaRepository<CardProgram, Long> {
}
