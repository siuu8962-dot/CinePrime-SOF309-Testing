package vn.cineprime.web;

import java.time.LocalDate;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

/** Y3 - JUnit 5: hàm hiển thị dùng chung của PageAdvice (chữ viết tắt avatar, tên thứ trong tuần). */
class PageAdviceHelpersTest {
    @Test @DisplayName("ID055 Chữ viết tắt avatar lấy chữ đầu của từ đầu và từ cuối")
    void initialsFirstAndLast() { assertEquals("LB", PageAdvice.initials("Lê Gia Bảo")); assertEquals("PK", PageAdvice.initials("  phạm   minh  khôi ")); }
    @Test @DisplayName("ID056 Biên tên 1 từ, chuỗi rỗng và null trả về ký tự mặc định")
    void initialsEdgeCases() { assertEquals("B", PageAdvice.initials("Bảo")); assertEquals("?", PageAdvice.initials("")); assertEquals("?", PageAdvice.initials(null)); }
    @Test @DisplayName("ID057 Viết hoa đúng ký tự tiếng Việt Đ và Â")
    void vietnameseUppercase() { assertEquals("ĐÂ", PageAdvice.initials("đặng ân")); }
    @Test @DisplayName("ID058 Hiển thị đúng tên thứ tiếng Việt từ Thứ 2 đến Chủ nhật")
    void weekdayNames() {
        assertEquals("Thứ 2", PageAdvice.weekday(LocalDate.of(2026, 11, 9)));
        assertEquals("Thứ 4", PageAdvice.weekday(LocalDate.of(2026, 11, 11)));
        assertEquals("Thứ 7", PageAdvice.weekday(LocalDate.of(2026, 11, 14)));
        assertEquals("Chủ nhật", PageAdvice.weekday(LocalDate.of(2026, 11, 15)));
    }
}
