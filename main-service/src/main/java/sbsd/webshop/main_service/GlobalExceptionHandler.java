package sbsd.webshop.main_service;

import java.net.URI;
import java.util.stream.Collectors;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import sbsd.webshop.main_service.catalogue.CatalogueUnavailableException;
import sbsd.webshop.main_service.catalogue.OutOfStockException;
import sbsd.webshop.main_service.catalogue.ProductNotFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // The Product entity/repository no longer live here — the catalogue is
    // owned by the Product Service. These three handlers are typed errors for
    // the cross-service call checkout now makes (see OrderService, CatalogueClient).

    @ExceptionHandler(ProductNotFoundException.class)
    public ProblemDetail handleProductNotFound(ProductNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Product not found");
        problem.setType(URI.create("https://webshop.example/errors/product-not-found"));
        return problem;
    }

    @ExceptionHandler(OutOfStockException.class)
    public ProblemDetail handleOutOfStock(OutOfStockException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Out of stock");
        problem.setType(URI.create("https://webshop.example/errors/out-of-stock"));
        return problem;
    }

    @ExceptionHandler(CatalogueUnavailableException.class)
    public ProblemDetail handleCatalogueUnavailable(CatalogueUnavailableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
        problem.setTitle("Catalogue unavailable");
        problem.setType(URI.create("https://webshop.example/errors/catalogue-unavailable"));
        return problem;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "A record with that value already exists");
        problem.setTitle("Conflict");
        problem.setType(URI.create("https://webshop.example/errors/conflict"));
        return problem;
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ProblemDetail handleEntityNotFound(EntityNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Not found");
        problem.setType(URI.create("https://webshop.example/errors/not-found"));
        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(
            MethodArgumentNotValidException ex) {

        String detail = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + " "
                        + error.getDefaultMessage())
                .collect(Collectors.joining("; "));

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                detail);

        problem.setTitle("Validation failed");
        problem.setType(
                URI.create("https://webshop.example/errors/validation"));

        return problem;
    }
}

