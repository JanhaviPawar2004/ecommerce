package carts;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import jakarta.servlet.http.HttpServletRequest;
import io.jsonwebtoken.Claims;

import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/ecommerce/carts")
public class EcommerceController {

    private final CartService cartservice;
    private final CartItemsService cartItemservice;
    private final CartLifecycleService lifecycle;
    private final CouponService couponService;
    private final CartItemsRepository cartItemsRepository;

    public EcommerceController(CartService cartservice,
                                CartItemsService cartItemservice,
                                CartLifecycleService lifecycle,
                                CouponService couponService,
                                CartItemsRepository cartItemsRepository) {
        this.cartservice = cartservice;
        this.cartItemservice = cartItemservice;
        this.lifecycle = lifecycle;
        this.couponService = couponService;
        this.cartItemsRepository = cartItemsRepository;
    }

    // ================= JWT HELPER =================
    private Long extractUserId(String authHeader) {

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("Invalid Authorization header");
        }

        String token = authHeader.substring(7);

        Claims claims = JwtUtil.validateToken(token);

        return claims.get("userId", Number.class).longValue();
    }

    // ================= CART CRUD =================
    @PostMapping
    public ResponseEntity<Cart> create(@RequestBody Cart cart, UriComponentsBuilder uriBuilder) {
        Cart created = cartservice.save(cart);
        URI location = uriBuilder.path("/ecommerce/carts/{id}")
                .buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public ResponseEntity<List<Cart>> getAll() {
        return ResponseEntity.ok(cartservice.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Cart> getById(@PathVariable Long id) {
        return ResponseEntity.ok(cartservice.getById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Cart> update(@PathVariable Long id, @RequestBody Cart c) {
        return ResponseEntity.ok(cartservice.update(id, c));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        cartservice.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ================= JWT BASED CART =================

    @GetMapping("/my-cart")
    public ResponseEntity<Cart> getMyCart(
            @RequestHeader("Authorization") String authHeader
    ) {
        Long userId = extractUserId(authHeader);
        return ResponseEntity.ok(lifecycle.getOrCreateOpenCart(userId));
    }

    @GetMapping("/my-summary")
    public ResponseEntity<Map<String, Object>> getMyCartSummary(
            @RequestHeader("Authorization") String authHeader
    ) {
        Long userId = extractUserId(authHeader);
        return ResponseEntity.ok(cartItemservice.getLatestCartSummaryByUser(userId));
    }

    // ================= CART ITEMS =================

    public record AddItemRequest(Long productId, String productName,
                                Double unitPrice, Integer quantity, Double priceCoupon) {}

    @PostMapping("/{cartId}/items/manual")
    public ResponseEntity<CartItems> addItemManual(@PathVariable Long cartId,
                                                   @RequestBody AddItemRequest body) {

        CartItems created = cartItemservice.addItemManual(
                cartId,
                body.productId(),
                body.productName(),
                body.unitPrice(),
                body.quantity(),
                body.priceCoupon()
        );

        return ResponseEntity.status(201).body(created);
    }

    // ================= SUMMARIES =================

    @GetMapping("/{cartId}/summary")
    public ResponseEntity<Map<String, Object>> getCartSummary(@PathVariable Long cartId) {
        return ResponseEntity.ok(cartItemservice.getCartSummary(cartId));
    }

    // ================= ITEMS CRUD =================

    @GetMapping("/items")
    public ResponseEntity<List<CartItems>> getAllItems() {
        return ResponseEntity.ok(cartItemservice.getAll());
    }

    @GetMapping("/items/{id}")
    public ResponseEntity<CartItems> getItem(@PathVariable Long id) {
        return ResponseEntity.ok(cartItemservice.getById(id));
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<Void> deleteItem(@PathVariable Long id) {
        cartItemservice.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ================= LIFECYCLE =================

    public record AddOrUpdateBody(Long productId, String productName,
                                 Double unitPrice, Integer deltaQty, Double priceCoupon) {}

    @PostMapping("/{cartId}/items")
    public ResponseEntity<?> addOrUpdate(@PathVariable Long cartId,
                                         @RequestBody AddOrUpdateBody body) {

        int delta = body.deltaQty() == null ? 1 : body.deltaQty();

        var saved = lifecycle.addOrUpdateItem(
                cartId,
                body.productId(),
                body.productName(),
                body.unitPrice() == null ? 0.0 : body.unitPrice(),
                delta,
                body.priceCoupon()
        );

        if (saved == null && delta <= 0) {
            return ResponseEntity.ok(Map.of("message", "Item removed"));
        }

        return ResponseEntity.status(201).body(saved);
    }

    // -------- SET QUANTITY --------
    public record SetQtyBody(Integer quantity) {}

    @PutMapping("/{cartId}/items/{productId}/quantity")
    public ResponseEntity<?> setQuantity(@PathVariable Long cartId,
                                         @PathVariable Long productId,
                                         @RequestBody SetQtyBody body) {

        lifecycle.setQuantity(cartId, productId, body.quantity());
        return ResponseEntity.ok(Map.of("message", "Quantity updated"));
    }

    // -------- REMOVE ITEM --------
    @DeleteMapping("/{cartId}/items/{productId}")
    public ResponseEntity<?> removeItem(@PathVariable Long cartId,
                                        @PathVariable Long productId) {

        lifecycle.removeItem(cartId, productId);
        return ResponseEntity.noContent().build();
    }

    // ================= COUPONS =================

    @GetMapping("/coupons")
    public ResponseEntity<List<Coupon>> getCoupons() {
        return ResponseEntity.ok(couponService.getAllCoupons());
    }

    public record SetCouponRequest(String couponName, Integer discountPercent) {}

    @PutMapping("/{cartId}/coupon")
    public ResponseEntity<Cart> setCoupon(@PathVariable Long cartId,
                                          @RequestBody SetCouponRequest body) {

        double cartValue = cartItemservice.calculateSubtotal(cartId);

        Coupon coupon = couponService.validateCoupon(body.couponName(), cartValue);

        return ResponseEntity.ok(
                cartItemservice.updateCartCoupon(cartId,
                        coupon.getCode(),
                        coupon.getDiscountPercent())
        );
    }

    @DeleteMapping("/{cartId}/coupon")
    public ResponseEntity<?> removeCoupon(@PathVariable Long cartId) {

        Cart cart = cartservice.getById(cartId);

        cart.setCouponName(null);
        cart.setAppliedCoupon(null);

        cartservice.save(cart);

        return ResponseEntity.ok(Map.of("message", "Coupon removed"));
    }

    // ================= 🔥 CLEAR CART AFTER PAYMENT =================
    @DeleteMapping("/{cartId}/clear")
    @Transactional
    public ResponseEntity<?> clearCart(@PathVariable Long cartId) {

        // Remove all items
        cartItemsRepository.deleteByCart_Id(cartId);

        // Reset coupon
        Cart cart = cartservice.getById(cartId);
        cart.setCouponName(null);
        cart.setAppliedCoupon(null);

        cartservice.save(cart);

        return ResponseEntity.ok(Map.of("message", "Cart cleared after payment"));
    }
}