package sbsd.webshop.main_service.product;

import java.math.BigDecimal;

import org.springframework.objenesis.strategy.StdInstantiatorStrategy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity 
public class Product {
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column ( nullable = false, unique = true, length = 120)
    private String name;

    @Column( nullable = false , unique = true , length = 40 )
    private String sku;

    @Column ( length = 2000)
    private String description;

    @Column ( nullable = false , precision = 10 , scale = 2)
    private BigDecimal price;

    @Column ( nullable = false , length = 60)
    private String category;

    @Column ( nullable = false)
    private int stock;

     
    public Product() {
    }

    public Product(String name, BigDecimal price, String category, int stock) {
        
        this.name = name;
        this.price = price;
        this.category = category;
        this.stock = stock;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public String getDescription (){
        return description;
    }

    public void setDescription (String description){
        this.description = description;
    }

    public String getSku (){
        return sku;
    }

    public void setSku (String sku){
        this.sku = sku;
    }

}