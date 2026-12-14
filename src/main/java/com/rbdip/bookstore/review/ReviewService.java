package com.rbdip.bookstore.review;

import com.rbdip.bookstore.PurchaseVerifier;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Отзывы используют контракт приложения для проверки покупки и не знают
 * о внутренней модели или репозиториях заказов.
 */
@Service
public class ReviewService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReviewService.class);

    private final ReviewRepository reviewRepository;
    private final PurchaseVerifier purchaseVerifier;

    public ReviewService(ReviewRepository reviewRepository, PurchaseVerifier purchaseVerifier) {
        this.reviewRepository = reviewRepository;
        this.purchaseVerifier = purchaseVerifier;
    }

    public Review addReview(Long productId, String authorName, Integer rating, String comment) {
        String reviewer = authorName == null ? "anonymous" : authorName;
        boolean verifiedPurchase = purchaseVerifier.hasPurchased(productId, reviewer);
        LOGGER.debug("Purchase verification for product {} by {}: {}", productId, reviewer, verifiedPurchase);
        Review review = new Review(productId, reviewer, rating, comment);
        return reviewRepository.save(review);
    }

    public List<Review> listReviews(Long productId) {
        return reviewRepository.findByProductId(productId);
    }
}
