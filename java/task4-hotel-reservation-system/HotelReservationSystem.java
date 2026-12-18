import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/**
 * Task 4: Hotel Reservation System
 * Supports room search by category, room management, reservation creation with payment simulation,
 * booking details view, cancellation with refund calculation, File I/O persistence, and JSON API mode.
 */
public class HotelReservationSystem {
    private static final String BOOKINGS_FILE = "hotel_bookings.txt";

    private static String jsonEscape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    private static String toJson(HotelSystem hotel, List<Room> searchResults, String message, Double lastRefund) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"message\":\"").append(jsonEscape(message)).append("\",");
        sb.append("\"taxRate\":").append(PaymentProcessor.TAX_RATE).append(",");
        if (lastRefund != null) {
            sb.append("\"lastRefund\":").append(String.format(Locale.US, "%.2f", lastRefund)).append(",");
        } else {
            sb.append("\"lastRefund\":null,");
        }

        sb.append("\"allRooms\":[");
        List<Room> inventory = hotel.getAllRooms();
        for (int i = 0; i < inventory.size(); i++) {
            Room r = inventory.get(i);
            if (i > 0) sb.append(",");
            sb.append("{")
              .append("\"roomNumber\":").append(r.getRoomNumber()).append(",")
              .append("\"category\":\"").append(r.getCategory().name()).append("\",")
              .append("\"nightlyRate\":").append(String.format(Locale.US, "%.2f", r.getNightlyRate())).append(",")
              .append("\"amenities\":\"").append(jsonEscape(r.getAmenities())).append("\",")
              .append("\"available\":").append(r.isAvailable())
              .append("}");
        }
        sb.append("],");

        sb.append("\"rooms\":[");
        List<Room> roomsToShow = searchResults != null ? searchResults : hotel.getAllRooms();
        int shown = 0;
        for (Room r : roomsToShow) {
            if (searchResults == null && !r.isAvailable()) continue;
            if (shown++ > 0) sb.append(",");
            sb.append("{")
              .append("\"roomNumber\":").append(r.getRoomNumber()).append(",")
              .append("\"category\":\"").append(r.getCategory().name()).append("\",")
              .append("\"nightlyRate\":").append(String.format(Locale.US, "%.2f", r.getNightlyRate())).append(",")
              .append("\"amenities\":\"").append(jsonEscape(r.getAmenities())).append("\",")
              .append("\"available\":").append(r.isAvailable())
              .append("}");
        }
        sb.append("],");

        sb.append("\"bookings\":[");
        List<Booking> all = hotel.getAllBookings();
        for (int i = all.size() - 1; i >= 0; i--) {
            Booking b = all.get(i);
            if (i < all.size() - 1) sb.append(",");
            Room rm = hotel.findRoom(b.getRoomNumber());
            double nightly = rm != null ? rm.getNightlyRate() : b.getCategory().getNightlyRate();
            double subtotal = nightly * b.getNights();
            double tax = Math.round(subtotal * PaymentProcessor.TAX_RATE * 100.0) / 100.0;
            sb.append("{")
              .append("\"bookingId\":\"").append(jsonEscape(b.getBookingId())).append("\",")
              .append("\"guestName\":\"").append(jsonEscape(b.getGuestName())).append("\",")
              .append("\"guestEmail\":\"").append(jsonEscape(b.getGuestEmail())).append("\",")
              .append("\"roomNumber\":").append(b.getRoomNumber()).append(",")
              .append("\"category\":\"").append(b.getCategory().name()).append("\",")
              .append("\"checkIn\":\"").append(b.getCheckIn().toString()).append("\",")
              .append("\"checkOut\":\"").append(b.getCheckOut().toString()).append("\",")
              .append("\"nights\":").append(b.getNights()).append(",")
              .append("\"subtotal\":").append(String.format(Locale.US, "%.2f", subtotal)).append(",")
              .append("\"tax\":").append(String.format(Locale.US, "%.2f", tax)).append(",")
              .append("\"totalAmount\":").append(String.format(Locale.US, "%.2f", b.getTotalAmount())).append(",")
              .append("\"paymentReceipt\":\"").append(jsonEscape(b.getPaymentReceipt())).append("\",")
              .append("\"status\":\"").append(b.getStatus().name()).append("\"")
              .append("}");
        }
        sb.append("]}");
        return sb.toString();
    }

    public static void runDemo() {
        HotelSystem hotel = new HotelSystem();
        LocalDate checkIn = LocalDate.of(2026, 12, 20);
        LocalDate checkOut = LocalDate.of(2026, 12, 23);

        System.out.println("=== Hotel Reservation System Demo ===");
        System.out.println("\nSearching DELUXE rooms for " + checkIn + " to " + checkOut + ":");
        for (Room r : hotel.searchAvailableRooms(Room.Category.DELUXE, checkIn, checkOut)) {
            System.out.println("  " + r);
        }

        Booking b1 = hotel.bookRoom("Elena Rostova", "elena@example.com", 201, checkIn, checkOut, "4111111111114242");
        System.out.println("\nConfirmed Booking 1 Details:");
        System.out.println(hotel.formatBookingDetails(b1.getBookingId()));

        Booking b2 = hotel.bookRoom("Marcus Vance", "marcus@example.com", 301, checkIn, checkOut, "5500000000008888");
        System.out.println("\nConfirmed Booking 2:\n  " + b2);

        System.out.println("\nRemaining DELUXE rooms for same dates:");
        for (Room r : hotel.searchAvailableRooms(Room.Category.DELUXE, checkIn, checkOut)) {
            System.out.println("  " + r);
        }

        double refund = hotel.cancelBooking(b1.getBookingId());
        System.out.printf("%nCancelled %s -> Refund issued: $%.2f%n", b1.getBookingId(), refund);

        System.out.println("\nFinal Bookings Ledger:");
        for (Booking b : hotel.getAllBookings()) {
            System.out.println("  " + b);
        }
    }

    public static void main(String[] args) {
        if (args.length >= 3 && "--api".equals(args[0])) {
            File file = new File(args[1]);
            String action = args[2];
            HotelSystem hotel = new HotelSystem();
            try {
                if (file.exists()) {
                    hotel.loadBookings(file);
                } else {
                    LocalDate dIn = LocalDate.now().plusDays(2);
                    LocalDate dOut = LocalDate.now().plusDays(5);
                    hotel.bookRoom("Elena Rostova", "elena@example.com", 201, dIn, dOut, "4111111111114242");
                    hotel.saveBookings(file);
                }

                List<Room> searchResults = null;
                String message = "Loaded hotel inventory and reservations.";
                Double refund = null;

                switch (action) {
                    case "list":
                        break;
                    case "search": {
                        String catStr = args.length > 3 ? args[3].trim().toUpperCase() : "ALL";
                        LocalDate in = LocalDate.parse(args.length > 4 ? args[4] : LocalDate.now().plusDays(1).toString());
                        LocalDate out = LocalDate.parse(args.length > 5 ? args[5] : LocalDate.now().plusDays(3).toString());
                        Room.Category cat = ("ALL".equals(catStr) || catStr.isEmpty()) ? null : Room.Category.valueOf(catStr);
                        searchResults = hotel.searchAvailableRooms(cat, in, out);
                        message = "Found " + searchResults.size() + " available room(s) for " + in + " to " + out + ".";
                        break;
                    }
                    case "book": {
                        String guestName = args.length > 3 ? args[3] : "";
                        String guestEmail = args.length > 4 ? args[4] : "";
                        int roomNo = Integer.parseInt(args.length > 5 ? args[5] : "0");
                        LocalDate in = LocalDate.parse(args.length > 6 ? args[6] : "");
                        LocalDate out = LocalDate.parse(args.length > 7 ? args[7] : "");
                        String card = args.length > 8 ? args[8] : "";
                        Booking created = hotel.bookRoom(guestName, guestEmail, roomNo, in, out, card);
                        hotel.saveBookings(file);
                        message = "Confirmed " + created.getBookingId() + " for Room " + created.getRoomNumber()
                                + " (Receipt " + created.getPaymentReceipt() + ", Total $"
                                + String.format(Locale.US, "%.2f", created.getTotalAmount()) + ").";
                        break;
                    }
                    case "cancel": {
                        String bookingId = args.length > 3 ? args[3] : "";
                        refund = hotel.cancelBooking(bookingId);
                        hotel.saveBookings(file);
                        message = "Cancelled " + bookingId + ". Simulated 90% refund: $"
                                + String.format(Locale.US, "%.2f", refund) + ".";
                        break;
                    }
                    case "add-room": {
                        int roomNo = Integer.parseInt(args.length > 3 ? args[3] : "0");
                        Room.Category cat = Room.Category.valueOf((args.length > 4 ? args[4] : "STANDARD").toUpperCase());
                        hotel.addRoom(roomNo, cat);
                        hotel.saveBookings(file);
                        message = "Added Room " + roomNo + " (" + cat.name() + ").";
                        break;
                    }
                    case "toggle-room": {
                        int roomNo = Integer.parseInt(args.length > 3 ? args[3] : "0");
                        Room target = hotel.findRoom(roomNo);
                        if (target == null) {
                            throw new IllegalArgumentException("Room " + roomNo + " does not exist.");
                        }
                        hotel.setRoomAvailability(roomNo, !target.isAvailable());
                        hotel.saveBookings(file);
                        message = "Room " + roomNo + " marked " + (target.isAvailable() ? "AVAILABLE" : "MAINTENANCE") + ".";
                        break;
                    }
                    case "reset": {
                        hotel = new HotelSystem();
                        hotel.saveBookings(file);
                        message = "Reset rooms and cleared all reservations.";
                        break;
                    }
                    default:
                        throw new IllegalArgumentException("Unknown action: " + action);
                }

                System.out.println(toJson(hotel, searchResults, message, refund));
            } catch (Exception e) {
                System.out.println("{\"error\":\"" + jsonEscape(e.getMessage()) + "\"}");
                System.exit(1);
            }
            return;
        }

        if (args.length > 0 && "--demo".equals(args[0])) {
            runDemo();
            return;
        }

        HotelSystem hotel = new HotelSystem();
        File file = new File(BOOKINGS_FILE);
        if (file.exists()) {
            try {
                hotel.loadBookings(file);
                System.out.println("Loaded hotel state from " + BOOKINGS_FILE);
            } catch (IOException ignored) {
                // Start fresh if unreadable
            }
        }

        Scanner scanner = new Scanner(System.in);
        System.out.println("=== Hotel Reservation System ===");
        boolean running = true;
        while (running) {
            System.out.println("\n1. Search Available Rooms");
            System.out.println("2. Book a Room");
            System.out.println("3. View Booking Details");
            System.out.println("4. Cancel Reservation");
            System.out.println("5. Manage Rooms (List / Add / Toggle Availability)");
            System.out.println("6. Save & Exit");
            System.out.print("Choose an option: ");

            if (!scanner.hasNextLine()) break;
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    try {
                        System.out.print("Category (STANDARD, DELUXE, SUITE, or ALL): ");
                        String catInput = scanner.nextLine().trim().toUpperCase();
                        Room.Category cat = "ALL".equals(catInput) || catInput.isEmpty()
                                ? null : Room.Category.valueOf(catInput);
                        System.out.print("Check-in (YYYY-MM-DD): ");
                        LocalDate in = LocalDate.parse(scanner.nextLine().trim());
                        System.out.print("Check-out (YYYY-MM-DD): ");
                        LocalDate out = LocalDate.parse(scanner.nextLine().trim());
                        List<Room> rooms = hotel.searchAvailableRooms(cat, in, out);
                        if (rooms.isEmpty()) {
                            System.out.println("No rooms available for those dates.");
                        } else {
                            rooms.forEach(System.out::println);
                        }
                    } catch (Exception e) {
                        System.out.println("Search error: " + e.getMessage());
                    }
                    break;
                case "2":
                    try {
                        System.out.print("Guest Name: ");
                        String name = scanner.nextLine();
                        System.out.print("Guest Email: ");
                        String email = scanner.nextLine();
                        System.out.print("Room Number: ");
                        int roomNo = Integer.parseInt(scanner.nextLine().trim());
                        System.out.print("Check-in (YYYY-MM-DD): ");
                        LocalDate in = LocalDate.parse(scanner.nextLine().trim());
                        System.out.print("Check-out (YYYY-MM-DD): ");
                        LocalDate out = LocalDate.parse(scanner.nextLine().trim());
                        System.out.print("Card Number (12-19 digits): ");
                        String card = scanner.nextLine();
                        Booking booking = hotel.bookRoom(name, email, roomNo, in, out, card);
                        hotel.saveBookings(file);
                        System.out.println("Reservation confirmed!");
                        System.out.println(hotel.formatBookingDetails(booking.getBookingId()));
                    } catch (Exception e) {
                        System.out.println("Booking failed: " + e.getMessage());
                    }
                    break;
                case "3":
                    System.out.print("Enter Booking ID (or press Enter for all): ");
                    String id = scanner.nextLine().trim();
                    if (id.isEmpty()) {
                        if (hotel.getAllBookings().isEmpty()) {
                            System.out.println("No bookings found.");
                        } else {
                            hotel.getAllBookings().forEach(System.out::println);
                        }
                    } else {
                        try {
                            System.out.println(hotel.formatBookingDetails(id));
                        } catch (Exception e) {
                            System.out.println(e.getMessage());
                        }
                    }
                    break;
                case "4":
                    try {
                        System.out.print("Enter Booking ID to cancel: ");
                        String cancelId = scanner.nextLine().trim();
                        double refund = hotel.cancelBooking(cancelId);
                        hotel.saveBookings(file);
                        System.out.printf("Booking %s cancelled. Simulated refund: $%.2f%n", cancelId, refund);
                    } catch (Exception e) {
                        System.out.println("Cancellation failed: " + e.getMessage());
                    }
                    break;
                case "5":
                    try {
                        System.out.println("\nCurrent Room Inventory:");
                        hotel.getAllRooms().forEach(System.out::println);
                        System.out.print("Enter (A)dd room, (T)oggle availability, or Enter to return: ");
                        String sub = scanner.nextLine().trim().toUpperCase();
                        if ("A".equals(sub)) {
                            System.out.print("New Room Number: ");
                            int num = Integer.parseInt(scanner.nextLine().trim());
                            System.out.print("Category (STANDARD, DELUXE, SUITE): ");
                            Room.Category cat = Room.Category.valueOf(scanner.nextLine().trim().toUpperCase());
                            hotel.addRoom(num, cat);
                            hotel.saveBookings(file);
                            System.out.println("Added room " + num);
                        } else if ("T".equals(sub)) {
                            System.out.print("Room Number to toggle: ");
                            int num = Integer.parseInt(scanner.nextLine().trim());
                            Room r = hotel.findRoom(num);
                            if (r == null) {
                                System.out.println("Room not found.");
                            } else {
                                hotel.setRoomAvailability(num, !r.isAvailable());
                                hotel.saveBookings(file);
                                System.out.println("Updated: " + r);
                            }
                        }
                    } catch (Exception e) {
                        System.out.println("Room management error: " + e.getMessage());
                    }
                    break;
                case "6":
                    try {
                        hotel.saveBookings(file);
                        System.out.println("Hotel inventory & bookings saved to " + BOOKINGS_FILE);
                    } catch (IOException e) {
                        System.out.println("Save failed: " + e.getMessage());
                    }
                    running = false;
                    break;
                default:
                    System.out.println("Invalid option.");
            }
        }
        scanner.close();
    }
}
