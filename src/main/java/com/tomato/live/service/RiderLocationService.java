package com.tomato.live.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.tomato.live.controller.OrderTrackingController;
import com.tomato.live.dto.RiderLocationRequest;
import com.tomato.live.entity.Order;
import com.tomato.live.entity.OrderStatus;
import com.tomato.live.entity.RiderLocation;
import com.tomato.live.entity.User;
import com.tomato.live.entity.UserRole;
import com.tomato.live.repository.OrderRepository;
import com.tomato.live.repository.RiderLocationRepository;
import com.tomato.live.repository.UserRepository;

@Service
public class RiderLocationService {

    private final RiderLocationRepository riderLocationRepository;
    private final OrderRepository orderRepository;
    private final OrderTrackingController orderTrackingController;
    private final UserRepository userRepository;

    public RiderLocationService(
            RiderLocationRepository riderLocationRepository,
            OrderRepository orderRepository,
            OrderTrackingController orderTrackingController,
            UserRepository userRepository) {

        this.riderLocationRepository = riderLocationRepository;
        this.orderRepository = orderRepository;
        this.orderTrackingController = orderTrackingController;
        this.userRepository = userRepository;
    }
    public double calculateOrderETA(Order order) {

        RiderLocation riderLocation = riderLocationRepository
                .findById(order.getRiderId())
                .orElseThrow(() ->
                        new IllegalStateException("Rider location not found"));

        User restaurant = userRepository
                .findByIdAndRole(order.getRestaurantId(), UserRole.RESTAURANT)
                .orElseThrow(() ->
                        new IllegalStateException("Restaurant not found"));

        return calculateETA(
                riderLocation.getLatitude(),
                riderLocation.getLongitude(),
                restaurant.getLatitude(),
                restaurant.getLongitude()
        );
    }

    public RiderLocation updateLocation(
            String riderId,
            RiderLocationRequest request) {

        userRepository.findByIdAndRole(riderId, UserRole.RIDER)
                .orElseThrow(() ->
                        new AccessDeniedException("Invalid rider ID"));

        if (request.getLatitude() < -90
                || request.getLatitude() > 90
                || request.getLongitude() < -180
                || request.getLongitude() > 180) {

            throw new IllegalArgumentException(
                    "Invalid latitude or longitude");
        }

        RiderLocation location = riderLocationRepository
                .findById(riderId)
                .orElse(new RiderLocation());

        location.setRiderId(riderId);
        location.setLatitude(request.getLatitude());
        location.setLongitude(request.getLongitude());
        location.setUpdatedAt(LocalDateTime.now());

        RiderLocation savedLocation =
                riderLocationRepository.save(location);

        List<OrderStatus> activeStatuses = List.of(
                OrderStatus.ACCEPTED,
                OrderStatus.READY,
                OrderStatus.PICKED_UP
        );

        List<Order> activeOrders =
                orderRepository.findByRiderIdAndStatusIn(
                        riderId, activeStatuses);

        for (Order order : activeOrders) {
            Map<String, Object> update = new java.util.HashMap<>();

            update.put("orderId", order.getId());
            update.put("status", order.getStatus());
            update.put("riderId", riderId);
            update.put("latitude", savedLocation.getLatitude());
            update.put("longitude", savedLocation.getLongitude());
            update.put("updatedAt", savedLocation.getUpdatedAt());
            try {
                update.put("etaMinutes", calculateOrderETA(order));
            } catch (Exception e) {
                update.put("etaMinutes", null);
            }

            orderTrackingController.sendUpdate(order.getId(), update);
        }

        return savedLocation;
    }
    public List<RiderLocation> getOnlineRiders() {

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime cutoffTime = now.minusSeconds(60);

        System.out.println("Java Current Time: " + now);
        System.out.println("Online Cutoff Time: " + cutoffTime);

        List<RiderLocation> riders =
                riderLocationRepository.findAllByOrderByUpdatedAtDesc();

        for (RiderLocation rider : riders) {
            System.out.println(
                "Rider ID: " + rider.getRiderId()
                + " | Updated At: " + rider.getUpdatedAt()
                + " | Online: " + rider.getUpdatedAt().isAfter(cutoffTime)
            );
        }

        return riderLocationRepository.findByUpdatedAtAfter(cutoffTime);
    }
    public double calculateDistance(
            double lat1, double lon1,
            double lat2, double lon2) {

        double earthRadius = 6371;

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);

        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2)
                * Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return earthRadius * c;
    }
    public double calculateETA(
            double riderLat,
            double riderLon,
            double restaurantLat,
            double restaurantLon) {

        double distance = calculateDistance(
                riderLat, riderLon,
                restaurantLat, restaurantLon);

        // Assumed average speed: 20 km/hour
        double averageSpeed = 20.0;

        return (distance / averageSpeed) * 60;
    }
}