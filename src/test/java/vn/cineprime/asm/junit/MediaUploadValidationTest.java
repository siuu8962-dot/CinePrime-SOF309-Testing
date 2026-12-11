package vn.cineprime.asm.junit;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import vn.cineprime.media.MediaService;
import static org.junit.jupiter.api.Assertions.*;

/** Y3 - JUnit 5: kiểm tra upload poster/banner/trailer (định dạng, kích thước, nội dung thật). Biểu mẫu Admin gọi MediaService.upload. */
@DisplayName("MediaService.upload - kiểm tra file tải lên")
class MediaUploadValidationTest {
    @TempDir Path dir;
    MediaService media;
    @BeforeEach void setUp() { media = new MediaService(dir.toString()); }

    static byte[] png(int w, int h) throws Exception {
        var out = new ByteArrayOutputStream(); ImageIO.write(new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB), "png", out); return out.toByteArray();
    }
    String message(MockMultipartFile f, String kind) { return assertThrows(IllegalArgumentException.class, () -> media.upload(f, kind)).getMessage(); }

    @Test @DisplayName("ID041 Tải tệp rỗng bị báo lỗi yêu cầu chọn tệp")
    void emptyFileRejected() { assertEquals("Chọn file để tải lên.", message(new MockMultipartFile("f", new byte[0]), "poster")); }
    @Test @DisplayName("ID042 Loại trường upload không thuộc danh mục hỗ trợ bị từ chối")
    void unknownKindRejected() throws Exception { assertEquals("Loại trường upload không hợp lệ.", message(new MockMultipartFile("f", "pic.png", "image/png", png(16, 16)), "avatar")); }
    @Test @DisplayName("ID043 Tệp văn bản giả mạo MIME image/png bị từ chối khi giải mã nội dung")
    void fakeImageRejected() { assertTrue(message(new MockMultipartFile("f", "pic.png", "image/png", "noi dung gia anh".getBytes()), "poster").startsWith("Không đọc được ảnh")); }
    @Test @DisplayName("ID044 Các định dạng GIF, PDF, SVG, HTML bị chặn upload")
    void disallowedTypesRejected() {
        for (String type : new String[]{"image/gif", "application/pdf", "image/svg+xml", "text/html"})
            assertEquals("Chỉ nhận ảnh JPG, PNG hoặc WEBP, tối đa 5 MB.", message(new MockMultipartFile("f", "doc", type, new byte[]{1, 2, 3}), "poster"));
    }
    @Test @DisplayName("ID045 Ảnh PNG 360x540 hợp lệ được lưu dưới tên UUID tại /media/")
    void validPngSaved() throws Exception {
        String url = media.upload(new MockMultipartFile("f", "poster-phim.png", "image/png", png(360, 540)), "poster");
        assertTrue(url.matches("/media/[a-f0-9-]{36}\\.png"));
        assertTrue(dir.resolve(url.substring(7)).toFile().isFile());
    }
    @Test @DisplayName("ID046 Ảnh vượt biên kích thước 8000px (8001x20) bị từ chối")
    void oversizeDimensionRejected() throws Exception { assertEquals("Ảnh tối đa 8000px mỗi chiều.", message(new MockMultipartFile("f", "wide.png", "image/png", png(8001, 20)), "poster")); }
    @Test @DisplayName("ID047 Banner bắt buộc dạng ngang (tối thiểu 560px và tỉ lệ >= 4:3)")
    void bannerMustBeLandscape() throws Exception {
        assertTrue(message(new MockMultipartFile("f", "banner.png", "image/png", png(360, 540)), "banner").startsWith("Ảnh banner cần là ảnh ngang"));
        assertTrue(media.upload(new MockMultipartFile("f", "banner.png", "image/png", png(1920, 720)), "banner").startsWith("/media/"));
    }
    @Test @DisplayName("ID048 Trailer kiểm tra chữ ký ftyp của MP4, chặn tệp MP4 giả")
    void trailerMustBeRealMp4() {
        assertEquals("Trailer MP4 không hợp lệ.", message(new MockMultipartFile("f", "clip.mp4", "video/mp4", "9876543210XY".getBytes()), "trailer"));
        byte[] ok = {0, 0, 0, 24, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm'};
        assertDoesNotThrow(() -> media.upload(new MockMultipartFile("f", "clip.mp4", "video/mp4", ok), "trailer"));
    }
    @Test @DisplayName("ID049 Hàm read() chặn tấn công path traversal và tên tệp sai chuẩn UUID")
    void readRejectsTraversal() {
        assertThrows(IllegalArgumentException.class, () -> media.read("../../windows/win.ini"));
        assertThrows(IllegalArgumentException.class, () -> media.read("photo.jpg"));
    }
    @Test @DisplayName("ID050 Hàm image() chặn liên kết ngoài và đường dẫn /media không tồn tại")
    void imageReferencePolicy() {
        assertEquals("", media.image("  "));
        assertThrows(IllegalArgumentException.class, () -> media.image("https://untrusted.test/img.png"));
        assertThrows(IllegalArgumentException.class, () -> media.image("/media/00000000-0000-0000-0000-000000000000.png"));
    }
    @Test @DisplayName("ID051 Kiểm tra biên tỉ lệ khung hình wide, framed và portrait")
    void aspectRules() {
        assertTrue(MediaService.wide(1920, 640)); assertFalse(MediaService.wide(1599, 400)); assertFalse(MediaService.wide(1600, 1000));
        assertTrue(MediaService.framed(560, 420)); assertFalse(MediaService.framed(559, 300)); assertFalse(MediaService.framed(1000, 900));
        assertTrue(MediaService.portrait(400, 500)); assertFalse(MediaService.portrait(500, 500));
    }
}
