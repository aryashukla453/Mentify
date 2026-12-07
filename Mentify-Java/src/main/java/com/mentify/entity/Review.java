package com.mentify.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Check;

/**
 * Feedback for one COMPLETED booking. UNIQUE(booking_id) guarantees at most one review per session;
 * the rating range is enforced by a database CHECK constraint as well as by validation.
 */
@Entity
@Table(name = "reviews")
@Check(constraints = "rating BETWEEN 1 AND 5")
public class Review extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mentor_id", nullable = false)
    private User mentor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mentee_id", nullable = false)
    private User mentee;

    @Column(nullable = false)
    private int rating;

    @Column(length = 500)
    private String comment;

    protected Review() {
    }

    public Review(Booking booking, int rating, String comment) {
        this.booking = booking;
        this.mentor = booking.getMentor();
        this.mentee = booking.getMentee();
        this.rating = rating;
        this.comment = comment;
    }

    public Booking getBooking() { return booking; }
    public User getMentor() { return mentor; }
    public User getMentee() { return mentee; }
    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
