package sbsd.webshop.main_service.order;

import java.net.URI;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderRepository orders;
    public OrderController(OrderRepository orders) { this.orders = orders; }

    public record CreateOrderRequest(@NotNull @Positive Long productId, @Positive int quantity) {}
    public record OrderResponse(Long id, String username, Long productId, int quantity) {
        static OrderResponse from(ShopOrder order) {
            return new OrderResponse(order.getId(), order.getUsername(), order.getProductId(), order.getQuantity());
        }
    }

    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request,
                                               Authentication authentication) {
        ShopOrder saved = orders.save(new ShopOrder(authentication.getName(), request.productId(), request.quantity()));
        return ResponseEntity.created(URI.create("/api/v1/orders/" + saved.getId())).body(OrderResponse.from(saved));
    }

    @GetMapping("/{id}")
    public OrderResponse findById(@PathVariable Long id, Authentication authentication) {
        ShopOrder order = orders.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        if (!order.getUsername().equals(authentication.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Order belongs to another customer");
        }
        return OrderResponse.from(order);
    }
}
