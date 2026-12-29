package com.esprit.awd.gamification.config;

import com.esprit.awd.gamification.model.ActionType;
import com.esprit.awd.gamification.repository.ActionRecordRepository;
import com.esprit.awd.gamification.repository.PointTransactionRepository;
import com.esprit.awd.gamification.repository.StudentBadgeRepository;
import com.esprit.awd.gamification.repository.StudentGamificationRepository;
import com.esprit.awd.gamification.repository.TeamRepository;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.springframework.stereotype.Component;

/**
 * Metriques metier de la gamification, exposees a Prometheus (/actuator/prometheus).
 * Ce sont des jauges lues dans la base a chaque collecte : aucune modification du code metier n'est necessaire.
 */
@Component
public class GamificationMetrics implements MeterBinder {

    private final StudentGamificationRepository studentRepository;
    private final StudentBadgeRepository studentBadgeRepository;
    private final PointTransactionRepository transactionRepository;
    private final ActionRecordRepository actionRepository;
    private final TeamRepository teamRepository;

    public GamificationMetrics(StudentGamificationRepository studentRepository,
                               StudentBadgeRepository studentBadgeRepository,
                               PointTransactionRepository transactionRepository,
                               ActionRecordRepository actionRepository,
                               TeamRepository teamRepository) {
        this.studentRepository = studentRepository;
        this.studentBadgeRepository = studentBadgeRepository;
        this.transactionRepository = transactionRepository;
        this.actionRepository = actionRepository;
        this.teamRepository = teamRepository;
    }

    @Override
    public void bindTo(MeterRegistry registry) {
        Gauge.builder("gamification.students", studentRepository, r -> r.count())
                .description("Nombre d'etudiants ayant un profil de gamification")
                .register(registry);
        Gauge.builder("gamification.points.distributed", studentRepository, r -> r.sumTotalPoints())
                .description("Somme des points de tous les etudiants")
                .register(registry);
        Gauge.builder("gamification.badges.awarded", studentBadgeRepository, r -> r.count())
                .description("Nombre de badges obtenus par les etudiants")
                .register(registry);
        Gauge.builder("gamification.transactions", transactionRepository, r -> r.count())
                .description("Nombre de mouvements de points (ajouts et retraits)")
                .register(registry);
        Gauge.builder("gamification.teams", teamRepository, r -> r.count())
                .description("Nombre d'equipes")
                .register(registry);
        for (ActionType type : ActionType.values()) {
            Gauge.builder("gamification.actions", actionRepository, r -> r.countByActionType(type))
                    .tag("type", type.name())
                    .description("Nombre d'actions enregistrees, par type")
                    .register(registry);
        }
    }
}
