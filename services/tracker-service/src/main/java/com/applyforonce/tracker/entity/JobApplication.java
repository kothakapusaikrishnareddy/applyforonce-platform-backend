package com.applyforonce.tracker.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.applyforonce.tracker.exception.InvalidStatusChangeException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "job_applications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class JobApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID userId;
    private String company;
    private String jobTitle;
    private String jobUrl;
    private String jobDescription;
    private String notes;

    @Enumerated(EnumType.STRING)
    private ApplicationStatus status;

    /** Optimistic lock: if two requests change the same row at once, the second one fails. */
    @Version
    private long version;

    private Instant createdAt;
    private Instant updatedAt;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "application_id", nullable = false, updatable = false)
    @OrderBy("id")
    private List<StatusChange> history = new ArrayList<>();

    public JobApplication(UUID userId, Instant now) {
        this.userId = userId;
        this.createdAt = now;
        setStatus(ApplicationStatus.SAVED, now);
    }

    public void updateDetails(String company, String jobTitle, String jobUrl,
        String jobDescription, String notes, Instant now) {

        this.company = company;
        this.jobTitle = jobTitle;
        this.jobUrl = jobUrl;
        this.jobDescription = jobDescription;
        this.notes = notes;
        this.updatedAt = now;
    }

    public void moveTo(ApplicationStatus next, Instant now) {
        if (!status.canMoveTo(next)) {
            throw new InvalidStatusChangeException(status, next);
        }
        setStatus(next, now);
    }

    private void setStatus(ApplicationStatus next, Instant now) {
        status = next;
        updatedAt = now;
        history.add(new StatusChange(next, now));
    }
}
