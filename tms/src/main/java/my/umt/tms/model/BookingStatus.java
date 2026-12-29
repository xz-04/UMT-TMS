
package my.umt.tms.model;

// Defines the possible approval statuses of a transport booking.
public enum BookingStatus {

    // Booking has been submitted and is waiting for PTj review.
    PENDING,

    // Booking has been approved by PTj and is waiting for Transport Officer review.
    PTJ_APPROVED,

    // Booking has been approved by the Transport Officer.
    APPROVED,

    // Booking has been rejected by PTj or the Transport Officer.
    REJECTED
}
