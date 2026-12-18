import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Core reservation engine managing room inventory, availability, search, booking,
 * cancellation, booking details formatting, and File I/O persistence.
 */
public class HotelSystem {
    private final List<Room> rooms = new ArrayList<>();
    private final List<Booking> bookings = new ArrayList<>();
    private int bookingSeq = 1001;

    public HotelSystem() {
        seedRooms();
    }

    private void seedRooms() {
        rooms.clear();
        rooms.add(new Room(101, Room.Category.STANDARD));
        rooms.add(new Room(102, Room.Category.STANDARD));
        rooms.add(new Room(103, Room.Category.STANDARD));
        rooms.add(new Room(201, Room.Category.DELUXE));
        rooms.add(new Room(202, Room.Category.DELUXE));
        rooms.add(new Room(301, Room.Category.SUITE));
        rooms.add(new Room(302, Room.Category.SUITE));
    }

    public List<Room> getAllRooms() {
        return Collections.unmodifiableList(rooms);
    }

    public List<Booking> getAllBookings() {
        return Collections.unmodifiableList(bookings);
    }

    public Room findRoom(int roomNumber) {
        for (Room r : rooms) {
            if (r.getRoomNumber() == roomNumber) return r;
        }
        return null;
    }

    public Room addRoom(int roomNumber, Room.Category category) {
        if (findRoom(roomNumber) != null) {
            throw new IllegalArgumentException("Room " + roomNumber + " already exists.");
        }
        Room room = new Room(roomNumber, category, true);
        rooms.add(room);
        return room;
    }

    public Room setRoomAvailability(int roomNumber, boolean available) {
        Room room = findRoom(roomNumber);
        if (room == null) {
            throw new IllegalArgumentException("Room " + roomNumber + " does not exist.");
        }
        room.setAvailable(available);
        return room;
    }

    public Booking findBooking(String bookingId) {
        if (bookingId == null) return null;
        for (Booking b : bookings) {
            if (b.getBookingId().equalsIgnoreCase(bookingId.trim())) {
                return b;
            }
        }
        return null;
    }

    public boolean isRoomAvailable(int roomNumber, LocalDate checkIn, LocalDate checkOut) {
        if (!checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("Check-out date must be after check-in date.");
        }
        Room room = findRoom(roomNumber);
        if (room == null || !room.isAvailable()) {
            return false;
        }
        for (Booking b : bookings) {
            if (b.getRoomNumber() == roomNumber && b.overlaps(checkIn, checkOut)) {
                return false;
            }
        }
        return true;
    }

    public List<Room> searchAvailableRooms(Room.Category category, LocalDate checkIn, LocalDate checkOut) {
        List<Room> available = new ArrayList<>();
        for (Room r : rooms) {
            if (category != null && r.getCategory() != category) continue;
            if (isRoomAvailable(r.getRoomNumber(), checkIn, checkOut)) {
                available.add(r);
            }
        }
        return available;
    }

    public Booking bookRoom(String guestName, String guestEmail, int roomNumber,
                            LocalDate checkIn, LocalDate checkOut, String cardNumber) {
        if (guestName == null || guestName.isBlank()) {
            throw new IllegalArgumentException("Guest name is required.");
        }
        Room room = findRoom(roomNumber);
        if (room == null) {
            throw new IllegalArgumentException("Room " + roomNumber + " does not exist.");
        }
        if (!room.isAvailable()) {
            throw new IllegalStateException("Room " + roomNumber + " is currently under maintenance.");
        }
        if (!isRoomAvailable(roomNumber, checkIn, checkOut)) {
            throw new IllegalStateException("Room " + roomNumber + " is not available for selected dates.");
        }

        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        double subtotal = nights * room.getNightlyRate();
        PaymentProcessor.PaymentReceipt receipt = PaymentProcessor.processCardPayment(subtotal, cardNumber);

        String id = "BK-" + (bookingSeq++);
        Booking booking = new Booking(
                id, guestName.trim(), guestEmail == null ? "" : guestEmail.trim(),
                roomNumber, room.getCategory(), checkIn, checkOut,
                receipt.totalCharged, receipt.receiptId, Booking.Status.CONFIRMED
        );
        bookings.add(booking);
        return booking;
    }

    public double cancelBooking(String bookingId) {
        Booking booking = findBooking(bookingId);
        if (booking == null) {
            throw new IllegalArgumentException("Booking not found: " + bookingId);
        }
        booking.cancel();
        return PaymentProcessor.calculateRefund(booking);
    }

    public String formatBookingDetails(String bookingId) {
        Booking b = findBooking(bookingId);
        if (b == null) {
            throw new IllegalArgumentException("Booking not found: " + bookingId);
        }
        Room r = findRoom(b.getRoomNumber());
        double nightly = r != null ? r.getNightlyRate() : b.getCategory().getNightlyRate();
        double subtotal = nightly * b.getNights();
        double tax = Math.round(subtotal * PaymentProcessor.TAX_RATE * 100.0) / 100.0;

        StringBuilder sb = new StringBuilder();
        sb.append("--------------------------------------------------\n");
        sb.append("BOOKING DETAILS : ").append(b.getBookingId()).append(" (").append(b.getStatus()).append(")\n");
        sb.append("--------------------------------------------------\n");
        sb.append("Guest           : ").append(b.getGuestName()).append("\n");
        if (!b.getGuestEmail().isBlank()) {
            sb.append("Email           : ").append(b.getGuestEmail()).append("\n");
        }
        sb.append("Room            : #").append(b.getRoomNumber()).append(" (").append(b.getCategory()).append(")\n");
        sb.append("Stay Dates      : ").append(b.getCheckIn()).append(" to ").append(b.getCheckOut())
          .append(" (").append(b.getNights()).append(" nights)\n");
        sb.append(String.format("Room Subtotal   : $%.2f ($%.2f x %d)%n", subtotal, nightly, b.getNights()));
        sb.append(String.format("Occupancy Tax   : $%.2f (12%%)%n", tax));
        sb.append(String.format("Total Paid      : $%.2f%n", b.getTotalAmount()));
        sb.append("Payment Receipt : ").append(b.getPaymentReceipt()).append("\n");
        if (b.getStatus() == Booking.Status.CANCELLED) {
            sb.append(String.format("Refund Issued   : $%.2f (90%% policy)%n", PaymentProcessor.calculateRefund(b)));
        }
        sb.append("--------------------------------------------------");
        return sb.toString();
    }

    public void saveBookings(File file) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("SEQ|" + bookingSeq);
            writer.newLine();
            for (Room r : rooms) {
                writer.write(r.toRecordLine());
                writer.newLine();
            }
            for (Booking b : bookings) {
                writer.write(b.toRecordLine());
                writer.newLine();
            }
        }
    }

    public void loadBookings(File file) throws IOException {
        bookings.clear();
        List<Room> loadedRooms = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("SEQ|")) {
                    bookingSeq = Integer.parseInt(line.substring(4));
                } else if (line.startsWith("ROOM|")) {
                    loadedRooms.add(Room.fromRecordLine(line));
                } else if (!line.isBlank()) {
                    bookings.add(Booking.fromRecordLine(line));
                }
            }
        }
        if (!loadedRooms.isEmpty()) {
            rooms.clear();
            rooms.addAll(loadedRooms);
        }
    }
}
