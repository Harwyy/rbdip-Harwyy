package com.rbdip.bookstore.order;

import java.util.List;
import com.rbdip.bookstore.PurchaseVerifier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, Long>, PurchaseVerifier {

    @Query("select distinct o from Order o left join fetch o.customer")
    List<Order> findAllWithCustomer();

    @Override
    @Query("select (count(i) > 0) from Order o join OrderItem i on i.orderId = o.id "
            + "where i.product.id = :productId "
            + "and lower(concat(o.customer.firstName, ' ', o.customer.lastName)) = lower(:customerFullName)")
    boolean hasPurchased(Long productId, String customerFullName);
}
