package vn.cineprime.auth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

/** Y3 - JUnit 5 (bảo mật): AccountController.localPath chặn open-redirect và header injection ở tham số next. Cùng package vì hàm là package-private. */
class OpenRedirectGuardTest {
    @ParameterizedTest(name = "ID052 Đường dẫn nội bộ \"{0}\" hợp lệ")
    @ValueSource(strings = {"/", "/movies/dao-pho", "/orders/25?tab=qr"})
    void localPathsAccepted(String path) { assertTrue(AccountController.localPath(path)); }

    @ParameterizedTest(name = "ID053 Đường dẫn không an toàn bị chặn #{index}")
    @ValueSource(strings = {"//attacker.test", "https://attacker.test", "attacker.test/go", "/x\\y", "/x\r\nX-Inject: 1", "/x\u0000y"})
    void unsafePathsRejected(String path) { assertFalse(AccountController.localPath(path)); }

    @Test @DisplayName("ID054 Biên độ dài đường dẫn: null và 513 ký tự bị chặn, 512 ký tự hợp lệ")
    void nullAndTooLongRejected() {
        assertFalse(AccountController.localPath(null));
        assertFalse(AccountController.localPath("/" + "b".repeat(512)));
        assertTrue(AccountController.localPath("/" + "b".repeat(511)));
    }
}
