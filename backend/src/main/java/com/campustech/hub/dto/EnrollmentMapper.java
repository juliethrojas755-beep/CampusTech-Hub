
package com.campustech.hub.dto;

import com.campustech.hub.model.Enrollment;

public final class EnrollmentMapper {

    private EnrollmentMapper() {
    }

    public static EnrollmentResponse toResponse(
            Enrollment enrollment) {

        return new EnrollmentResponse(
                enrollment.getId(),
                enrollment.getUser().getId(),
                enrollment.getUser().getName(),
                enrollment.getUser().getEmail(),
                enrollment.getWorkshop().getId(),
                enrollment.getWorkshop().getTitle(),
                enrollment.getWorkshop().getDateTime(),
                enrollment.getWorkshop().getStatus(),
                enrollment.getEnrolledAt()
        );
    }
}
