
package hostel;

import java.time.LocalDate;

public class RoomRequest {

    private final int requestId;
    private final String studentId;
    private RoomType roomType;
    private final LocalDate submittedDate;
    private RequestStatus status;
    private LocalDate decisionDate;
    private Integer allocationId;

    // Constructor for a new request
    public RoomRequest(int requestId, String studentId,
                       RoomType roomType) {

        this(requestId, studentId, roomType,
                LocalDate.now(), RequestStatus.PENDING,
                null, null);
    }

    // Constructor for restoring saved requests
    RoomRequest(int requestId, String studentId,
                RoomType roomType, LocalDate submittedDate,
                RequestStatus status, LocalDate decisionDate,
                Integer allocationId) {

        if (requestId <= 0 || studentId == null
                || studentId.isBlank() || roomType == null
                || submittedDate == null || status == null) {

            throw new IllegalArgumentException(
                    "Invalid room request information.");
        }

        if ((status == RequestStatus.PENDING
                && decisionDate != null)
                || (status != RequestStatus.PENDING
                && decisionDate == null)
                || (decisionDate != null
                && decisionDate.isBefore(submittedDate))) {

            throw new IllegalArgumentException(
                    "Invalid request status or dates.");
        }

        if ((status == RequestStatus.APPROVED
                && (allocationId == null || allocationId <= 0))
                || (status != RequestStatus.APPROVED
                && allocationId != null)) {

            throw new IllegalArgumentException(
                    "Invalid allocation reference.");
        }

        this.requestId = requestId;
        this.studentId = studentId.trim();
        this.roomType = roomType;
        this.submittedDate = submittedDate;
        this.status = status;
        this.decisionDate = decisionDate;
        this.allocationId = allocationId;
    }

    public int getRequestId() {
        return requestId;
    }

    public String getStudentId() {
        return studentId;
    }

    public RoomType getRoomType() {
        return roomType;
    }

    public LocalDate getSubmittedDate() {
        return submittedDate;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public LocalDate getDecisionDate() {
        return decisionDate;
    }

    public Integer getAllocationId() {
        return allocationId;
    }

    public boolean isPending() {
        return status == RequestStatus.PENDING;
    }

    // Only pending requests can be updated
    void updateRoomType(RoomType newType)
            throws HostelException {

        ensurePending();

        if (newType == null) {
            throw new IllegalArgumentException(
                    "Select a room type.");
        }

        roomType = newType;
    }

    void approve(int allocationId)
            throws HostelException {

        if (allocationId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid allocation ID.");
        }

        completeRequest(RequestStatus.APPROVED);
        this.allocationId = allocationId;
    }

    void reject() throws HostelException {
        completeRequest(RequestStatus.REJECTED);
    }

    void cancel() throws HostelException {
        completeRequest(RequestStatus.CANCELLED);
    }

    private void ensurePending() throws HostelException {

        if (!isPending()) {
            throw new HostelException(
                    "This request has already been processed.");
        }
    }

    private void completeRequest(RequestStatus newStatus)
            throws HostelException {

        ensurePending();

        LocalDate today = LocalDate.now();

        if (today.isBefore(submittedDate)) {
            throw new HostelException(
                    "Invalid system date.");
        }

        status = newStatus;
        decisionDate = today;
    }
}
