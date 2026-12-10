
package com.campustech.hub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(
        name = "enrollments",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_enrollment_user_workshop",
                columnNames = {"user_id", "workshop_id"}
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workshop_id", nullable = false)
    private Workshop workshop;

    @Column(name = "enrolled_at",
            nullable = false,
            updatable = false)
    private LocalDateTime enrolledAt;

    public Enrollment(User user,
                      Workshop workshop,
                      LocalDateTime enrolledAt) {

        this.user = Objects.requireNonNull(
                user, "El usuario es obligatorio");

        this.workshop = Objects.requireNonNull(
                workshop, "El taller es obligatorio");

        this.enrolledAt = Objects.requireNonNull(
                enrolledAt, "La fecha de inscripción es obligatoria");

        @Column(nullable = false) private Boolean attended = false; Java public Boolean getAttended() {
            return attended; }

       public void setAttended(Boolean attended) {
            this.attended = attended;
        }
    }
}
