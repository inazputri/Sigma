package sigma.model;

import java.time.LocalDateTime;

public class Reservasi {
    public enum Status {
        PENDING,
        APPROVED,
        REJECTED,
        CANCELLED,
        COMPLETED
    }

    private long reservationId;
    private long userId;
    private long buildingId;
    private Long verifiedBy;
    private String purpose;
    private int participantCount;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Status status = Status.PENDING;
    private String cancellationReason;
    private String rejectionReason;
    private LocalDateTime verifiedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    public Reservasi () {

    }

    public Reservasi (long userId, long buildingId, String purpose, int participantCount, LocalDateTime startTime, LocalDateTime endTime) {
        this.userId = userId;
        this.buildingId = buildingId;
        this.purpose = purpose;
        this.participantCount = participantCount;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = Status.PENDING;
    }

    public boolean isTimeRangeValid () {
        return startTime != null && endTime != null && startTime.isBefore(endTime);
    }

    public boolean overlapsWith (LocalDateTime otherStart, LocalDateTime otherEnd) {
        if (startTime == null || endTime == null || otherStart == null || otherEnd == null) {
            return false;
        }
        return startTime.isBefore(otherEnd) && endTime.isAfter(otherStart);
    }

    public boolean isPending () {
        return status == Status.PENDING;
    }

    public boolean isApproved () {
        return status == Status.APPROVED;
    }

    public long getReservationId () {
        return reservationId;
    }

    public void setReservationId (long reservationId) {
        this.reservationId = reservationId;
    }

    public long getUserId () {
        return userId;
    }

    public void setUserId (long userId) {
        this.userId = userId;
    }

    public long getBuildingId () {
        return buildingId;
    }

    public void setBuildingId (long buildingId) {
        this.buildingId = buildingId;
    }

    public Long getVerifiedBy () {
        return verifiedBy;
    }

    public void setVerifiedBy (Long verifiedBy) {
        this.verifiedBy = verifiedBy;
    }

    public String getPurpose () {
        return purpose;
    }

    public void setPurpose (String purpose) {
        this.purpose = purpose;
    }

    public int getParticipantCount () {
        return participantCount;
    }

    public void setParticipantCount (int participantCount) {
        this.participantCount = participantCount;
    }

    public LocalDateTime getStartTime () {
        return startTime;
    }

    public void setStartTime (LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime () {
        return endTime;
    }

    public void setEndTime (LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public Status getStatus () {
        return status;
    }

    public void setStatus (Status status) {
        this.status = status;
    }

    public String getCancellationReason () {
        return cancellationReason;
    }

    public void setCancellationReason (String cancellationReason) {
        this.cancellationReason = cancellationReason;
    }

    public String getRejectionReason () {
        return rejectionReason;
    }

    public void setRejectionReason (String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public LocalDateTime getVerifiedAt () {
        return verifiedAt;
    }

    public void setVerifiedAt (LocalDateTime verifiedAt) {
        this.verifiedAt = verifiedAt;
    }

    public LocalDateTime getCreatedAt () {
        return createdAt;
    }

    public void setCreatedAt (LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt () {
        return updatedAt;
    }

    public void setUpdatedAt (LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override 
    public String toString () {
        return "Reservasi {id=" + reservationId + ", userId=" + userId + ", buildingId=" + buildingId + ", start=" + startTime + ", end=" + endTime + ", status=" + status + "}";
    }

}