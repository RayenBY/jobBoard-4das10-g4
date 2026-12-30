package studentcardservice.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import studentcardservice.dto.ProgramRequest;
import studentcardservice.entity.CardProgram;
import studentcardservice.repository.CardProgramRepository;
import studentcardservice.repository.CardRepository;

import java.util.List;

@Service
public class ProgramService {

    private final CardProgramRepository programRepository;

    private final CardRepository cardRepository;

    public ProgramService(CardProgramRepository programRepository, CardRepository cardRepository) {
        this.programRepository = programRepository;
        this.cardRepository = cardRepository;
    }

    public List<CardProgram> findAll() {
        return programRepository.findAll();
    }

    public CardProgram findById(Long id) {
        return getProgram(id);
    }

    public CardProgram create(ProgramRequest request) {
        CardProgram program = new CardProgram();
        copy(request, program);
        return programRepository.save(program);
    }

    // Cards share their program, so the new colors apply to all of them
    public CardProgram update(Long id, ProgramRequest request) {
        CardProgram program = getProgram(id);
        copy(request, program);
        return programRepository.save(program);
    }

    // A card always has a program, so a program in use stays
    public void delete(Long id) {
        CardProgram program = getProgram(id);
        if (cardRepository.existsByProgramId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This program is used by at least one card");
        }
        programRepository.delete(program);
    }

    private CardProgram getProgram(Long id) {
        return programRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Program not found"));
    }

    private void copy(ProgramRequest request, CardProgram program) {
        program.setName(request.name());
        program.setType(request.type());
        program.setClassName(request.className());
        program.setLevel(request.level());
        program.setAcademicYear(request.academicYear());
        program.setBackgroundColor(request.backgroundColor());
        program.setForegroundColor(request.foregroundColor());
    }
}
