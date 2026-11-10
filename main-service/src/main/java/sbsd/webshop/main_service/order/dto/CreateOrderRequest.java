package sbsd.webshop.main_service.order.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

public record CreateOrderRequest(
        @NotEmpty @Valid List<OrderLineRequest> lines
) {}

