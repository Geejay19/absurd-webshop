package sbsd.webshop.main_service.catalogue;

public class ProductNotFoundException extends RuntimeException {
    public ProductNotFoundException(Long id) {
        super("No product exists with id " + id + " in the catalogue");
    }
}
