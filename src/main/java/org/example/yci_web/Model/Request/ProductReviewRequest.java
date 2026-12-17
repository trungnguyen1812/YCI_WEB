package org.example.yci_web.Model.Request;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProductReviewRequest {
    private Long idProduct;
    private Long idBooking;
    private Long idUser;
    private Integer rating;   // 1–5
    private String comment;
}
