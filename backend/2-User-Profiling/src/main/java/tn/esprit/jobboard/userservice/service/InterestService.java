package tn.esprit.jobboard.userservice.service;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.jobboard.userservice.dto.InterestResponse;
import tn.esprit.jobboard.userservice.mapper.ProfileMapper;
import tn.esprit.jobboard.userservice.repository.InterestRepository;

import java.util.List;

@Service
public class InterestService {

    private final InterestRepository interestRepository;

    public InterestService(InterestRepository interestRepository) {
        this.interestRepository = interestRepository;
    }

    @Transactional(readOnly = true)
    public List<InterestResponse> findAll() {
        return interestRepository.findAll(Sort.by("name")).stream().map(ProfileMapper::toResponse).toList();
    }
}
