package com.rikkei.ai.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    @Tool(description = "Kiểm tra tính trạng còn phòng trống của khách sạn dựa trên ngày nhận phòng (checkInDate, định dạng yyyy-MM-dd), ngày trả phòng (checkOutDate, định dạng yyyy-MM-dd) và loại phòng (roomType, ví dụ: Deluxe, Standard). Trả về trạng thái và đơn giá mỗi đêm.")
    public String getRoomAvailability(String checkInDate, String checkOutDate, String roomType) {
        log.info("Tool [getRoomAvailability] được gọi với: checkIn={}, checkOut={}, roomType={}", checkInDate, checkOutDate, roomType);

        try {
            LocalDate start = LocalDate.parse(checkInDate);
            LocalDate end = LocalDate.parse(checkOutDate);

            if (start.isAfter(end)) {
                return "Lỗi nghiệp vụ: Ngày nhận phòng không thể sau ngày trả phòng.";
            }

            boolean isAvailable = "Deluxe".equalsIgnoreCase(roomType) || "Standard".equalsIgnoreCase(roomType);
            return isAvailable
                    ? String.format("Phòng %s CÒN TRỐNG từ ngày %s đến ngày %s. Giá tham khảo: 1.200.000 VNĐ/đêm.", roomType, start, end)
                    : String.format("Rất tiếc, phòng %s đã HẾT từ %s đến %s.", roomType, start, end);
        } catch (Exception e) {
            log.error("Lỗi khi parse ngày tháng trong Tool: {}", e.getMessage());
            return "Lỗi: Định dạng ngày tháng không hợp lệ (yêu cầu yyyy-MM-dd): " + e.getMessage();
        }
    }
}
