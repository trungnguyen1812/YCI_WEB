package org.example.yci_web.Controller;

import org.example.yci_web.Model.Request.ProductReviewRequest;
import org.example.yci_web.Model.Response.DataResponse;
import org.example.yci_web.Model.Response.MessageResponse;
import org.example.yci_web.Service.ProductReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class ProductReviewController {

    @Autowired
    private ProductReviewService reviewService;

    /** Public: lấy đánh giá của 1 sản phẩm */
    @GetMapping("/api/product/{idProduct}/reviews")
    public ResponseEntity<Object> getReviews(@PathVariable Long idProduct) {
        DataResponse res = reviewService.getReviewsByProduct(idProduct);
        return new ResponseEntity<>(res, HttpStatus.OK);
    }

    /** Admin: lấy tất cả reviews (có phân trang, lọc theo sản phẩm) */
    @GetMapping("/api/admin/reviews")
    public ResponseEntity<Object> getAllReviews(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "0") int rating) {
        return ResponseEntity.ok(reviewService.getAllReviews(keyword, rating));
    }

    /** Admin: xóa review */
    @DeleteMapping("/api/admin/reviews/{idReview}")
    public ResponseEntity<Object> deleteReview(@PathVariable Long idReview) {
        return ResponseEntity.ok(reviewService.deleteReview(idReview));
    }

    /** Admin: bật/tắt ẩn comment */
    @PatchMapping("/api/admin/reviews/{idReview}/toggle-hidden")
    public ResponseEntity<Object> toggleHidden(@PathVariable Long idReview) {
        return ResponseEntity.ok(reviewService.toggleHidden(idReview));
    }

    /** Khách đã COMPLETED gửi đánh giá */
    @PostMapping("/api/review")
    public ResponseEntity<Object> addReview(@RequestBody ProductReviewRequest req) {
        MessageResponse res = reviewService.addReview(req);
        return new ResponseEntity<>(res, res.getStatus());
    }

    /** Kiểm tra đã review chưa: ?idProduct=&idBooking=&idUser= */
    @GetMapping("/api/review/check")
    public ResponseEntity<Object> checkReviewed(
            @RequestParam Long idProduct,
            @RequestParam Long idBooking,
            @RequestParam Long idUser) {
        boolean reviewed = reviewService.hasReviewed(idProduct, idBooking, idUser);
        return ResponseEntity.ok(java.util.Map.of("reviewed", reviewed));
    }
}
