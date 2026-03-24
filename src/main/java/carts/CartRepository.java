package carts;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CartRepository extends JpaRepository<Cart, Long> {

    Optional<Cart> findFirstByUseridAndStatusOrderByIdAsc(Long userid, String status);
    List<Cart> findByUserid(Long userid);

}