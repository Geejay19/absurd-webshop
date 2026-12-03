package sbsd.webshop.main_service.order;

import java.time.Instant;
import java.util.List;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sbsd.webshop.main_service.catalogue.OutOfStockException;
import sbsd.webshop.main_service.catalogue.ProductCatalogue;
import sbsd.webshop.main_service.order.dto.CreateOrderRequest;
import sbsd.webshop.main_service.order.dto.OrderResponse;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final ProductCatalogue catalogue;

    public OrderService(OrderRepository orders, ProductCatalogue catalogue) {
        this.orders = orders;
        this.catalogue = catalogue;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request, String username) {
        Order order = new Order(username);
        order.setStatus(OrderStatus.PENDING);
        for (var lineReq : request.lines()) {
            // This used to be a direct repository lookup — same program, same
            // database. After the split, the Product Service owns this data;
            // asking for it is a GraphQL call across the network, which can
            // fail in ways a local lookup never could (see ProductCatalogue).
            ProductCatalogue.ProductInfo product = catalogue.fetchForOrder(lineReq.productId());
            if (!product.inStock()) {
                throw new OutOfStockException(lineReq.productId());
            }
            order.addLine(new OrderLine(
                    order,
                    lineReq.productId(),
                    product.name(),
                    product.price(), // authoritative price from the catalogue, never from the client
                    lineReq.quantity()));
        }
        return OrderResponse.from(orders.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findFiltered(String username, OrderStatus status, Instant since) {
        String statusName = (status != null) ? status.name() : null;
        return orders.findFiltered(username, statusName, since).stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(Long id, String username) {
        Order order = orders.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Order not found"));
        // Return 404 (not 403) on ownership mismatch to prevent probing other users' order IDs
        if (!order.getUsername().equals(username)) {
            throw new EntityNotFoundException("Order not found");
        }
        return OrderResponse.from(order);
    }
}

