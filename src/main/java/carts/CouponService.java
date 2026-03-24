package carts;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class CouponService {

    private final CouponRepository repo;

    public CouponService(CouponRepository repo) {
        this.repo = repo;
    }

    public List<Coupon> getAllCoupons() {
        return repo.findAll();
    }

    public Coupon validateCoupon(String code, double cartValue) {
        Coupon c = repo.findByCode(code).orElseThrow();

        LocalDate today = LocalDate.now();

        if (!"ACTIVE".equals(c.getStatus()))
            throw new RuntimeException("Coupon inactive");

        if (today.isBefore(c.getStartDate()) || today.isAfter(c.getExpiryDate()))
            throw new RuntimeException("Coupon expired");

        if (cartValue < c.getMinCartValue())
            throw new RuntimeException("Cart value too low");

        return c;
    }
}