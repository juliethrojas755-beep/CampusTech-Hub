package com.campustech.hub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "workshop_resources",
        indexes = @Index(name = "idx_workshop_resources_workshop", columnList = "workshop_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkshopResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(name = "resource_url", nullable = false, length = 255)
    private String resourceUrl;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workshop_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_workshop_resources_workshop"))
    private Workshop workshop;

    public WorkshopResource(String title, String resourceUrl, Workshop workshop) {
        this.title = title;
        this.resourceUrl = resourceUrl;
        this.workshop = workshop;
    }
}
