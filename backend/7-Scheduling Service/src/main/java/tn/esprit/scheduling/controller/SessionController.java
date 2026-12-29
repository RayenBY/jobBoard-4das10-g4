package tn.esprit.scheduling.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import tn.esprit.scheduling.model.Session;
import tn.esprit.scheduling.service.SessionService;

@Tag(name = "Sessions")
@RestController
@RequestMapping("/api/scheduling/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;

    @GetMapping
    public List<Session> list(@RequestParam(required = false) Long groupId) {
        return sessionService.findAll(groupId);
    }

    @GetMapping("/{id}")
    public Session get(@PathVariable Long id) {
        return sessionService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Session create(@Valid @RequestBody Session session) {
        return sessionService.create(session);
    }

    @PutMapping("/{id}")
    public Session update(@PathVariable Long id, @Valid @RequestBody Session session) {
        return sessionService.update(id, session);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        sessionService.delete(id);
    }
}
