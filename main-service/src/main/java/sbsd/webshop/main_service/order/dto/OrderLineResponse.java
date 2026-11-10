package sbsd.webshop.main_service.order.dto;

import sbsd.webshop.main_service.order.OrderLine;

public record OrderLineResponse(
        Long id,
        Long productId,
        String productName,
        int quantity
) {
    public static OrderLineResponse from(OrderLine line) {
        return new OrderLineResponse(
                line.getId(),
                line.getProduct().getId(),
                line.getProduct().getName(),
                line.getQuantity()
        );
    }
}

