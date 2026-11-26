package sbsd.webshop.main_service.order;

import java.math.BigDecimal;

import jakarta.persistence.*;

// Line item of an order: a SNAPSHOT of the product at order time, plus the
// quantity ordered. Before the split this was a @ManyToOne reference to the
// Product entity — same JVM, same database. After the split, the catalogue
// lives in another service's database, so main-service cannot join to it;
// instead it records what the catalogue told it at the moment of purchase
// (name, and the authoritative price), so a later catalogue price change
// never rewrites the history of an order already placed.
@Entity
@Table(name = "order_lines")
public class OrderLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(nullable = false)
    private Long productId;

    @Column(nullable = false, length = 120)
    private String productName;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private int quantity;

    protected OrderLine() {}

    public OrderLine(Order order, Long productId, String productName, BigDecimal unitPrice, int quantity) {
        this.order = order;
        this.productId = productId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public Long getId() { return id; }
    public Order getOrder() { return order; }
    public Long getProductId() { return productId; }
    public String getProductName() { return productName; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
}
