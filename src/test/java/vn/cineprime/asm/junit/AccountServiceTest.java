package vn.cineprime.asm.junit;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import vn.cineprime.auth.AccountService;
import vn.cineprime.domain.Domain.User;
import vn.cineprime.domain.Store;
import vn.cineprime.notification.Notifications;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Y3 - JUnit 5 + Mockito: kiểm thử nghiệp vụ Đăng ký, mật khẩu và đặt lại mật khẩu của AccountService. */
@DisplayName("AccountService - đăng ký, mật khẩu và mã đặt lại")
class AccountServiceTest {
    private Store db;
    private Notifications notices;
    private AccountService service;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @BeforeEach void setUp() {
        db = mock(Store.class);
        notices = mock(Notifications.class);
        when(db.first(any(), anyString(), any(Object[].class))).thenReturn(Optional.empty());
        when(db.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        service = new AccountService(db, encoder, Clock.fixed(Instant.parse("2026-11-12T03:00:00Z"), ZoneOffset.UTC), notices);
    }

    @Test @DisplayName("ID001 Mật khẩu đúng 10 ký tự hợp lệ được chấp nhận")
    void passwordTenCharactersIsAccepted() { assertDoesNotThrow(() -> service.passwordValid("baomat2026")); }

    @ParameterizedTest(name = "ID002 Mật khẩu không hợp lệ \"{0}\" bị từ chối")
    @NullSource @ValueSource(strings = {"", "matkhau99"})
    void shortOrNullPasswordIsRejected(String raw) {
        var e = assertThrows(IllegalArgumentException.class, () -> service.passwordValid(raw));
        assertTrue(e.getMessage().contains("ít nhất 10 ký tự"));
    }

    @Test @DisplayName("ID003 Biên BCrypt theo byte UTF-8: 72 byte đạt, 73 byte và 90 byte bị chặn")
    void passwordByteBoundary() {
        assertDoesNotThrow(() -> service.passwordValid("k".repeat(72)));
        assertThrows(IllegalArgumentException.class, () -> service.passwordValid("k".repeat(73)));
        assertThrows(IllegalArgumentException.class, () -> service.passwordValid("ệ".repeat(30)), "30 ký tự tiếng Việt = 90 byte UTF-8");
    }

    @ParameterizedTest(name = "ID004 Email sai cú pháp \"{0}\" bị từ chối")
    @ValueSource(strings = {"emailkhongacong", "user@local", "le bao@mail.vn", "@moviehub.vn", "khachhang@"})
    void invalidEmailRejected(String email) {
        var e = assertThrows(IllegalArgumentException.class, () -> service.register(email, "Lê Minh Quân", "CineTest@2026"));
        assertEquals("Kiểm tra email và họ tên.", e.getMessage());
        verify(db, never()).save(any(User.class));
    }

    @Test @DisplayName("ID005 Biên độ dài họ tên: rỗng và 101 ký tự bị chặn, 100 ký tự được chấp nhận")
    void invalidNameRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.register("quan.le@cineprime.vn", "   ", "CineTest@2026"));
        assertThrows(IllegalArgumentException.class, () -> service.register("quan.le@cineprime.vn", "B".repeat(101), "CineTest@2026"));
        assertDoesNotThrow(() -> service.register("quan.le@cineprime.vn", "B".repeat(100), "CineTest@2026"));
    }

    @Test @DisplayName("ID006 Biên độ dài email: vượt quá 254 ký tự (255 ký tự) bị từ chối")
    void emailTooLongRejected() {
        String longEmail = "q".repeat(250) + "@c.vn";
        assertThrows(IllegalArgumentException.class, () -> service.register(longEmail, "Quân", "CineTest@2026"));
    }

    @Test @DisplayName("ID007 Đăng ký trùng email trả thông báo chung để tránh lộ tài khoản")
    void duplicateEmailUsesGenericMessage() {
        when(db.first(eq(User.class), eq("where e.email=?1"), eq("daco.tk@cineprime.vn"))).thenReturn(Optional.of(new User()));
        var e = assertThrows(IllegalArgumentException.class, () -> service.register("daco.tk@cineprime.vn", "Quân", "CineTest@2026"));
        assertTrue(e.getMessage().startsWith("Không thể đăng ký email này"));
    }

    @Test @DisplayName("ID008 Đăng ký hợp lệ chuẩn hóa email, cắt khoảng trắng tên, băm BCrypt và gán vai trò CUSTOMER")
    void registerNormalisesAndHashes() {
        User u = service.register("  BAO.Le@CinePrime.VN ", "  Lê Minh Quân ", "CineTest@2026");
        assertEquals("bao.le@cineprime.vn", u.email);
        assertEquals("Lê Minh Quân", u.name);
        assertNotEquals("CineTest@2026", u.passwordHash);
        assertTrue(encoder.matches("CineTest@2026", u.passwordHash));
        assertEquals("CUSTOMER", u.role, "Tài khoản tự đăng ký luôn mang vai trò CUSTOMER");
    }

    @Test @DisplayName("ID009 Hàm hash() tạo chuỗi SHA-256 hex 64 ký tự nhất quán theo đầu vào")
    void tokenHashIsDeterministicSha256() {
        assertEquals(AccountService.hash("cine"), AccountService.hash("cine"));
        assertEquals(64, AccountService.hash("cine").length());
        assertNotEquals(AccountService.hash("cine"), AccountService.hash("cinf"));
        assertEquals("1694f8317982ddce140c9cd2cc6f2aac7592f47cb6f716f0775c330c138452bf", AccountService.hash("cine"));
    }

    @Test @DisplayName("ID010 Hàm token() tạo chuỗi 43 ký tự URL-safe duy nhất qua 1000 lần sinh")
    void tokensAreLongAndUnique() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            String t = AccountService.token();
            assertEquals(43, t.length());
            assertTrue(t.matches("[A-Za-z0-9_-]+"));
            assertTrue(seen.add(t), "Phát hiện token trùng lặp");
        }
    }

    @Test @DisplayName("ID011 Quên mật khẩu với email chưa tồn tại xử lý im lặng, không gửi mail")
    void forgotUnknownEmailIsSilent() {
        assertDoesNotThrow(() -> service.forgot("chuadangky@cineprime.vn"));
        verifyNoInteractions(notices);
    }

    @Test @DisplayName("ID012 Đặt lại mật khẩu với token không hợp lệ bị từ chối")
    void resetWithUnknownTokenRejected() {
        var e = assertThrows(IllegalArgumentException.class, () -> service.reset("ma-dat-lai-sai-999", "MatKhauMoi@2026"));
        assertEquals("Liên kết không hợp lệ hoặc đã hết hạn.", e.getMessage());
    }

    @Test @DisplayName("ID013 Đặt lại mật khẩu với mật khẩu mới dưới 10 ký tự bị chặn trước khi kiểm tra token")
    void resetWithShortPasswordRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.reset("ma-bat-ky", "12345"));
    }
}
