package org.example.yci_web.Service;

import org.example.yci_web.Entity.*;
import org.example.yci_web.Model.DTO.ProductReviewDTO;
import org.example.yci_web.Model.Request.ProductReviewRequest;
import org.example.yci_web.Model.Response.DataResponse;
import org.example.yci_web.Model.Response.MessageResponse;
import org.example.yci_web.Repository.*;
import org.example.yci_web.Utils.ProfanityFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProductReviewService {

    @Autowired private ProductReviewRepository reviewRepo;
    @Autowired private ProductRepository       productRepo;
    @Autowired private BookingRepository       bookingRepo;
    @Autowired private UserRepository          userRepo;
    @Autowired private ProfanityFilter         profanityFilter;

    // ── Lấy tất cả đánh giá của 1 sản phẩm ──────────────────
    public DataResponse getReviewsByProduct(Long idProduct) {
        List<ProductReviewDTO> dtos = reviewRepo
                .findByProductEntity_IdProductOrderByCreatedAtDesc(idProduct)
                .stream().map(this::toDTO).collect(Collectors.toList());

        double avg = reviewRepo.avgRatingByProductId(idProduct);
        long   cnt = reviewRepo.countByProductId(idProduct);

        return new DataResponse(Map.of(
                "reviews", dtos,
                "avgRating", Math.round(avg * 10.0) / 10.0,
                "totalReviews", cnt
        ), "OK", HttpStatus.OK);
    }

    // ── Thêm đánh giá ────────────────────────────────────────
    public MessageResponse addReview(ProductReviewRequest req) {
        // Validate rating
        if (req.getRating() == null || req.getRating() < 1 || req.getRating() > 5) {
            return new MessageResponse("Đánh giá phải từ 1 đến 5 sao.", HttpStatus.BAD_REQUEST);
        }

        // Kiểm tra đơn hàng thuộc về user và đã COMPLETED
        BookingEntity booking = bookingRepo.findById(req.getIdBooking()).orElse(null);
        if (booking == null) {
            return new MessageResponse("Không tìm thấy đơn thuê.", HttpStatus.NOT_FOUND);
        }
        String status = booking.getStatusEntity() != null
                ? booking.getStatusEntity().getStatusCode().toUpperCase() : "";
        if (!status.contains("COMPLETED") && !status.contains("RETURNED")) {
            return new MessageResponse("Chỉ có thể đánh giá đơn thuê đã hoàn thành.", HttpStatus.BAD_REQUEST);
        }
        if (booking.getUserEntity() == null || !booking.getUserEntity().getIdUser().equals(req.getIdUser())) {
            return new MessageResponse("Đơn thuê không thuộc về tài khoản này.", HttpStatus.FORBIDDEN);
        }

        // Kiểm tra sản phẩm có trong đơn không
        boolean productInBooking = booking.getBookingDetailEntities().stream()
                .anyMatch(d -> d.getProductEntity() != null
                        && d.getProductEntity().getIdProduct().equals(req.getIdProduct()));
        if (!productInBooking) {
            return new MessageResponse("Sản phẩm không có trong đơn thuê này.", HttpStatus.BAD_REQUEST);
        }

        // Kiểm tra đã review chưa (1 booking + 1 product = 1 review)
        boolean exists = reviewRepo.existsByProductEntity_IdProductAndBookingEntity_IdBookingAndUserEntity_IdUser(
                req.getIdProduct(), req.getIdBooking(), req.getIdUser());
        if (exists) {
            return new MessageResponse("Bạn đã đánh giá sản phẩm này cho đơn thuê này rồi.", HttpStatus.CONFLICT);
        }

        ProductEntity product = productRepo.findById(req.getIdProduct()).orElse(null);
        UserEntity    user    = userRepo.findById(req.getIdUser()).orElse(null);
        if (product == null || user == null) {
            return new MessageResponse("Không tìm thấy sản phẩm hoặc người dùng.", HttpStatus.NOT_FOUND);
        }

        ProductReviewEntity review = new ProductReviewEntity();
        review.setProductEntity(product);
        review.setBookingEntity(booking);
        review.setUserEntity(user);
        review.setRating(req.getRating());
        String comment = req.getComment() != null ? req.getComment().trim() : "";
        review.setComment(comment);
        // Tự động ẩn nếu phát hiện từ khiếm nhã
        boolean autoHidden = profanityFilter.containsProfanity(comment);
        review.setHidden(autoHidden);
        review.setAutoHidden(autoHidden);
        review.setCreatedAt(LocalDateTime.now());
        reviewRepo.save(review);

        String msg = autoHidden
                ? "Đánh giá đã được ghi nhận. Nội dung đang chờ kiểm duyệt."
                : "Đánh giá của bạn đã được ghi nhận. Cảm ơn!";
        return new MessageResponse(msg, HttpStatus.OK);
    }

    // ── Lấy summary (avg + count) cho 1 sản phẩm ────────────
    public Map<String, Object> getSummary(Long idProduct) {
        double avg = reviewRepo.avgRatingByProductId(idProduct);
        long   cnt = reviewRepo.countByProductId(idProduct);
        return Map.of(
                "avgRating", Math.round(avg * 10.0) / 10.0,
                "totalReviews", cnt
        );
    }

    // ── Kiểm tra user đã review booking+product chưa ─────────
    public boolean hasReviewed(Long idProduct, Long idBooking, Long idUser) {
        return reviewRepo.existsByProductEntity_IdProductAndBookingEntity_IdBookingAndUserEntity_IdUser(
                idProduct, idBooking, idUser);
    }

    // ── Admin: lấy tất cả reviews, lọc theo keyword / rating ──
    public java.util.List<ProductReviewDTO> getAllReviews(String keyword, int rating) {
        List<org.example.yci_web.Entity.ProductReviewEntity> all = reviewRepo.findAll(
                Sort.by(Sort.Direction.DESC, "createdAt"));
        String kw = keyword == null ? "" : keyword.trim().toLowerCase();
        return all.stream()
                .filter(r -> {
                    boolean matchRating = rating <= 0 || r.getRating() == rating;
                    boolean matchKw = kw.isEmpty()
                            || r.getProductEntity().getNameProduct().toLowerCase().contains(kw)
                            || (r.getComment() != null && r.getComment().toLowerCase().contains(kw))
                            || r.getUserEntity().getFullName().toLowerCase().contains(kw);
                    return matchRating && matchKw;
                })
                .map(this::toAdminDTO)
                .collect(Collectors.toList());
    }

    // ── Admin: xóa review ───────────────────────────────────
    public MessageResponse deleteReview(Long idReview) {
        if (!reviewRepo.existsById(idReview)) {
            return new MessageResponse("Không tìm thấy đánh giá.", HttpStatus.NOT_FOUND);
        }
        reviewRepo.deleteById(idReview);
        return new MessageResponse("Đã xóa đánh giá.", HttpStatus.OK);
    }

    // ── Admin: bật/tắt ẩn comment ────────────────────────────
    public MessageResponse toggleHidden(Long idReview) {
        ProductReviewEntity review = reviewRepo.findById(idReview).orElse(null);
        if (review == null) {
            return new MessageResponse("Không tìm thấy đánh giá.", HttpStatus.NOT_FOUND);
        }
        boolean newState = !Boolean.TRUE.equals(review.getHidden());
        review.setHidden(newState);
        reviewRepo.save(review);
        String msg = newState ? "Đã ẩn nhận xét." : "Đã hiển thị lại nhận xét.";
        return new MessageResponse(msg, HttpStatus.OK);
    }

    private ProductReviewDTO toAdminDTO(org.example.yci_web.Entity.ProductReviewEntity e) {
        ProductReviewDTO dto = toDTO(e);
        dto.setReviewerName(e.getUserEntity().getFullName());
        dto.setProductName(e.getProductEntity().getNameProduct());
        return dto;
    }

    private ProductReviewDTO toDTO(org.example.yci_web.Entity.ProductReviewEntity e) {
        ProductReviewDTO dto = new ProductReviewDTO();
        dto.setIdReview(e.getIdReview());
        dto.setIdProduct(e.getProductEntity().getIdProduct());
        dto.setIdBooking(e.getBookingEntity().getIdBooking());
        dto.setIdUser(e.getUserEntity().getIdUser());
        String name = e.getUserEntity().getFullName();
        if (name != null && name.length() > 1) {
            // Ẩn bớt tên: giữ chữ cái đầu, che phần còn lại
            String[] parts = name.trim().split("\\s+");
            String last = parts[parts.length - 1];
            String first = parts[0];
            String hidden = first.charAt(0) + "*".repeat(Math.max(1, first.length() - 1));
            dto.setReviewerName(parts.length > 1 ? hidden + " " + last : hidden);
        } else {
            dto.setReviewerName("Khách hàng");
        }
        dto.setRating(e.getRating());
        dto.setComment(e.getComment());
        dto.setHidden(Boolean.TRUE.equals(e.getHidden()));
        dto.setAutoHidden(Boolean.TRUE.equals(e.getAutoHidden()));
        dto.setCreatedAt(e.getCreatedAt());
        return dto;
    }
}
