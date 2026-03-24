package carts;

import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class CartService {

    private final CartRepository repository;

    public CartService(CartRepository repository) {
        this.repository = repository;
    }

    public Cart save(Cart c1) { return repository.save(c1); }

    public List<Cart> getAll() { return repository.findAll(); }

    public Cart getById(Long id) { return repository.findById(id).orElseThrow(); }

    public Cart update(Long id, Cart c2) {
        Cart existing = repository.findById(id).orElseThrow();
        existing.setUserid(c2.getUserid());
        existing.setAppliedCoupon(c2.getAppliedCoupon());
        existing.setCouponName(c2.getCouponName());
        return repository.save(existing);
    }

    public void delete(Long id) { repository.deleteById(id); }

}