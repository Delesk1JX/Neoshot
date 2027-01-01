package dev.delesk1jx.neoshot.legacy;

import com.mojang.blaze3d.platform.NativeImage;
import dev.delesk1jx.neoshot.FileFormat;
import dev.delesk1jx.neoshot.NeoshotFiles;
import dev.delesk1jx.neoshot.legacy.mixin.NativeImageAccessor;
import org.lwjgl.stb.STBIWriteCallback;
import org.lwjgl.stb.STBImageWrite;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.WritableByteChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/** Encodes a captured NativeImage with stb_image_write on the IO thread. */
final class NativeImageWriter {
    private NativeImageWriter() {
    }

    static void write(NativeImage image, Path file, FileFormat format, int jpegQuality) throws IOException {
        long pointer = ((NativeImageAccessor) (Object) image).neoshot$pixels();
        int width = image.getWidth();
        int height = image.getHeight();
        int components = image.format().components();
        int quality = Math.max(1, Math.min(100, jpegQuality));

        NeoshotFiles.writeAtomically(file, temp ->
                encodeTo(temp, pointer, width, height, components, format, quality));
    }

    private static void encodeTo(Path temp, long pointer, int width, int height, int components,
                                 FileFormat format, int quality) throws IOException {
        try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING);
             WriteCallback callback = new WriteCallback(channel)) {
            int written = switch (format) {
                case PNG -> STBImageWrite.nstbi_write_png_to_func(callback.address(), 0L, width, height, components, pointer, 0);
                case JPG -> STBImageWrite.nstbi_write_jpg_to_func(callback.address(), 0L, width, height, components, pointer, quality);
                case TGA -> STBImageWrite.nstbi_write_tga_to_func(callback.address(), 0L, width, height, components, pointer);
                case BMP -> STBImageWrite.nstbi_write_bmp_to_func(callback.address(), 0L, width, height, components, pointer);
            };

            if (callback.exception != null) {
                throw callback.exception;
            }
            if (written == 0) {
                throw new IOException("Image encoder produced no data for " + format);
            }
        }
    }

    private static final class WriteCallback extends STBIWriteCallback implements AutoCloseable {
        private final WritableByteChannel channel;
        private IOException exception;

        private WriteCallback(WritableByteChannel channel) {
            this.channel = channel;
        }

        @Override
        public void invoke(long context, long data, int size) {
            if (exception != null) {
                return;
            }
            ByteBuffer buffer = STBIWriteCallback.getData(data, size);
            try {
                while (buffer.hasRemaining()) {
                    channel.write(buffer);
                }
            } catch (IOException writeFailure) {
                exception = writeFailure;
            }
        }

        @Override
        public void close() {
            free();
        }
    }
}
