package org.example.yci_web.Model.DTO;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class OverdueContactLogDTO {
    private Long id;
    private Long bookingId;
    private String contactResult;
    private String note;
    private String actionTaken;
    private Long handledBy;
    private LocalDateTime handledAt;
    private LocalDateTime newPickupTime;
}
