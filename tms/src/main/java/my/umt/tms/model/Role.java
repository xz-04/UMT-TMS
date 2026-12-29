
package my.umt.tms.model;

// Defines the available user roles in UMT-TMS.
public enum Role {

    // Represents registered UMT staff who can submit and manage their transport
    // bookings.
    STAFF,

    // Represents Pusat Tanggungjawab (PTj) users who review and approve or reject
    // bookings.
    PTJ,

    // Represents Transport Officers who manage bookings, vehicle assignments, and
    // transport operations.
    TRANSPORT_OFFICER,

    // Represents drivers who view assigned trips and manage their transport-related
    // responsibilities.
    DRIVER
}
