package booknest.bl.external;

import booknest.bl.domain.Member;
import booknest.bl.domain.Reservation;
import booknest.bl.service.ReservationObserver;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * The Notification Service actor of the use cases, seen through one stable interface.
 * GRASP: Protected Variations - email, SMS or app messages can be swapped without touching controllers.
 * OOP: Abstraction + runtime Polymorphism - EmailNotifier and SmsNotifier answer notify() differently.
 * GoF: Observer - every Notifier is also a ReservationObserver of ReservationQueue.
 */
public interface Notifier extends ReservationObserver {

    DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM yyyy");

    /** Class diagram: + notify(member, message) : Boolean. true when the message was delivered. */
    boolean notify(Member member, String message);

    /** EMAIL, SMS or APP (stored in NOTIFICATION.channel). */
    String getChannel();

    /** SD-03 2.3 notifyCopyReady(member, holdUntil) */
    default boolean notifyCopyReady(Member member, LocalDate holdUntil) {
        return notify(member, "A copy you reserved is ready at the counter. Please collect it by "
                + DAY.format(holdUntil) + ".");
    }

    /** SD-10 4.5 notifyMember(m, change) */
    default boolean notifyMember(Member member, String change) {
        return notify(member, "Your library account was updated: " + change);
    }

    /** Observer callback: a returned copy is now held for this reservation. */
    @Override
    default void copyHeld(Reservation reservation) {
        notify(reservation.getMember(), "\"" + reservation.getTitle().getName() + "\" (copy "
                + reservation.getHeldCopy().getAccessionNo() + ") is being held for you until "
                + DAY.format(reservation.getHoldExpiryDate()) + ".");
    }
}
