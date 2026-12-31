package dev.delesk1jx.neoshot;

import javax.imageio.ImageIO;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** Windows/Linux clipboard implementation using the AWT system clipboard. */
final class AwtClipboard {
    private static final int MAX_ATTEMPTS = 5;

    private AwtClipboard() {
    }

    static void copyArgb(int[] pixels, int width, int height) throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            throw new IOException("The AWT clipboard is not available in a headless environment");
        }
        BufferedImage image = NeoshotClipboard.createImage(pixels, width, height);
        ImageTransferable contents = new ImageTransferable(image);
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        IllegalStateException lastBusy = null;
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            try {
                clipboard.setContents(contents, null);
                return;
            } catch (IllegalStateException busy) {
                lastBusy = busy;
                try {
                    Thread.sleep(50L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Interrupted while waiting for the clipboard", interrupted);
                }
            }
        }
        throw new IOException("The system clipboard is busy", lastBusy);
    }

    private static final class ImageTransferable implements Transferable {
        private static final DataFlavor PNG_FLAVOR = createPngFlavor();

        private final Image image;

        private ImageTransferable(BufferedImage image) {
            this.image = image;
        }

        private static DataFlavor createPngFlavor() {
            try {
                return new DataFlavor("image/png; class=java.io.InputStream");
            } catch (ClassNotFoundException exception) {
                throw new ExceptionInInitializerError(exception);
            }
        }

        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return new DataFlavor[]{DataFlavor.imageFlavor, PNG_FLAVOR};
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            return DataFlavor.imageFlavor.equals(flavor) || PNG_FLAVOR.equals(flavor);
        }

        @Override
        public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException, IOException {
            if (DataFlavor.imageFlavor.equals(flavor)) {
                return image;
            }
            if (PNG_FLAVOR.equals(flavor)) {
                BufferedImage buffered = (BufferedImage) image;
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                if (!ImageIO.write(buffered, "png", output)) {
                    throw new IOException("No PNG encoder is available");
                }
                return new ByteArrayInputStream(output.toByteArray());
            }
            throw new UnsupportedFlavorException(flavor);
        }
    }
}
