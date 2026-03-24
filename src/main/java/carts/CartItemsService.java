package carts;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class CartItemsService {

    private final CartItemsRepository itemsRepo;
    private final CartRepository cartRepo;

    public CartItemsService(CartItemsRepository itemsRepo, CartRepository cartRepo) {
        this.itemsRepo = itemsRepo;
        this.cartRepo = cartRepo;
    }

    public CartItems save(CartItems c1) { return itemsRepo.save(c1); }

    public List<CartItems> getAll() { return itemsRepo.findAll(); }

    public CartItems getById(Long id) { return itemsRepo.findById(id).orElseThrow(); }

    public CartItems update(Long id, CartItems c2) {
        CartItems existing = itemsRepo.findById(id).orElseThrow();

        Cart cart = cartRepo.findById(c2.getCart().getId()).orElseThrow();
        existing.setCart(cart);

        existing.setProductId(c2.getProductId());
        existing.setProductName(c2.getProductName());
        existing.setQuantity(c2.getQuantity());
        existing.setPriceCart(c2.getPriceCart());
        existing.setPriceCoupon(c2.getPriceCoupon());
        existing.setCreatedAt(c2.getCreatedAt());

        return itemsRepo.save(existing);
    }

    public void delete(Long id) { itemsRepo.deleteById(id); }

    // ================= ADD ITEM =================
    public CartItems addItemManual(Long cartId, Long productId, String productName,
                                  Double unitPrice, Integer quantity, Double priceCoupon) {

        Cart cart = cartRepo.findById(cartId).orElseThrow();

        CartItems ci = new CartItems();
        ci.setCart(cart);
        ci.setProductId(productId);
        ci.setProductName(productName);
        ci.setPriceCart(unitPrice);
        ci.setPriceCoupon(priceCoupon);
        ci.setQuantity(quantity != null ? quantity : 1);

        return itemsRepo.save(ci);
    }

    // ================= APPLY COUPON =================
    public Cart updateCartCoupon(Long cartId, String couponName, Integer discountPercent) {
        Cart c = cartRepo.findById(cartId).orElseThrow();

        c.setCouponName(couponName);
        c.setAppliedCoupon(discountPercent);

        return cartRepo.save(c);
    }

    // ================= REMOVE COUPON =================
    public void removeCouponIfInvalid(Cart cart) {

        if (cart.getAppliedCoupon() == null) return;

        // Here you can later integrate Coupon table validation
        // For now just basic fallback:

        if (cart.getAppliedCoupon() <= 0) {
            cart.setAppliedCoupon(null);
            cart.setCouponName(null);
        }
    }

    // ================= SUBTOTAL =================
    public double calculateSubtotal(Long cartId) {
        List<CartItems> items = itemsRepo.findByCart_Id(cartId);

        return items.stream()
                .mapToDouble(i -> i.getPriceCart() * i.getQuantity())
                .sum();
    }

    // ================= SUMMARY =================
    public Map<String, Object> getLatestCartSummaryByUser(Long  userid) {
    	Cart cart = cartRepo.findFirstByUseridAndStatusOrderByIdAsc(userid, "OPEN")
    	        .orElseGet(() -> {
    	            Cart c = new Cart();
    	            c.setUserid(userid);
    	            c.setStatus("OPEN");
    	            return cartRepo.save(c);
    	        });
        return buildSummaryMap(cart);
    }

    public Map<String, Object> getCartSummary(Long cartId){
        Cart cart = cartRepo.findById(cartId).orElseThrow();
        return buildSummaryMap(cart);
    }

    private Map<String, Object> buildSummaryMap(Cart cart) {

        List<CartItems> items = itemsRepo.findByCart_Id(cart.getId());

        // 🔥 VALIDATE COUPON
        removeCouponIfInvalid(cart);

        int discountPercent = cart.getAppliedCoupon() == null ? 0 : cart.getAppliedCoupon();
        String couponName = cart.getCouponName();

        double subtotal = 0.0;
        double discountAmount = 0.0;

        List<Map<String, Object>> lineViews = new ArrayList<>();

        for (CartItems ci : items) {
            double unitBase = ci.getPriceCart() == null ? 0.0 : ci.getPriceCart();
            int qty = ci.getQuantity() == null ? 1 : ci.getQuantity();

            double lineSubtotal = unitBase * qty;
            subtotal += lineSubtotal;

            double lineDiscount = 0;
            double lineTotal = lineSubtotal;

            // ✅ APPLY COUPON ONLY IF EXISTS
            if (discountPercent > 0) {
                lineDiscount = (lineSubtotal * discountPercent) / 100.0;
                lineTotal = lineSubtotal - lineDiscount;
            }

            discountAmount += lineDiscount;

            Map<String, Object> line = new LinkedHashMap<>();
            line.put("id", ci.getId());
            line.put("productId", ci.getProductId());
            line.put("productName", ci.getProductName());
            line.put("quantity", qty);
            line.put("unitPrice", round2(unitBase));
            line.put("lineSubtotal", round2(lineSubtotal));
            line.put("lineDiscount", discountPercent > 0 ? round2(lineDiscount) : null);
            line.put("lineTotal", round2(lineTotal));

            lineViews.add(line);
        }

        double total = subtotal - discountAmount;

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("cartId", cart.getId());
        summary.put("userId", cart.getUserid());
        summary.put("couponName", couponName);
        summary.put("discountPercent", discountPercent);
        summary.put("subtotal", round2(subtotal));
        summary.put("discountAmount", round2(discountAmount));
        summary.put("total", round2(total));
        summary.put("items", lineViews);

        return summary;
    }

    private double round2(double d) {
        return Math.round(d * 100.0) / 100.0;
    }
}