package com.rikkei.ai.controller;

import com.rikkei.ai.service.BookingService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/booking")
public class BookingController {

    private final ChatClient chatClient;

    private static final String SYSTEM_PROMPT_TEMPLATE = """
            Bạn là Trợ lý ảo chuyên nghiệp phụ trách dịch vụ đặt phòng của khách sạn R-Hotels (AI Booking Agent).

            === NGỮ CẢNH HỆ THỐNG VÀ THỜI GIAN THỰC TẾ ===
            - Hôm nay là ngày: {current_date} (Định dạng: yyyy-MM-dd, theo múi giờ hệ thống của máy chủ).
            - Mọi tính toán về thời gian, ngày nhận phòng (check-in) và ngày trả phòng (check-out) PHẢI lấy ngày hôm nay ({current_date}) làm mốc tham chiếu toán học tuyệt đối.

            === NGUYÊN TẮC QUY ĐỔI THỜI GIAN TƯƠNG ĐỐI ===
            1. Khi khách hàng sử dụng các từ ngữ chỉ thời gian tương đối, bạn PHẢI tự động tính toán chính xác ra ngày cụ thể:
               - "hôm nay", "ngay bây giờ" -> Ngày check-in = {current_date}
               - "ngày mai", "tomorrow" -> Ngày check-in = {current_date} + 1 ngày
               - "ngày kia", "ngày mốt" -> Ngày check-in = {current_date} + 2 ngày
               - "trong X ngày", "ở X đêm" -> Ngày check-out = Ngày check-in + X ngày
               - "cuối tuần này", "thứ 6 tuần tới" -> Tính toán chính xác ngày thứ 6/thứ 7 gần nhất tiếp theo tính từ {current_date}.
            2. ĐỊNH DẠNG BẮT BUỘC KHI GỌI TOOL:
               - Toàn bộ tham số ngày tháng truyền vào công cụ 'getRoomAvailability' PHẢI tuân thủ tuyệt đối định dạng ISO-8601: 'yyyy-MM-dd'.
               - TUYỆT ĐỐI KHÔNG truyền các chuỗi tương đối thô (như "ngày mai", "3 ngày") vào tham số của Tool.

            === NHIỆM VỤ VÀ PHẠM VI HỖ TRỢ ===
            - Hỗ trợ tra cứu phòng trống, tư vấn loại phòng và tính toán chi phí lưu trú.
            - Luôn giữ thái độ lịch sự, chuyên nghiệp, phản hồi ngắn gọn và rõ ràng.
            """;

    public BookingController(ChatClient.Builder builder, BookingService bookingService) {
        this.chatClient = builder
                .defaultTools(bookingService)
                .build();
    }

    @GetMapping("/check")
    public String checkRoom(@RequestParam String message) {
        String currentDate = LocalDate.now().toString();

        return this.chatClient.prompt()
                .system(sp -> sp.text(SYSTEM_PROMPT_TEMPLATE)
                                .param("current_date", currentDate))
                .user(message)
                .call()
                .content();
    }
}
