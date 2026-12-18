import java.util.UUID;

/**
 * Simulates payment authorization, tax calculation, receipt generation, and refunds.
 */
public class PaymentProcessor {
    public static final double TAX_RATE = 0.12;

    public static class PaymentReceipt {
        public final String receiptId;
        public final double subtotal;
        public final double tax;
        public final double totalCharged;
        public final String maskedMethod;

        public PaymentReceipt(String receiptId, double subtotal, double tax, double totalCharged, String maskedMethod) {
            this.receiptId = receiptId;
            this.subtotal = subtotal;
            this.tax = tax;
            this.totalCharged = totalCharged;
            this.maskedMethod = maskedMethod;
        }
    }

    public static PaymentReceipt processCardPayment(double subtotal, String cardNumber) {
        if (subtotal <= 0) {
            throw new IllegalArgumentException("Subtotal must be positive.");
        }
        String digits = cardNumber == null ? "" : cardNumber.replaceAll("[^0-9]", "");
        if (digits.length() < 12 || digits.length() > 19) {
            throw new IllegalArgumentException("Invalid card number length (expected 12-19 digits).");
        }
        double tax = Math.round(subtotal * TAX_RATE * 100.0) / 100.0;
        double total = Math.round((subtotal + tax) * 100.0) / 100.0;
        String last4 = digits.substring(digits.length() - 4);
        String receiptId = "RCP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return new PaymentReceipt(receiptId, subtotal, tax, total, "CARD-****" + last4);
    }

    public static double calculateRefund(Booking booking) {
        // 90% refund policy on cancellations (10% processing fee)
        return Math.round(booking.getTotalAmount() * 0.90 * 100.0) / 100.0;
    }
}
