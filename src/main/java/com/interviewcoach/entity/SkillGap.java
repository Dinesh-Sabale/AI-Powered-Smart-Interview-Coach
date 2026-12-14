package com.interviewcoach.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "skill_gaps")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SkillGap {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    @NotNull(message = "Session is required for a skill gap analysis")
    private Session session;

    @NotBlank(message = "Skill name cannot be blank")
    @Column(name = "skill_name", nullable = false)
    private String skillName;

    @NotNull(message = "inResume flag is required")
    @Column(name = "in_resume", nullable = false)
    private Boolean inResume;

    @NotNull(message = "inJd flag is required")
    @Column(name = "in_jd", nullable = false)
    private Boolean inJd;

    @Column(name = "resource_url")
    private String resourceUrl;
}
