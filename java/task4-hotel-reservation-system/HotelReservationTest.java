import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

/**
 * Comprehensive verification suite for Task 4: Hotel Reservation System.
 */
public class HotelReservationTest {
    private static int passed = 0;
    private static int failed = 0;

    private static void assertEquals(double expected, double actual, double delta, String label) {
        if (Math.abs(expected - actual) <= delta) {
            passed++;
            System.out.println("[PASS] " + label + " (expected=" + expected + ", actual=" + actual + ")");
        } else {
            failed++;
            System.err.println("[FAIL] " + label + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void assertTrue(boolean condition, String label) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + label);
        } else {
            failed++;
            System.err.println("[FAIL] " + label);
        }
    }

    public static void main(String[] args) throws IOException {
        System.out.println("Running HotelReservationTest...");
        HotelSystem hotel = new HotelSystem();
        LocalDate in = LocalDate.of(2026, 12, 24);
        LocalDate out = LocalDate.of(2026, 12, 27); // 3 nights

        // Test 1: Room categorization & initial search
        List<Room> standard = hotel.searchAvailableRooms(Room.Category.STANDARD, in, out);
        List<Room> deluxe = hotel.searchAvailableRooms(Room.Category.DELUXE, in, out);
        List<Room> suites = hotel.searchAvailableRooms(Room.Category.SUITE, in, out);
        assertTrue(standard.size() == 3 && deluxe.size() == 2 && suites.size() == 2,
                "Room categorization separates Standard (3), Deluxe (2), and Suite (2)");

        // Test 2: Book room & verify payment simulation (3 * $380 = $1140 + 12% tax = $1276.80)
        Booking booking = hotel.bookRoom("Claire Sterling", "claire@example.com", 301, in, out, "4111222233334444");
        assertEquals(1276.80, booking.getTotalAmount(), 0.01, "Total amount includes 12% tax for 3-night Suite");
        assertTrue(booking.getStatus() == Booking.Status.CONFIRMED, "Booking status is CONFIRMED");
        assertTrue(booking.getPaymentReceipt().startsWith("RCP-"), "Payment receipt ID generated");

        // Test 3: Payment card validation rejects invalid cards
        boolean invalidCardRejected = false;
        try {
            hotel.bookRoom("Test Guest", "t@example.com", 101, in, out, "123");
        } catch (IllegalArgumentException e) {
            invalidCardRejected = true;
        }
        assertTrue(invalidCardRejected, "Rejects invalid card number in payment simulation");

        // Test 4: Double-booking prevention on overlapping dates vs allowed back-to-back dates
        boolean doubleBookedBlocked = false;
        try {
            hotel.bookRoom("Another Guest", "other@example.com", 301,
                    LocalDate.of(2026, 12, 25), LocalDate.of(2026, 12, 28), "4111222233334444");
        } catch (IllegalStateException e) {
            doubleBookedBlocked = true;
        }
        assertTrue(doubleBookedBlocked, "Blocks overlapping reservation for same room");
        assertTrue(hotel.isRoomAvailable(301, out, out.plusDays(2)),
                "Allows back-to-back booking starting on previous check-out date");

        // Test 5: Booking details view formatting
        String details = hotel.formatBookingDetails(booking.getBookingId());
        assertTrue(details.contains("Claire Sterling") && details.contains(booking.getPaymentReceipt())
                && details.contains("$1276.80"), "Booking details view contains guest, receipt, and total");

        // Test 6: Room management (add room & maintenance toggle)
        hotel.addRoom(303, Room.Category.SUITE);
        assertTrue(hotel.searchAvailableRooms(Room.Category.SUITE, in, out).size() == 2,
                "Added Suite 303 appears in available suite search (302 + 303)");
        hotel.setRoomAvailability(303, false);
        assertTrue(!hotel.isRoomAvailable(303, in, out),
                "Room marked under maintenance is excluded from availability");

        // Test 7: File I/O persistence preserves both room availability and bookings
        File tempFile = File.createTempFile("hotel_test_", ".txt");
        tempFile.deleteOnExit();
        hotel.saveBookings(tempFile);

        HotelSystem reloaded = new HotelSystem();
        reloaded.loadBookings(tempFile);
        Booking fetched = reloaded.findBooking(booking.getBookingId());
        Room reloaded303 = reloaded.findRoom(303);
        assertTrue(fetched != null && fetched.getGuestName().equals("Claire Sterling"),
                "File I/O preserves confirmed booking");
        assertTrue(reloaded303 != null && !reloaded303.isAvailable(),
                "File I/O preserves custom room and maintenance availability state");

        // Test 8: Cancellation frees room, calculates 90% refund, and rejects double-cancel
        double refund = reloaded.cancelBooking(booking.getBookingId());
        assertEquals(1149.12, refund, 0.01, "90% refund calculated on cancellation");
        assertTrue(reloaded.isRoomAvailable(301, in, out), "Cancelled room becomes available again");

        boolean doubleCancelBlocked = false;
        try {
            reloaded.cancelBooking(booking.getBookingId());
        } catch (IllegalStateException e) {
            doubleCancelBlocked = true;
        }
        assertTrue(doubleCancelBlocked, "Rejects cancelling an already cancelled booking");

        System.out.println("\nSummary: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
