package com.campustech.hub.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Check;

import java.time.LocalDateTime;

@Entity
@Table(name = "workshops")
// Segunda barrera en la base de datos: aunque falle una validación en Java, nunca queda un cupo negativo ni sobrecupo
@Check(constraints = "occupied_slots >= 0 AND occupied_slots <= max_capacity")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Workshop {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "mentor_name", nullable = false, length = 100)
    private String mentorName;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(name = "date_time", nullable = false)
    private LocalDateTime dateTime;

    @Column(name = "max_capacity", nullable = false)
    private int maxCapacity;

    // Sin setter: solo cambia con ocuparCupo() y liberarCupo(), que validan los límites
    @Column(name = "occupied_slots", nullable = false)
    private int occupiedSlots;

    // STRING y no ORDINAL: si alguien reordena el enum, los datos guardados no cambian de significado
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WorkshopStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Workshop(String title,
                    String description,
                    String mentorName,
                    String category,
                    LocalDateTime dateTime,
                    int maxCapacity) {
        this.occupiedSlots = 0;
        this.status = WorkshopStatus.PROGRAMADO;
        asignarDatos(title, description, mentorName, category, dateTime, maxCapacity);
    }

    public void actualizarDatos(String title,
                                String description,
                                String mentorName,
                                String category,
                                LocalDateTime dateTime,
                                int maxCapacity) {
        asignarDatos(title, description, mentorName, category, dateTime, maxCapacity);
    }

    public void cambiarEstado(WorkshopStatus nuevoEstado) {
        if (nuevoEstado == null) {
            throw new IllegalArgumentException("El estado es obligatorio");
        }
        this.status = nuevoEstado;
    }

    public int getAvailableSlots() {
        return maxCapacity - occupiedSlots;
    }

    public boolean tieneCuposDisponibles() {
        return occupiedSlots < maxCapacity;
    }

    public void ocuparCupo() {
        if (!tieneCuposDisponibles()) {
            throw new IllegalStateException("El taller no tiene cupos disponibles");
        }
        occupiedSlots++;
    }

    public void liberarCupo() {
        if (occupiedSlots == 0) {
            throw new IllegalStateException("El taller no tiene cupos ocupados para liberar");
        }
        occupiedSlots--;
    }

    @PrePersist
    void alCrear() {
        LocalDateTime ahora = LocalDateTime.now();
        this.createdAt = ahora;
        this.updatedAt = ahora;
    }

    @PreUpdate
    void alActualizar() {
        this.updatedAt = LocalDateTime.now();
    }

    // Privado para no llamar un método sobrescribible desde el constructor (los proxies de Hibernate heredan de la entidad)
    private void asignarDatos(String title,
                              String description,
                              String mentorName,
                              String category,
                              LocalDateTime dateTime,
                              int maxCapacity) {
        if (maxCapacity < 1) {
            throw new IllegalArgumentException("La capacidad máxima debe ser al menos 1");
        }
        if (maxCapacity < occupiedSlots) {
            throw new IllegalArgumentException(
                    "La capacidad máxima no puede ser menor que los " + occupiedSlots + " cupos ocupados");
        }
        this.title = title;
        this.description = description;
        this.mentorName = mentorName;
        this.category = category;
        this.dateTime = dateTime;
        this.maxCapacity = maxCapacity;
    }
}
