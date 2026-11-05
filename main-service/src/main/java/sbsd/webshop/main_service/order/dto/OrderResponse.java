package sbsd.webshop.main_service.order.dto;

import java.util.List;

import sbsd.webshop.main_service.order.Order;

public record OrderResponse(
        Long id,
        String username,
        List<OrderLineResponse> lines
) {
    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getUsername(),
                order.getLines().stream().map(OrderLineResponse::from).toList()
        );
    }
}
