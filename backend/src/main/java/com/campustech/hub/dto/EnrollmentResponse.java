
package com.campustech.hub.dto;

import com.campustech.hub.model.WorkshopStatus;

import java.time.LocalDateTime;

import com.campustech.hub.model.WorkshopStatus;
import java.time.LocalDateTime;

public record EnrollmentResponse( Long enrollmentId, Long workshopId, String workshopTitle, String mentorName, String category,
                                  LocalDateTime scheduledAt, WorkshopStatus workshopStatus, Long userId, String userName, String userEmail, LocalDateTime enrolledAt,
                                  Boolean attended ) {

}

public record EnrollmentResponse(
        Long id,
        Long userId,
        String userName,
        String userEmail,
        Long workshopId,
        String workshopTitle,
        LocalDateTime workshopDateTime,
        WorkshopStatus workshopStatus,
        LocalDateTime enrolledAt
) { }
