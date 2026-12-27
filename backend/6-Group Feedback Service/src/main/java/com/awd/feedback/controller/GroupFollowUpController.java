package com.awd.feedback.controller;

import com.awd.feedback.dto.GroupFollowUpRequest;
import com.awd.feedback.model.GroupFollowUp;
import com.awd.feedback.service.GroupFollowUpService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/feedback/groups")
public class GroupFollowUpController {

    private final GroupFollowUpService service;

    public GroupFollowUpController(GroupFollowUpService service) {
        this.service = service;
    }

    // READ : liste des groupes suivis
    @GetMapping
    public List<GroupFollowUp> list() {
        return service.findAll();
    }

    // READ : un groupe
    @GetMapping("/{id}")
    public GroupFollowUp get(@PathVariable Long id) {
        return service.findById(id);
    }

    // CREATE
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupFollowUp create(@Valid @RequestBody GroupFollowUpRequest request) {
        return service.create(request);
    }

    // UPDATE : etat de sante et note de l'enseignant
    @PutMapping("/{id}")
    public GroupFollowUp update(@PathVariable Long id, @Valid @RequestBody GroupFollowUpRequest request) {
        return service.update(id, request);
    }

    // DELETE
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}