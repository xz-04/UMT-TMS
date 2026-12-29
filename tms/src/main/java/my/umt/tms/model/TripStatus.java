
package my.umt.tms.model;

// Defines the possible statuses of a transport trip.
public enum TripStatus {

    // Trip has been created but vehicle and driver assignments are not yet
    // completed.
    AWAITING_ASSIGNMENT,

    // Vehicle and driver have been assigned to the trip.
    ASSIGNED,

    // Trip is currently in progress.
    ONGOING,

    // Trip has been successfully completed.
    COMPLETED,

    // Trip has been cancelled.
    CANCELLED
}
