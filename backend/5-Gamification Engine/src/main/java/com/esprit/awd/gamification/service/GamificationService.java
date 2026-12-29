package com.esprit.awd.gamification.service;

import com.esprit.awd.gamification.dto.AddPointsRequest;
import com.esprit.awd.gamification.dto.CreateBadgeRequest;
import com.esprit.awd.gamification.dto.EarnedBadgeResponse;
import com.esprit.awd.gamification.dto.LeaderboardEntry;
import com.esprit.awd.gamification.dto.LevelProgress;
import com.esprit.awd.gamification.dto.PagedResponse;
import com.esprit.awd.gamification.dto.PointsResponse;
import com.esprit.awd.gamification.dto.StudentLevelResponse;
import com.esprit.awd.gamification.dto.StudentProfileResponse;
import com.esprit.awd.gamification.exception.InvalidRequestException;
import com.esprit.awd.gamification.model.ActionType;
import com.esprit.awd.gamification.model.Avatar;
import com.esprit.awd.gamification.model.Badge;
import com.esprit.awd.gamification.model.Level;
import com.esprit.awd.gamification.model.PointTransaction;
import com.esprit.awd.gamification.model.StudentBadge;
import com.esprit.awd.gamification.model.StudentGamification;
import com.esprit.awd.gamification.model.Team;
import com.esprit.awd.gamification.repository.ActionRecordRepository;
import com.esprit.awd.gamification.repository.AvatarRepository;
import com.esprit.awd.gamification.repository.BadgeRepository;
import com.esprit.awd.gamification.repository.LevelRepository;
import com.esprit.awd.gamification.repository.PointTransactionRepository;
import com.esprit.awd.gamification.repository.StudentBadgeRepository;
import com.esprit.awd.gamification.repository.StudentGamificationRepository;
import com.esprit.awd.gamification.repository.TeamRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class GamificationService {

    /** Condition sur les actions : "ACTION:PEER_HELP>=3" (au moins 3 actions de ce type). */
    private static final Pattern ACTION_CONDITION =
            Pattern.compile("^\\s*ACTION:([A-Z_]+)\\s*>=\\s*(\\d+)\\s*$");

    /** Format de condition supporte pour un badge : "POINTS>=50". */
    private static final Pattern POINTS_CONDITION = Pattern.compile("^\\s*POINTS\\s*>=\\s*(\\d+)\\s*$");

    /** Taille maximale d'une page ou d'un classement. */
    static final int MAX_PAGE_SIZE = 100;

    private final StudentGamificationRepository studentRepository;
    private final PointTransactionRepository transactionRepository;
    private final LevelRepository levelRepository;
    private final BadgeRepository badgeRepository;
    private final StudentBadgeRepository studentBadgeRepository;
    private final AvatarRepository avatarRepository;
    private final TeamRepository teamRepository;
    private final ActionRecordRepository actionRecordRepository;

    public GamificationService(StudentGamificationRepository studentRepository,
                               PointTransactionRepository transactionRepository,
                               LevelRepository levelRepository,
                               BadgeRepository badgeRepository,
                               StudentBadgeRepository studentBadgeRepository,
                               AvatarRepository avatarRepository,
                               TeamRepository teamRepository,
                               ActionRecordRepository actionRecordRepository) {
        this.studentRepository = studentRepository;
        this.transactionRepository = transactionRepository;
        this.levelRepository = levelRepository;
        this.badgeRepository = badgeRepository;
        this.studentBadgeRepository = studentBadgeRepository;
        this.avatarRepository = avatarRepository;
        this.teamRepository = teamRepository;
        this.actionRecordRepository = actionRecordRepository;
    }

    /**
     * Ajoute (points > 0) ou retire (points < 0) des points a un etudiant : enregistre la transaction,
     * met a jour le total et le niveau, puis attribue les badges dont la condition est maintenant remplie.
     * Si un eventId deja traite est fourni, rien n'est modifie (idempotence pour RabbitMQ).
     * Un retrait qui ferait passer le total sous 0 est refuse (409).
     */
    @Transactional
    public StudentProfileResponse addPoints(AddPointsRequest request) {
        if (request.points() == 0) {
            throw new InvalidRequestException("points : doit etre different de 0");
        }
        Long teamId = request.teamId();
        if (teamId != null && teamId <= 0) {
            throw new InvalidRequestException("teamId : doit etre strictement positif");
        }

        String eventId = normalize(request.eventId());
        if (eventId != null && transactionRepository.existsByEventId(eventId)) {
            return getProfile(request.studentId());
        }

        StudentGamification student = studentRepository.findByStudentId(request.studentId())
                .orElseGet(() -> new StudentGamification(request.studentId()));

        int newTotal = student.getTotalPoints() + request.points();
        if (newTotal < 0) {
            throw new IllegalStateException("Retrait impossible : l'etudiant a " + student.getTotalPoints()
                    + " points et le retrait demande est de " + (-request.points()));
        }

        if (teamId != null && !teamRepository.existsById(teamId)) {
            teamRepository.save(new Team(teamId, "Equipe " + teamId, null));
        }
        transactionRepository.save(new PointTransaction(
                request.studentId(), request.points(), request.reason(), eventId, teamId));

        student.setTotalPoints(newTotal);
        levelRepository.findFirstByRequiredPointsLessThanEqualOrderByRequiredPointsDesc(newTotal)
                .ifPresent(level -> student.setCurrentLevelId(level.getId()));
        studentRepository.save(student);

        awardBadges(student);

        return toProfile(student);
    }

    @Transactional(readOnly = true)
    public StudentProfileResponse getProfile(Long studentId) {
        return toProfile(findStudent(studentId));
    }

    @Transactional(readOnly = true)
    public PointsResponse getPoints(Long studentId) {
        StudentGamification student = findStudent(studentId);
        return new PointsResponse(student.getStudentId(), student.getTotalPoints());
    }

    /** Niveau actuel, niveau suivant et pourcentage de progression. */
    @Transactional(readOnly = true)
    public StudentLevelResponse getLevel(Long studentId) {
        StudentGamification student = findStudent(studentId);
        LevelProgress progress = computeProgress(student.getTotalPoints());
        return new StudentLevelResponse(student.getStudentId(), student.getTotalPoints(),
                progress.level(), progress.nextLevel(), progress.pointsToNextLevel(), progress.progressPercent());
    }

    /** Badges obtenus par l'etudiant, du plus ancien au plus recent. */
    @Transactional(readOnly = true)
    public List<EarnedBadgeResponse> getBadges(Long studentId) {
        findStudent(studentId);
        List<StudentBadge> earned = studentBadgeRepository.findByStudentId(studentId);
        Map<Long, Badge> badgesById = badgeRepository
                .findAllById(earned.stream().map(StudentBadge::getBadgeId).toList()).stream()
                .collect(Collectors.toMap(Badge::getId, Function.identity()));

        return earned.stream()
                .filter(e -> badgesById.containsKey(e.getBadgeId()))
                .sorted(Comparator.comparing(StudentBadge::getEarnedAt))
                .map(e -> {
                    Badge badge = badgesById.get(e.getBadgeId());
                    return new EarnedBadgeResponse(badge.getId(), badge.getName(), badge.getDescription(),
                            badge.getCondition(), e.getEarnedAt());
                })
                .toList();
    }

    /** Historique pagine (du plus recent au plus ancien). */
    @Transactional(readOnly = true)
    public PagedResponse<PointTransaction> getTransactions(Long studentId, int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("page : doit etre >= 0");
        }
        checkSize("size", size);
        findStudent(studentId);

        Page<PointTransaction> result = transactionRepository.findByStudentId(studentId,
                PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))));
        return new PagedResponse<>(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    /** Classement des etudiants par points (limit entre 1 et 100). */
    @Transactional(readOnly = true)
    public List<LeaderboardEntry> getLeaderboard(int limit) {
        checkSize("limit", limit);
        return studentRepository
                .findAll(PageRequest.of(0, limit,
                        Sort.by(Sort.Order.desc("totalPoints"), Sort.Order.asc("studentId"))))
                .getContent().stream()
                .map(s -> new LeaderboardEntry(s.getStudentId(), s.getTotalPoints(), s.getCurrentLevelId()))
                .toList();
    }

    /** Choisir un avatar : possible uniquement si l'etudiant a assez de points. */
    @Transactional
    public StudentProfileResponse selectAvatar(Long studentId, Long avatarId) {
        StudentGamification student = findStudent(studentId);
        Avatar avatar = avatarRepository.findById(avatarId)
                .orElseThrow(() -> new NoSuchElementException("Avatar introuvable : " + avatarId));

        if (student.getTotalPoints() < avatar.getRequiredPoints()) {
            throw new IllegalStateException("Points insuffisants : il faut " + avatar.getRequiredPoints()
                    + " points pour cet avatar (actuel : " + student.getTotalPoints() + ")");
        }
        student.setSelectedAvatarId(avatarId);
        return toProfile(studentRepository.save(student));
    }

    /**
     * Cree un badge. Les etudiants qui remplissent deja la condition le recoivent immediatement.
     */
    @Transactional
    public Badge createBadge(CreateBadgeRequest request) {
        String name = request.name().trim();
        String condition = request.condition().trim();

        if (!isValidCondition(condition)) {
            throw new InvalidRequestException(
                    "condition : format invalide, attendu \"POINTS>=N\" (ex. POINTS>=200) "
                            + "ou \"ACTION:TYPE>=N\" (ex. ACTION:PEER_HELP>=3), N >= 1 pour une action");
        }
        if (badgeRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalStateException("Un badge nomme \"" + name + "\" existe deja");
        }

        Badge badge = badgeRepository.save(new Badge(name, request.description(), condition));
        studentRepository.findAll().forEach(this::awardBadges);
        return badge;
    }

    @Transactional(readOnly = true)
    public Badge getBadge(Long id) {
        return badgeRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Badge introuvable : " + id));
    }

    /**
     * Modifie un badge. Les badges deja obtenus sont conserves ; les etudiants qui remplissent
     * la nouvelle condition le recoivent immediatement.
     */
    @Transactional
    public Badge updateBadge(Long id, CreateBadgeRequest request) {
        Badge badge = getBadge(id);
        String name = request.name().trim();
        String condition = request.condition().trim();

        if (!isValidCondition(condition)) {
            throw new InvalidRequestException(
                    "condition : format invalide, attendu \"POINTS>=N\" (ex. POINTS>=200) "
                            + "ou \"ACTION:TYPE>=N\" (ex. ACTION:PEER_HELP>=3), N >= 1 pour une action");
        }
        if (badgeRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new IllegalStateException("Un badge nomme \"" + name + "\" existe deja");
        }

        badge.setName(name);
        badge.setDescription(request.description());
        badge.setCondition(condition);
        badgeRepository.save(badge);
        studentRepository.findAll().forEach(this::awardBadges);
        return badge;
    }

    /** Supprime un badge et le retire des etudiants qui l'avaient obtenu. */
    @Transactional
    public void deleteBadge(Long id) {
        Badge badge = getBadge(id);
        studentBadgeRepository.deleteByBadgeId(id);
        badgeRepository.delete(badge);
    }

    /** Progression pour un total de points : niveau actuel, suivant, points manquants, pourcentage. */
    @Transactional(readOnly = true)
    public LevelProgress computeProgress(int totalPoints) {
        Level level = levelRepository
                .findFirstByRequiredPointsLessThanEqualOrderByRequiredPointsDesc(totalPoints).orElse(null);
        if (level == null) {
            return new LevelProgress(null, null, null, 0);
        }
        Level next = levelRepository
                .findFirstByRequiredPointsGreaterThanOrderByRequiredPointsAsc(level.getRequiredPoints()).orElse(null);
        if (next == null) {
            return new LevelProgress(level, null, null, 100);
        }
        int span = next.getRequiredPoints() - level.getRequiredPoints();
        int done = totalPoints - level.getRequiredPoints();
        int percent = span <= 0 ? 100 : Math.max(0, Math.min(100, done * 100 / span));
        return new LevelProgress(level, next, next.getRequiredPoints() - totalPoints, percent);
    }

    // ---------------------------------------------------------------- helpers

    private StudentGamification findStudent(Long studentId) {
        return studentRepository.findByStudentId(studentId)
                .orElseThrow(() -> new NoSuchElementException("Aucun profil de gamification pour studentId=" + studentId));
    }

    private void checkSize(String field, int value) {
        if (value < 1 || value > MAX_PAGE_SIZE) {
            throw new InvalidRequestException(field + " : doit etre compris entre 1 et " + MAX_PAGE_SIZE);
        }
    }

    private String normalize(String eventId) {
        return (eventId == null || eventId.isBlank()) ? null : eventId;
    }

    private void awardBadges(StudentGamification student) {
        for (Badge badge : badgeRepository.findAll()) {
            if (isSatisfied(badge.getCondition(), student)
                    && !studentBadgeRepository.existsByStudentIdAndBadgeId(student.getStudentId(), badge.getId())) {
                studentBadgeRepository.save(new StudentBadge(student.getStudentId(), badge.getId()));
            }
        }
    }

    /** Vrai si la condition (POINTS>=N ou ACTION:TYPE>=N) est remplie par l'etudiant. */
    private boolean isSatisfied(String condition, StudentGamification student) {
        Integer threshold = parsePointsThreshold(condition);
        if (threshold != null) {
            return student.getTotalPoints() >= threshold;
        }
        Matcher m = matchAction(condition);
        if (m == null) {
            return false;
        }
        ActionType type = ActionType.valueOf(m.group(1));
        long required = Long.parseLong(m.group(2));
        return actionRecordRepository.countByStudentIdAndActionType(student.getStudentId(), type) >= required;
    }

    private boolean isValidCondition(String condition) {
        return parsePointsThreshold(condition) != null || matchAction(condition) != null;
    }

    /** Matcher d'une condition ACTION valide (type connu, N >= 1), sinon null. */
    private Matcher matchAction(String condition) {
        if (condition == null) {
            return null;
        }
        Matcher m = ACTION_CONDITION.matcher(condition);
        if (!m.matches()) {
            return null;
        }
        try {
            ActionType.valueOf(m.group(1));
            return Long.parseLong(m.group(2)) >= 1 ? m : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private Integer parsePointsThreshold(String condition) {
        if (condition == null) {
            return null;
        }
        Matcher m = POINTS_CONDITION.matcher(condition);
        return m.matches() ? Integer.valueOf(m.group(1)) : null;
    }

    private StudentProfileResponse toProfile(StudentGamification student) {
        Level level = student.getCurrentLevelId() == null ? null
                : levelRepository.findById(student.getCurrentLevelId()).orElse(null);

        List<Long> badgeIds = studentBadgeRepository.findByStudentId(student.getStudentId()).stream()
                .map(StudentBadge::getBadgeId)
                .toList();
        List<Badge> badges = badgeRepository.findAllById(badgeIds);

        return new StudentProfileResponse(student.getStudentId(), student.getTotalPoints(),
                level, badges, student.getSelectedAvatarId());
    }
}
