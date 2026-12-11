package vn.cineprime.asm.junit;

import java.time.*;
import org.junit.jupiter.api.*;
import vn.cineprime.domain.Domain.Movie;
import vn.cineprime.domain.MovieLifecycle;
import static org.junit.jupiter.api.Assertions.*;

/** Y3 - JUnit 5: bổ sung ca biên cho vòng đời phim (khung phát hành, nhãn, suất ngoài khung). */
@DisplayName("MovieLifecycle - ca biên bổ sung")
class MovieLifecycleBoundaryTest {
    static Movie movie(LocalDate r, LocalDate e) { Movie m = new Movie(); m.releaseDate = r; m.endDate = e; m.active = true; return m; }
    static final ZoneId VN = MovieLifecycle.ZONE;

    @Test @DisplayName("ID033 Phim chưa thiết lập ngày khởi chiếu mang trạng thái COMING_SOON")
    void noReleaseDateIsComingSoon() { assertEquals("COMING_SOON", MovieLifecycle.status(movie(null, null), LocalDate.of(2026, 11, 12))); }
    @Test @DisplayName("ID034 Đúng ngày khởi chiếu chuyển sang trạng thái NOW_SHOWING")
    void releaseDayIsNowShowing() { assertEquals("NOW_SHOWING", MovieLifecycle.status(movie(LocalDate.of(2026, 11, 12), LocalDate.of(2026, 12, 12)), LocalDate.of(2026, 11, 12))); }
    @Test @DisplayName("ID035 Chuyển đổi nhãn tiếng Việt cho trạng thái phim và mã lạ")
    void labels() {
        assertEquals("Sắp chiếu", MovieLifecycle.label("COMING_SOON"));
        assertEquals("Đang chiếu", MovieLifecycle.label("NOW_SHOWING"));
        assertEquals("Đã kết thúc", MovieLifecycle.label("ENDED"));
        assertEquals("—", MovieLifecycle.label("UNKNOWN"));
    }
    @Test @DisplayName("ID036 Biên khung phát hành phim theo giờ Việt Nam (05/11–15/11/2026)")
    void showtimeInsideWindow() {
        Movie m = movie(LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 15));
        assertTrue(MovieLifecycle.inWindow(m, LocalDate.of(2026, 11, 15).atTime(23, 30).atZone(VN).toInstant()));
        assertFalse(MovieLifecycle.inWindow(m, LocalDate.of(2026, 11, 16).atStartOfDay(VN).toInstant()));
        assertFalse(MovieLifecycle.inWindow(m, LocalDate.of(2026, 11, 4).atTime(23, 59).atZone(VN).toInstant()));
    }
    @Test @DisplayName("ID037 Quy đổi ngày theo múi giờ Việt Nam: 17:30 UTC ngày 15 sang ngày 16/11")
    void utcEveningIsNextVietnamDay() { assertEquals(LocalDate.of(2026, 11, 16), MovieLifecycle.day(Instant.parse("2026-11-15T17:30:00Z"))); }
    @Test @DisplayName("ID038 Cho phép bán vé trước ngày khởi chiếu nhưng chặn sau ngày kết thúc")
    void advanceSalesAllowedButNotAfterEnd() {
        Movie m = movie(LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 25));
        assertFalse(MovieLifecycle.afterEnd(m, LocalDate.of(2026, 11, 28).atTime(10, 0).atZone(VN).toInstant()));
        assertTrue(MovieLifecycle.afterEnd(m, LocalDate.of(2026, 12, 26).atTime(10, 0).atZone(VN).toInstant()));
    }
    @Test @DisplayName("ID039 Thông báo lỗi ngoài khung phát hành định dạng dd/MM/yyyy chính xác")
    void windowErrorText() {
        Movie m = movie(LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 15));
        assertNull(MovieLifecycle.windowError(m, LocalDate.of(2026, 11, 10).atTime(10, 0).atZone(VN).toInstant()));
        assertEquals("Ngày chiếu phải nằm trong thời gian phát hành của phim (05/11/2026 – 15/11/2026).", MovieLifecycle.windowError(m, LocalDate.of(2026, 11, 25).atTime(10, 0).atZone(VN).toInstant()));
    }
    @Test @DisplayName("ID040 Phim ở trạng thái ẩn (active=false) không hiển thị trên danh sách công khai")
    void hiddenMovieNotListed() { Movie m = movie(LocalDate.of(2026, 11, 1), null); m.active = false; assertFalse(MovieLifecycle.listed(m, LocalDate.of(2026, 11, 12))); }
}
