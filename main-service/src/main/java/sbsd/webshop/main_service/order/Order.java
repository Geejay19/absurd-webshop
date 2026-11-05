package sbsd.webshop.main_service.order;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String username;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<OrderLine> lines = new ArrayList<>();

    protected Order() {}

    public Order(String username) {
        this.username = username;
    }

    public void addLine(OrderLine line) {
        lines.add(line);
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public List<OrderLine> getLines() { return lines; }
}
