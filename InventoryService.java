package com.example;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class InventoryService {

    private final Map<String, Integer> stock = new HashMap<>();
    private final ReservationRepository reservations;
    private final NotificationService notifications;

    public InventoryService(ReservationRepository reservations,
                            NotificationService notifications) {
        this.reservations = reservations;
        this.notifications = notifications;
    }

    // adds stock
    public void addStock(String productId, int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be positive");
        stock.merge(productId, quantity, Integer::sum);
    }

    public boolean reserveStock(String productId, int quantity, String orderId) {
        int available = stock.getOrDefault(productId, 0);
        int reserved = reservations.sumReservedFor(productId);
        if (available - reserved < quantity) {
            return false;
        }
        reservations.save(new Reservation(orderId, productId, quantity));
        if (available - reserved - quantity < 10) {
            notifications.sendLowStockAlert(productId, available - reserved - quantity);
        }
        return true;
    }

    public void confirmReservation(String orderId) {
        Reservation r = reservations.findByOrderId(orderId)
            .orElseThrow(() -> new ReservationNotFoundException(orderId));
        stock.merge(r.getProductId(), -r.getQuantity(), Integer::sum);
        reservations.delete(r);
    }

    public void cancelReservation(String orderId) {
        reservations.findByOrderId(orderId).ifPresent(reservations::delete);
    }

    public int getAvailableStock(String productId) {
        int total = stock.getOrDefault(productId, 0);
        int reserved = reservations.sumReservedFor(productId);
        return total - reserved;
    }

    public List<String> getLowStockProducts(int threshold) {
        return stock.entrySet().stream()
            .filter(e -> getAvailableStock(e.getKey()) < threshold)
            .map(Map.Entry::getKey)
            .toList();
    }
}
