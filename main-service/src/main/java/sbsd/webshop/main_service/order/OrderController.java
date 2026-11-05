package sbsd.webshop.main_service.order;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import sbsd.webshop.main_service.order.dto.CreateOrderRequest;
import sbsd.webshop.main_service.order.dto.OrderResponse;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping
    public List<OrderResponse> findAll(Authentication authentication) {
        return service.findAllByUsername(authentication.getName());
    }

    @PostMapping
    public ResponseEntity<OrderResponse> create(
            @Valid @RequestBody CreateOrderRequest request,
            Authentication authentication) {
        OrderResponse response = service.create(request, authentication.getName());
        return ResponseEntity
                .created(URI.create("/api/v1/orders/" + response.id()))
                .body(response);
    }

    @GetMapping("/{id}")
    public OrderResponse findById(@PathVariable Long id, Authentication authentication) {
        return service.findById(id, authentication.getName());
    }
}
