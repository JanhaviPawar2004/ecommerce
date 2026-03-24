package carts;

import jakarta.persistence.*;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonManagedReference;

@Entity
@Table(name = "cart")
public class Cart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "userid", nullable = false)
    private Long userid;

    @Column(name = "applied_coupon")
    private Integer appliedCoupon;

    @Column(name = "coupon_name")
    private String couponName;

    @Column(name = "status", nullable = false)
    private String status = "OPEN";

    // ✅ One Cart → Many Items
    
   @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
   @JsonManagedReference
   private List<CartItems> items;

    public Cart() {}

    public Cart(Long id, Long userid, Integer appliedCoupon) {
        this.id = id;
        this.userid = userid;
        this.appliedCoupon = appliedCoupon;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserid() { return userid; }
    public void setUserid(Long userid) { this.userid = userid; }

    public Integer getAppliedCoupon() { return appliedCoupon; }
    public void setAppliedCoupon(Integer appliedCoupon) { this.appliedCoupon = appliedCoupon; }

    public String getCouponName() { return couponName; }
    public void setCouponName(String couponName) { this.couponName = couponName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public List<CartItems> getItems() { return items; }
    public void setItems(List<CartItems> items) { this.items = items; }
}