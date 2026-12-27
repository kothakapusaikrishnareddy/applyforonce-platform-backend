package com.applyforonce.tracker.entity;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "status_changes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StatusChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private ApplicationStatus status;

    private Instant changedAt;

    StatusChange(ApplicationStatus status, Instant changedAt) {
        this.status = status;
        this.changedAt = changedAt;
    }
}
