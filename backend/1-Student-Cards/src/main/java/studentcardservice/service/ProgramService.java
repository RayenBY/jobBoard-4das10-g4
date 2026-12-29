package studentcardservice.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import studentcardservice.dto.ProgramRequest;
import studentcardservice.entity.CardProgram;
import studentcardservice.repository.CardProgramRepository;

import java.util.List;

@Service
public class ProgramService {

    private final CardProgramRepository programRepository;

    public ProgramService(CardProgramRepository programRepository) {
        this.programRepository = programRepository;
    }

    public List<CardProgram> findAll() {
        return programRepository.findAll();
    }

    public CardProgram create(ProgramRequest request) {
        CardProgram program = new CardProgram();
        copy(request, program);
        return programRepository.save(program);
    }

    // Cards share their program, so the new colors apply to all of them
    public CardProgram update(Long id, ProgramRequest request) {
        CardProgram program = programRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Program not found"));
        copy(request, program);
        return programRepository.save(program);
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
