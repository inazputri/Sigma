package sigma.model;

import java.time.LocalDateTime;
import sigma.model.Reservasi.Status;

public class ReservationStatusHistory {
    private long historyId;
    private long reservationId;
    private long changedBy;
    private Status oldStatus;
    private Status newStatus;
    private String notes;
    private LocalDateTime changedAt;
    public ReservationStatusHistory () {
        
    }

    public ReservationStatusHistory (long reservationId, long changedBy, Status oldStatus, Status newStatus, String notes) {
        this.reservationId = reservationId;
        this.changedBy = changedBy;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.notes = notes;
    }

    public long getHistoryId () {
        return historyId;
    }

    public void setHistoryId (long historyId) {
        this.historyId = historyId;
    }

    public long getReservationId () {
        return reservationId;
    }

    public void setReservationId (long reservationId) {
        this.reservationId = reservationId;
    }

    public long getChangedBy () {
        return changedBy;
    }

    public void setChangedBy (long changedBy) {
        this.changedBy = changedBy;
    }

    public Status getOldStatus () {
        return oldStatus;
    }

    public void setOldStatus (Status oldStatus) {
        this.oldStatus = oldStatus;
    }

    public Status getNewStatus () {
        return newStatus;
    }

    public void setNewStatus (Status newStatus) {
        this.newStatus = newStatus;
    }

    public String getNotes () {
        return notes;
    }

    public void setNotes (String notes) {
        this.notes = notes;
    }

    public LocalDateTime getChangedAt () {
        return changedAt;
    }

    public void setChangedAt (LocalDateTime changedAt) {
        this.changedAt = changedAt;
    }

    @Override 
    public String toString () {
        return " ReservationStatusHistory{id=" + historyId + ", reservationId=" + reservationId + ", " + oldStatus + " -> " + newStatus + ", changedBy=" + changedBy + ", at=" + changedAt + ", notes=" + notes + "}";
    }
}
