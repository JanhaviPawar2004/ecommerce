package carts;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Optional;

public interface CartItemsRepository extends JpaRepository<CartItems, Long> {

    List<CartItems> findByCart_Id(Long cartId);

    Optional<CartItems> findByCart_IdAndProductId(Long cartId, Long productId);

    void deleteByCart_IdAndProductId(Long cartId, Long productId);

    @Modifying
    @Transactional
	void deleteByCart_Id(Long cartId);
}