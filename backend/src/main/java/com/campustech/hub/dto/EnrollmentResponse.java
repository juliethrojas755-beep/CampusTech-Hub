
package com.campustech.hub.dto;

import com.campustech.hub.model.WorkshopStatus;

import java.time.LocalDateTime;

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
) {
}
