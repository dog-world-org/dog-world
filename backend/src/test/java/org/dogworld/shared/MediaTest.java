package org.dogworld.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.zip.CRC32;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class MediaTest {

    private static final Instant NOW = Instant.parse("2026-12-24T10:00:00Z");
    private static final String SECRET = "GPS 12.9716 77.5946 home";

    private final MediaFileRepository files = mock();
    private final MediaStorage storage = mock();
    private final Media media = new Media(files, storage, Clock.fixed(NOW, ZoneOffset.UTC), 1_000_000, 400);

    @Test
    void aPhonePhotoIsMadeSmallerAndSavedWithoutItsHiddenLocationData() throws IOException {
        when(files.save(any())).thenAnswer(call -> withId(call.getArgument(0), 41L));
        byte[] upload = withExif(jpeg(1200, 800), SECRET);
        assertThat(new String(upload, StandardCharsets.ISO_8859_1)).contains(SECRET);

        long id = media.storePhoto(upload, 5L);

        assertThat(id).isEqualTo(41L);
        var bytes = ArgumentCaptor.forClass(byte[].class);
        var key = ArgumentCaptor.forClass(String.class);
        verify(storage).save(key.capture(), bytes.capture());
        assertThat(key.getValue()).matches("[a-f0-9]{32}\\.jpg");
        assertThat(new String(bytes.getValue(), StandardCharsets.ISO_8859_1)).doesNotContain(SECRET)
                .doesNotContain("Exif");
        BufferedImage saved = ImageIO.read(new ByteArrayInputStream(bytes.getValue()));
        assertThat(saved.getWidth()).isEqualTo(400);
        assertThat(saved.getHeight()).isEqualTo(267);
        var row = ArgumentCaptor.forClass(MediaFile.class);
        verify(files).save(row.capture());
        assertThat(row.getValue().getUploaderId()).isEqualTo(5L);
        assertThat(row.getValue().getStorageKey()).isEqualTo(key.getValue());
        assertThat(row.getValue().getMime()).isEqualTo("image/jpeg");
    }

    @Test
    void aSmallPngIsKeptAtItsSizeAsAJpeg() throws IOException {
        when(files.save(any())).thenAnswer(call -> withId(call.getArgument(0), 42L));

        media.storePhoto(png(300, 200), 5L);

        var bytes = ArgumentCaptor.forClass(byte[].class);
        verify(storage).save(anyString(), bytes.capture());
        BufferedImage saved = ImageIO.read(new ByteArrayInputStream(bytes.getValue()));
        assertThat(saved.getWidth()).isEqualTo(300);
        assertThat(saved.getHeight()).isEqualTo(200);
    }

    @Test
    void aFileThatIsNotAPictureIsRefusedAndNothingIsSaved() {
        assertThatThrownBy(() -> media.storePhoto("<script>alert(1)</script>".getBytes(), 5L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("photo.unreadable"));
        verifyNoInteractions(storage, files);
    }

    @Test
    void aGifIsRefusedBecauseOnlyJpegAndPngAreAccepted() throws IOException {
        var gif = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB), "gif", gif);

        assertThatThrownBy(() -> media.storePhoto(gif.toByteArray(), 5L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("photo.unreadable"));
        verifyNoInteractions(storage);
    }

    @Test
    void aFileOverTheSizeLimitIsRefusedBeforeItIsRead() {
        assertThatThrownBy(() -> media.storePhoto(new byte[1_000_001], 5L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("photo.too_big"));
        verifyNoInteractions(storage, files);
    }

    @Test
    void aSmallFileClaimingHugeDimensionsIsRefusedWithoutDecodingIt() throws IOException {
        byte[] bomb = withPngSize(png(10, 10), 20_000, 20_000);

        assertThatThrownBy(() -> media.storePhoto(bomb, 5L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("photo.unreadable"));
        verifyNoInteractions(storage);
    }

    @Test
    void forgettingAPhotoMarksItsRowDeletedAndRemovesTheFile() throws IOException {
        MediaFile file = withId(new MediaFile("ab" + "0".repeat(30) + ".jpg", "image/jpeg", 10, 1, 1, 5L, false), 41L);
        when(files.findById(41L)).thenReturn(Optional.of(file));

        media.forget(41L, 5L);

        assertThat(file.getDeletedAt()).isEqualTo(NOW);
        assertThat(file.getDeletedBy()).isEqualTo(5L);
        verify(storage).delete("ab" + "0".repeat(30) + ".jpg");
    }

    @Test
    void aPublicPhotoCanBeReadByAnyoneButAPrivateOneAnswersNotFound() throws IOException {
        String key = "cd" + "0".repeat(30) + ".jpg";
        when(files.findById(1L)).thenReturn(Optional.of(new MediaFile(key, "image/jpeg", 3, 1, 1, 5L, true)));
        when(files.findById(2L)).thenReturn(Optional.of(new MediaFile(key, "image/jpeg", 3, 1, 1, 5L, false)));
        when(storage.read(key)).thenReturn(new byte[] {1, 2, 3});

        assertThat(media.readPublic(1L).bytes()).containsExactly(1, 2, 3);
        assertThatThrownBy(() -> media.readPublic(2L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("photo.unknown"));
        assertThatThrownBy(() -> media.readPublic(3L))
                .isInstanceOfSatisfying(ApiProblem.class, e -> assertThat(e.code()).isEqualTo("photo.unknown"));
    }

    @Test
    void aPhotoForEveryoneIsStoredAsPublicAndAHealthCardPhotoAsPrivate() throws IOException {
        when(files.save(any())).thenAnswer(call -> withId(call.getArgument(0), 50L));

        media.storePublicPhoto(jpeg(100, 100), 1L);
        media.storePhoto(jpeg(100, 100), 5L);

        var rows = ArgumentCaptor.forClass(MediaFile.class);
        verify(files, org.mockito.Mockito.times(2)).save(rows.capture());
        assertThat(rows.getAllValues()).extracting(MediaFile::isPublic).containsExactly(true, false);
    }

    @Test
    void forgettingNoPhotoDoesNothing() {
        media.forget(null, 5L);

        verifyNoInteractions(files, storage);
    }

    @Test
    void diskStorageRefusesAKeyThatCouldPointOutsideItsFolder() {
        var disk = new LocalDiskStorage("/srv/media");

        assertThatThrownBy(() -> disk.path("../../etc/passwd")).isInstanceOf(IllegalArgumentException.class);
        assertThat(disk.path("ab" + "0".repeat(30) + ".jpg").toString())
                .isEqualTo("/srv/media/ab/ab" + "0".repeat(30) + ".jpg");
    }

    private static MediaFile withId(MediaFile file, long id) {
        ReflectionTestUtils.setField(file, "id", id);
        return file;
    }

    private static byte[] jpeg(int width, int height) throws IOException {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "jpeg", out);
        return out.toByteArray();
    }

    private static byte[] png(int width, int height) throws IOException {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", out);
        return out.toByteArray();
    }

    /** Puts an EXIF block (as a phone does) right after the JPEG start marker. */
    private static byte[] withExif(byte[] jpeg, String text) {
        byte[] payload = ("Exif\0\0" + text).getBytes(StandardCharsets.ISO_8859_1);
        var out = ByteBuffer.allocate(jpeg.length + payload.length + 4);
        out.put(jpeg, 0, 2).put((byte) 0xFF).put((byte) 0xE1).putShort((short) (payload.length + 2)).put(payload);
        out.put(jpeg, 2, jpeg.length - 2);
        return out.array();
    }

    /** Changes the width and height a PNG claims (its IHDR block), with a correct checksum. */
    private static byte[] withPngSize(byte[] png, int width, int height) {
        ByteBuffer bytes = ByteBuffer.wrap(png.clone());
        bytes.putInt(16, width).putInt(20, height);
        var crc = new CRC32();
        crc.update(bytes.array(), 12, 17);
        bytes.putInt(29, (int) crc.getValue());
        return bytes.array();
    }
}
