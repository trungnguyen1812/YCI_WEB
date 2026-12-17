package org.example.yci_web.Model.DTO;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ProductReviewDTO {
    private Long idReview;
    private Long idProduct;
    private Long idBooking;
    private Long idUser;
    private String reviewerName;
    private String productName;
    private Integer rating;
    private String comment;
    private Boolean hidden;
    private Boolean autoHidden;
    @DateTimeFormat(pattern = "dd-MM-yyyy HH:mm:ss")
    private LocalDateTime createdAt;
}
