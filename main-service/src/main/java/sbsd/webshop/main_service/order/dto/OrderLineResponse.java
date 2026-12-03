package sbsd.webshop.main_service.order.dto;

import java.math.BigDecimal;

import sbsd.webshop.main_service.order.OrderLine;

public record OrderLineResponse(
        Long id,
        Long productId,
        String productName,
        BigDecimal unitPrice,
        int quantity
) {
    public static OrderLineResponse from(OrderLine line) {
        return new OrderLineResponse(
                line.getId(),
                line.getProductId(),
                line.getProductName(),
                line.getUnitPrice(),
                line.getQuantity()
        );
    }
}

