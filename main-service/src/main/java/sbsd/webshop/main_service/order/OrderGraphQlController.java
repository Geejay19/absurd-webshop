package sbsd.webshop.main_service.order;

import java.security.Principal;
import java.util.List;

import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;

import sbsd.webshop.main_service.order.dto.OrderResponse;

@Controller
public class OrderGraphQlController {

    private final OrderService orders;

    public OrderGraphQlController(OrderService orders) {
        this.orders = orders;
    }

    @PreAuthorize("isAuthenticated()")
    @QueryMapping
    public List<OrderResponse> myOrders(Principal principal) {
        return orders.findFiltered(principal.getName(), null, null);
    }
}