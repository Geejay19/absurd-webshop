package sbsd.webshop.main_service.order;

import jakarta.persistence.*;

@Entity
@Table(name = "shop_orders")
public class ShopOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 40)
    private String username;
    @Column(nullable = false)
    private Long productId;
    @Column(nullable = false)
    private int quantity;

    protected ShopOrder() {}
    public ShopOrder(String username, Long productId, int quantity) {
        this.username = username;
        this.productId = productId;
        this.quantity = quantity;
    }
    public Long getId() { return id; }
    public String getUsername() { return username; }
    public Long getProductId() { return productId; }
    public int getQuantity() { return quantity; }
}
