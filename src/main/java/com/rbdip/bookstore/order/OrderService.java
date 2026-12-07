package com.rbdip.bookstore.order;

import com.rbdip.bookstore.customer.Customer;
import com.rbdip.bookstore.customer.CustomerRepository;
import com.rbdip.bookstore.product.Product;
import com.rbdip.bookstore.product.ProductRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PricingCalculator pricingCalculator;
    private final OrderRequestValidator requestValidator;
    private final OrderConfirmationNotifier notifier;

    public OrderService(
            ProductRepository productRepository,
            CustomerRepository customerRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            PricingCalculator pricingCalculator,
            OrderRequestValidator requestValidator,
            OrderConfirmationNotifier notifier) {
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.pricingCalculator = pricingCalculator;
        this.requestValidator = requestValidator;
        this.notifier = notifier;
    }

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        requestValidator.validate(request);
        List<Product> products = new ArrayList<>();
        List<PricingCalculator.LineItem> lineItems = new ArrayList<>();
        for (CreateOrderRequest.Item raw : request.items()) {
            Product product = productRepository.findById(raw.productId())
                    .orElseThrow(() -> new IllegalArgumentException("product " + raw.productId() + " not found"));
            int quantity = raw.quantity() == null ? 1 : raw.quantity();
            products.add(product);
            lineItems.add(new PricingCalculator.LineItem(product.getPrice(), quantity));
        }

        BigDecimal total = pricingCalculator.calculateOrderTotal(
                lineItems, request.customerType() == null ? "regular" : request.customerType(), request.couponCode());
        String[] name = splitName(request.customerFullName());
        Customer customer = customerRepository.save(new Customer(
                name[0], name[1], request.customerAddress(), request.customerPhone()));
        Order order = orderRepository.save(new Order(customer, "new"));

        for (int i = 0; i < products.size(); i++) {
            orderItemRepository.save(new OrderItem(order.getId(), products.get(i), lineItems.get(i).quantity()));
        }

        notifier.send(request.customerFullName(), order.getId(), total);
        return order;
    }

    private String[] splitName(String fullName) {
        String normalized = fullName.trim().replaceAll("\\s+", " ");
        int separator = normalized.indexOf(' ');
        if (separator < 0) {
            return new String[] {normalized, ""};
        }
        return new String[] {normalized.substring(0, separator), normalized.substring(separator + 1)};
    }
}
