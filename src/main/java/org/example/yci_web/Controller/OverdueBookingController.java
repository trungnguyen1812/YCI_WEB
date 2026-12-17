package org.example.yci_web.Controller;

import org.example.yci_web.Model.DTO.BookingDTO;
import org.example.yci_web.Model.DTO.OverdueContactLogDTO;
import org.example.yci_web.Model.Request.OverdueContactRequest;
import org.example.yci_web.Model.Response.DataResponse;
import org.example.yci_web.Model.Response.MessageResponse;
import org.example.yci_web.Service.OverdueBookingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/admin/overdue")
public class OverdueBookingController {

    @Autowired
    private OverdueBookingService overdueBookingService;

    /** Danh sách booking đang OVERDUE */
    @GetMapping
    public ResponseEntity<Object> getOverdueBookings() {
        List<BookingDTO> list = overdueBookingService.getOverdueBookings();
        DataResponse resp = new DataResponse();
        resp.setData(list);
        resp.setMessage("Thành công");
        resp.setStatus(HttpStatus.OK);
        return ResponseEntity.ok(resp);
    }

    /** Lịch sử liên hệ của 1 booking */
    @GetMapping("/{bookingId}/logs")
    public ResponseEntity<Object> getLogs(@PathVariable Long bookingId) {
        List<OverdueContactLogDTO> logs = overdueBookingService.getContactLogs(bookingId);
        DataResponse resp = new DataResponse();
        resp.setData(logs);
        resp.setMessage("Thành công");
        resp.setStatus(HttpStatus.OK);
        return ResponseEntity.ok(resp);
    }

    /** Ghi log liên hệ + xử lý WAIT/CANCEL */
    @PostMapping("/contact")
    public ResponseEntity<Object> handleContact(@RequestBody OverdueContactRequest request) {
        MessageResponse response = overdueBookingService.handleOverdueContact(request);
        return new ResponseEntity<>(response, response.getStatus());
    }

    /** Kiểm tra xung đột lịch khi cập nhật giờ nhận mới */
    @GetMapping("/{bookingId}/check-conflict")
    public ResponseEntity<Object> checkConflict(
            @PathVariable Long bookingId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime newPickupTime) {
        MessageResponse response = overdueBookingService.checkTimeConflict(bookingId, newPickupTime);
        return new ResponseEntity<>(response, response.getStatus());
    }
}
