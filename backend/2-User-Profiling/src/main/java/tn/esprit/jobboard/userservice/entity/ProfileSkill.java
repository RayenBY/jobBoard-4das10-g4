package tn.esprit.jobboard.userservice.entity;

import jakarta.persistence.*;

/** Links a profile to a skill, with the level (1 to 5) and the years of practice. */
@Entity
@Table(name = "profile_skill", uniqueConstraints = @UniqueConstraint(columnNames = {"profile_id", "skill_id"}))
public class ProfileSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id")
    private UserProfile profile;

    @ManyToOne(optional = false)
    @JoinColumn(name = "skill_id")
    private Skill skill;

    @Column(nullable = false)
    private int level;

    @Column(nullable = false)
    private int yearsOfPractice;

    public ProfileSkill() {
    }

    public ProfileSkill(UserProfile profile, Skill skill) {
        this.profile = profile;
        this.skill = skill;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public UserProfile getProfile() { return profile; }
    public void setProfile(UserProfile profile) { this.profile = profile; }

    public Skill getSkill() { return skill; }
    public void setSkill(Skill skill) { this.skill = skill; }

    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }

    public int getYearsOfPractice() { return yearsOfPractice; }
    public void setYearsOfPractice(int yearsOfPractice) { this.yearsOfPractice = yearsOfPractice; }
}
