/**
 * Represents a hotel room with category pricing, amenities, and operational availability.
 */
public class Room {
    public enum Category {
        STANDARD(120.00, "Queen Bed, Wi-Fi, Workspace"),
        DELUXE(210.00, "King Bed, City View, Breakfast Included"),
        SUITE(380.00, "Panoramic Suite, Living Lounge, Spa Access");

        private final double nightlyRate;
        private final String amenities;

        Category(double nightlyRate, String amenities) {
            this.nightlyRate = nightlyRate;
            this.amenities = amenities;
        }

        public double getNightlyRate() { return nightlyRate; }
        public String getAmenities() { return amenities; }
    }

    private final int roomNumber;
    private final Category category;
    private boolean available;

    public Room(int roomNumber, Category category) {
        this(roomNumber, category, true);
    }

    public Room(int roomNumber, Category category, boolean available) {
        if (roomNumber <= 0) {
            throw new IllegalArgumentException("Room number must be positive.");
        }
        this.roomNumber = roomNumber;
        this.category = category;
        this.available = available;
    }

    public int getRoomNumber() { return roomNumber; }
    public Category getCategory() { return category; }
    public double getNightlyRate() { return category.getNightlyRate(); }
    public String getAmenities() { return category.getAmenities(); }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    public String toRecordLine() {
        return String.join("|", "ROOM", String.valueOf(roomNumber), category.name(), String.valueOf(available));
    }

    public static Room fromRecordLine(String line) {
        String[] p = line.split("\\|");
        return new Room(
                Integer.parseInt(p[1]),
                Category.valueOf(p[2]),
                Boolean.parseBoolean(p[3])
        );
    }

    @Override
    public String toString() {
        return String.format("Room %-4d | %-8s | $%6.2f/night | %-11s | %s",
                roomNumber, category.name(), getNightlyRate(),
                available ? "AVAILABLE" : "MAINTENANCE", getAmenities());
    }
}
