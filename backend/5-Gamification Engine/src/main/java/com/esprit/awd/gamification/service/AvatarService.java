package com.esprit.awd.gamification.service;

import com.esprit.awd.gamification.dto.AvatarRequest;
import com.esprit.awd.gamification.model.Avatar;
import com.esprit.awd.gamification.repository.AvatarRepository;
import com.esprit.awd.gamification.repository.StudentGamificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

/** CRUD du catalogue d'avatars (le choix d'un avatar par un etudiant reste dans GamificationService). */
@Service
public class AvatarService {

    private final AvatarRepository avatarRepository;
    private final StudentGamificationRepository studentRepository;

    public AvatarService(AvatarRepository avatarRepository, StudentGamificationRepository studentRepository) {
        this.avatarRepository = avatarRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public List<Avatar> getAvatars() {
        return avatarRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Avatar getAvatar(Long id) {
        return avatarRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Avatar introuvable : " + id));
    }

    @Transactional
    public Avatar createAvatar(AvatarRequest request) {
        String name = request.name().trim();
        if (avatarRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalStateException("Un avatar nomme \"" + name + "\" existe deja");
        }
        return avatarRepository.save(new Avatar(name, request.imageUrl(), request.requiredPoints()));
    }

    /** Modifie un avatar ; les etudiants qui l'ont deja choisi le gardent. */
    @Transactional
    public Avatar updateAvatar(Long id, AvatarRequest request) {
        Avatar avatar = getAvatar(id);
        String name = request.name().trim();
        if (avatarRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new IllegalStateException("Un avatar nomme \"" + name + "\" existe deja");
        }
        avatar.setName(name);
        avatar.setImageUrl(request.imageUrl());
        avatar.setRequiredPoints(request.requiredPoints());
        return avatarRepository.save(avatar);
    }

    /** Refuse (409) si au moins un etudiant a choisi cet avatar. */
    @Transactional
    public void deleteAvatar(Long id) {
        Avatar avatar = getAvatar(id);
        if (studentRepository.existsBySelectedAvatarId(id)) {
            throw new IllegalStateException("Avatar utilise par au moins un etudiant : suppression impossible");
        }
        avatarRepository.delete(avatar);
    }
}
