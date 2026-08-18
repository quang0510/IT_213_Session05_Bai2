- Bài 2: Tối ưu Prompt - Tránh bẫy thời gian tương đối cho AI Agent

- System Prompt thiết kế:
  - Cấu trúc System Prompt hoàn chỉnh chứa biến động {current_date}:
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
       - Toàn bộ tham số ngày tháng truyền vào công cụ getRoomAvailability PHẢI tuân thủ tuyệt đối định dạng ISO-8601: yyyy-MM-dd (Ví dụ: 2026-08-19).
       - TUYỆT ĐỐI KHÔNG truyền các chuỗi chữ tương đối (như "ngày mai", "tomorrow", "3 ngày") vào tham số hàm của Tool.

    === NHIỆM VỤ VÀ PHẠM VI HỖ TRỢ ===
    - Hỗ trợ tra cứu phòng trống, tư vấn loại phòng và tính toán chi phí lưu trú.
    - Luôn giữ thái độ lịch sự, chuyên nghiệp, phản hồi ngắn gọn và rõ ràng.

- Mã nguồn Java Controller sau khi tối ưu:
  - File BookingController.java:
```java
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
            2. ĐỊNH DẠNG BẮT BUỘC KHI GỌI TOOL:
               - Toàn bộ tham số ngày tháng truyền vào công cụ 'getRoomAvailability' PHẢI tuân thủ tuyệt đối định dạng ISO-8601: 'yyyy-MM-dd'.
               - TUYỆT ĐỐI KHÔNG truyền các chuỗi tương đối thô vào tham số của Tool.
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
```

- Phân tích & Lập luận kỹ thuật:
  - Bản chất vấn đề bẫy thời gian tương đối:
    - Các mô hình ngôn ngữ lớn (LLM) hoạt động hoàn toàn phi trạng thái (Stateless), dữ liệu tri thức bị đóng băng tại thời điểm hoàn thành huấn luyện (Knowledge Cutoff) và không có kết nối thời gian thực với đồng hồ máy chủ.
    - Khi người dùng đưa ra các từ ngữ chỉ thời gian tương đối như "ngày mai", "3 ngày tới", nếu không có mốc thời gian tham chiếu, LLM sẽ tự bịa ra một mốc ngày ngẫu nhiên hoặc trích xuất nguyên văn chuỗi "ngày mai" để truyền vào tham số của Tool.
    - Khi đó hàm LocalDate.parse("ngày mai") ở backend Java sẽ ném ra ngoại lệ DateTimeParseException, làm sập luồng xử lý và trả về mã lỗi HTTP 500.
  - Cơ chế giải quyết bằng tiêm biến thời gian động:
    - Việc gọi LocalDate.now() trong Controller mỗi khi nhận request đảm bảo rằng mốc thời gian tham chiếu luôn chính xác theo đồng hồ máy chủ tại thời điểm người dùng tương tác.
    - Mốc tham chiếu biến việc phỏng đoán thời gian thành một bài toán số học xác định: Ngày check-in = current_date + 1 ngày, Ngày check-out = Ngày check-in + 3 ngày.
    - Ràng buộc định dạng yyyy-MM-dd trong prompt đảm bảo dữ liệu truyền vào Tool luôn đúng chuẩn ISO, loại bỏ triệt để 100% nguy cơ crash hệ thống do lỗi parse ngày tháng.
