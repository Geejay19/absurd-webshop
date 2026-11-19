/*
By extending JpaRepository<Product, Long> — the entity type and the type 
of its id — you immediately get save, findById, findAll, deleteById and more, 
all working against the database, with no SQL written by you. 
This is the repository pattern from the theory made concrete: data access lives 
behind this interface, and nothing above it touches SQL or the database directly.

*/

package sbsd.webshop.main_service.product;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

}