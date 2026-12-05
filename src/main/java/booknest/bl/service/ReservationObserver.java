package booknest.bl.service;

import booknest.bl.domain.Reservation;

/**
 * GoF: Observer - the observer side. ReservationQueue (the subject) calls copyHeld()
 * when a returned copy is kept for the next member in the queue (UC-5 extension 1c).
 * Observers: every Notifier, and the dashboard's reservation panel in the UI.
 */
public interface ReservationObserver {

    void copyHeld(Reservation reservation);
}
