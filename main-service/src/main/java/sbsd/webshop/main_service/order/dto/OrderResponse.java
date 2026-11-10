package sbsd.webshop.main_service.order.dto;

import java.time.Instant;
import java.util.List;

import sbsd.webshop.main_service.order.Order;
import sbsd.webshop.main_service.order.OrderStatus;

public record OrderResponse(
        Long id,
        String username,
        OrderStatus status,
        Instant createdAt,
        List<OrderLineResponse> lines
) {
    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getUsername(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getLines().stream().map(OrderLineResponse::from).toList()
        );
    }
}

