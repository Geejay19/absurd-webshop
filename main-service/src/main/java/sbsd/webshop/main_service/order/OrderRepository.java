package sbsd.webshop.main_service.order;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    // username is always applied; status and since are optional (null means "don't filter on this")
    @Query("""
            SELECT o FROM Order o
            WHERE o.username = :username
              AND (:status IS NULL OR CAST(o.status AS string) = :status)
              AND (CAST(:since AS timestamp) IS NULL OR o.createdAt >= :since)
            ORDER BY o.createdAt DESC
            """)
    List<Order> findFiltered(
            @Param("username") String username,
            @Param("status") String status,
            @Param("since") Instant since);
}
