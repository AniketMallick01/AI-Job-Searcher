package com.careerpulse.ats.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ats_report_details")
public class AtsReportDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ats_report_id", nullable = false)
    private AtsReport atsReport;

    @Column(name = "detail_type", nullable = false, length = 40)
    private String detailType;

    @Column(nullable = false, length = 180)
    private String label;

    @Column(nullable = false, length = 20)
    private String severity = "INFO";

    @Column(columnDefinition = "TEXT")
    private String message;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public AtsReport getAtsReport() { return atsReport; }
    public void setAtsReport(AtsReport atsReport) { this.atsReport = atsReport; }
    public String getDetailType() { return detailType; }
    public void setDetailType(String detailType) { this.detailType = detailType; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
