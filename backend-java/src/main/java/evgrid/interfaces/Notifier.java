package evgrid.interfaces;

/**
 * ABSTRACTION: Notifier interface for sending alerts and notifications.
 * Grid stress alerts, push notifications, and SMS all implement this.
 */
public interface Notifier {

    /**
     * Send an alert/notification with a given message.
     * @param alertLevel severity: "LOW", "MEDIUM", "HIGH", "CRITICAL"
     * @param message    human-readable alert message
     */
    void sendAlert(String alertLevel, String message);

    /**
     * Check if this notifier is currently active/connected.
     * @return true if notifier is ready
     */
    boolean isActive();
}
