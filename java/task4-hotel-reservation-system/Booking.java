import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Represents a hotel room reservation with dates, payment receipt, and status.
 */
public class Booking {
    public enum Status { CONFIRMED, CANCELLED }

    private final String bookingId;
    private final String guestName;
    private final String guestEmail;
    private final int roomNumber;
    private final Room.Category category;
    private final LocalDate checkIn;
    private final LocalDate checkOut;
    private final double totalAmount;
    private final String paymentReceipt;
    private Status status;

    public Booking(String bookingId, String guestName, String guestEmail,
                   int roomNumber, Room.Category category,
                   LocalDate checkIn, LocalDate checkOut,
                   double totalAmount, String paymentReceipt, Status status) {
        this.bookingId = bookingId;
        this.guestName = guestName;
        this.guestEmail = guestEmail;
        this.roomNumber = roomNumber;
        this.category = category;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.totalAmount = totalAmount;
        this.paymentReceipt = paymentReceipt;
        this.status = status;
    }

    public String getBookingId() { return bookingId; }
    public String getGuestName() { return guestName; }
    public String getGuestEmail() { return guestEmail; }
    public int getRoomNumber() { return roomNumber; }
    public Room.Category getCategory() { return category; }
    public LocalDate getCheckIn() { return checkIn; }
    public LocalDate getCheckOut() { return checkOut; }
    public long getNights() { return ChronoUnit.DAYS.between(checkIn, checkOut); }
    public double getTotalAmount() { return totalAmount; }
    public String getPaymentReceipt() { return paymentReceipt; }
    public Status getStatus() { return status; }

    public void cancel() {
        if (this.status == Status.CANCELLED) {
            throw new IllegalStateException("Booking " + bookingId + " is already cancelled.");
        }
        this.status = Status.CANCELLED;
    }

    public boolean overlaps(LocalDate start, LocalDate end) {
        return status == Status.CONFIRMED && checkIn.isBefore(end) && start.isBefore(checkOut);
    }

    public String toRecordLine() {
        return String.join("|",
                bookingId, guestName, guestEmail,
                String.valueOf(roomNumber), category.name(),
                checkIn.toString(), checkOut.toString(),
                String.format("%.2f", totalAmount), paymentReceipt, status.name());
    }

    public static Booking fromRecordLine(String line) {
        String[] p = line.split("\\|");
        return new Booking(
                p[0], p[1], p[2],
                Integer.parseInt(p[3]),
                Room.Category.valueOf(p[4]),
                LocalDate.parse(p[5]),
                LocalDate.parse(p[6]),
                Double.parseDouble(p[7]),
                p[8],
                Status.valueOf(p[9])
        );
    }

    @Override
    public String toString() {
        return String.format("%s | %-16s | Room %d (%-8s) | %s -> %s (%d nights) | $%.2f | %s | %s",
                bookingId, guestName, roomNumber, category.name(),
                checkIn, checkOut, getNights(), totalAmount, paymentReceipt, status);
    }
}
