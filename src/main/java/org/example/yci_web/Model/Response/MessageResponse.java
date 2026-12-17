package org.example.yci_web.Model.Response;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.http.HttpStatus;

@Getter
@Setter
public class MessageResponse {
    private String message;
    private HttpStatus status;
    /** Payload tùy chọn (vd: id đơn vừa tạo) để frontend dùng ngay sau thao tác */
    private Object data;

    public MessageResponse() {
    }

    public MessageResponse(String message, HttpStatus status) {
        this.message = message;
        this.status = status;
    }
}
