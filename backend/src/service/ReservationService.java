package service;

import model.Reservation;
import model.ReservationStatus;
import model.User;
import exception.InvalidReservationException;
import exception.StorageFullException;

public class ReservationService {

    private Reservation[] reservations = new Reservation[2000];

    private int reservationCount = 0;

    public Reservation findById(String reservationId) {

        for (int i = 0; i < reservationCount; i++) {

            if (reservations[i].getReservationId().equals(reservationId)) {

                return reservations[i];
            }
        }

        return null;
    }

    public Reservation[] listFor(User actor) {

    Reservation[] temp = new Reservation[reservationCount];

    int count = 0;

    for (int i = 0; i < reservationCount; i++) {

        Reservation r = reservations[i];

        if (actor.getRole().equals("STUDENT")
                && r.getStudentId().equals(actor.getUserId())) {

            temp[count] = r;
            count++;

        } else if (actor.getRole().equals("CAFETERIA")
                && r.getCafeteriaId().equals(actor.getUserId())) {

            temp[count] = r;
            count++;

        } else if (actor.getRole().equals("ADMIN")) {

            temp[count] = r;
            count++;
        }
    }

    Reservation[] result = new Reservation[count];

    for (int i = 0; i < count; i++) {
        result[i] = temp[i];
    }

    return result;
}

public Reservation[] listCollected() {

    int count = 0;

    for (int i = 0; i < reservationCount; i++) {

        if (reservations[i].getStatus() == ReservationStatus.COLLECTED) {
            count++;
        }
    }

    Reservation[] result = new Reservation[count];

    int index = 0;

    for (int i = 0; i < reservationCount; i++) {

        if (reservations[i].getStatus() == ReservationStatus.COLLECTED) {

            result[index] = reservations[i];
            index++;
        }
    }

    return result;
}
public void expireDue() {

    for (int i = 0; i < reservationCount; i++) {

        Reservation r = reservations[i];

        if (r.getStatus() == ReservationStatus.RESERVED
                && r.isExpired()) {

            r.markExpired();
        }
    }
}
public Reservation collect(User actor, String reservationId)
        throws InvalidReservationException {

    if (actor == null || !actor.isActive()
            || !actor.getRole().equals("CAFETERIA")) {

        throw new InvalidReservationException(
                "Only active cafeteria users can confirm collection.");
    }

    expireDue();

    Reservation r = findById(reservationId);

    if (r == null) {

        throw new InvalidReservationException(
                "Reservation not found.");
    }

    if (!r.getCafeteriaId().equals(actor.getUserId())) {

        throw new InvalidReservationException(
                "This reservation does not belong to your cafeteria.");
    }

    if (r.getStatus() != ReservationStatus.RESERVED) {

        throw new InvalidReservationException(
                "This reservation cannot be collected.");
    }

    if (r.isExpired()) {

        throw new InvalidReservationException(
                "Collection deadline has passed.");
    }

    r.markCollected();

    return r;
}
}
