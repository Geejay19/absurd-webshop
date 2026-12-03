package sbsd.webshop.main_service.catalogue;

public class OutOfStockException extends RuntimeException {
    public OutOfStockException(Long id) {
        super("Product " + id + " is out of stock");
    }
}
