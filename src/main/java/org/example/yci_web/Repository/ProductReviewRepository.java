package org.example.yci_web.Repository;

import org.example.yci_web.Entity.ProductReviewEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductReviewRepository extends JpaRepository<ProductReviewEntity, Long> {

    List<ProductReviewEntity> findByProductEntity_IdProductOrderByCreatedAtDesc(Long idProduct);

    Optional<ProductReviewEntity> findByProductEntity_IdProductAndBookingEntity_IdBookingAndUserEntity_IdUser(
            Long idProduct, Long idBooking, Long idUser);

    boolean existsByProductEntity_IdProductAndBookingEntity_IdBookingAndUserEntity_IdUser(
            Long idProduct, Long idBooking, Long idUser);

    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM ProductReviewEntity r WHERE r.productEntity.idProduct = :idProduct")
    Double avgRatingByProductId(@Param("idProduct") Long idProduct);

    @Query("SELECT COUNT(r) FROM ProductReviewEntity r WHERE r.productEntity.idProduct = :idProduct")
    Long countByProductId(@Param("idProduct") Long idProduct);

    /** Lấy tất cả bookingId khách đã review cho sản phẩm này */
    @Query("SELECT r.bookingEntity.idBooking FROM ProductReviewEntity r WHERE r.productEntity.idProduct = :idProduct AND r.userEntity.idUser = :idUser")
    List<Long> reviewedBookingIdsByUserAndProduct(@Param("idProduct") Long idProduct, @Param("idUser") Long idUser);
}
