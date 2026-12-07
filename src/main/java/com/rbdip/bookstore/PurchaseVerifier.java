package com.rbdip.bookstore;

public interface PurchaseVerifier {

    boolean hasPurchased(Long productId, String customerFullName);
}
