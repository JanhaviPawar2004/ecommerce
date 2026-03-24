package carts;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class CartLifecycleService {

    private final CartRepository cartRepo;
    private final CartItemsRepository itemsRepo;

    public CartLifecycleService(CartRepository cartRepo, CartItemsRepository itemsRepo) {
        this.cartRepo = cartRepo;
        this.itemsRepo = itemsRepo;
    }

    @Transactional
    public Cart getOrCreateOpenCart(Long userId) {
        return cartRepo.findFirstByUseridAndStatusOrderByIdAsc(userId, "OPEN")
                .orElseGet(() -> {
                    Cart c = new Cart();
                    c.setUserid(userId);
                    c.setStatus("OPEN");
                    return cartRepo.save(c);
                });
    }

    @Transactional
    public CartItems addOrUpdateItem(Long cartId,
                                    Long productId,
                                    String productName,
                                    double unitPrice,
                                    int deltaQty,
                                    Double priceCoupon) {

        Cart cart = cartRepo.findById(cartId).orElseThrow();

        var existingOpt = itemsRepo.findByCart_IdAndProductId(cartId, productId);

        if (existingOpt.isPresent()) {
            CartItems existing = existingOpt.get();
            int newQty = (existing.getQuantity() == null ? 0 : existing.getQuantity()) + deltaQty;

            if (newQty <= 0) {
                itemsRepo.delete(existing);
                return null;
            }

            existing.setQuantity(newQty);
            return itemsRepo.save(existing);
        } else {
            if (deltaQty < 0) return null;

            CartItems ci = new CartItems();
            ci.setCart(cart);
            ci.setProductId(productId);
            ci.setProductName(productName);
            ci.setPriceCart(unitPrice);
            ci.setPriceCoupon(priceCoupon);
            ci.setQuantity(deltaQty);
            ci.setCreatedAt(LocalDateTime.now());

            return itemsRepo.save(ci);
        }
    }

    @Transactional
    public void setQuantity(Long cartId, Long productId, int newQty) {
        var line = itemsRepo.findByCart_IdAndProductId(cartId, productId);

        if (newQty <= 0) {
            line.ifPresent(itemsRepo::delete);
            return;
        }

        CartItems ci = line.orElseThrow();
        ci.setQuantity(newQty);
        itemsRepo.save(ci);
    }

    @Transactional
    public void removeItem(Long cartId, Long productId) {
        itemsRepo.deleteByCart_IdAndProductId(cartId, productId);
    }
}