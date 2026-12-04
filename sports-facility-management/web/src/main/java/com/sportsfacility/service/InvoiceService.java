package com.sportsfacility.service;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.text.AttributedString;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.springframework.stereotype.Service;

import com.sportsfacility.domain.Equipment;
import com.sportsfacility.domain.Reservation;

/**
 * Draws the invoice with Java2D, whose text engine shapes Arabic and applies the bidirectional algorithm, and places
 * the resulting picture on an A4 PDF page.
 */
@Service
public class InvoiceService {
    static final int WIDTH = 1240;
    static final int HEIGHT = 1754;
    private static final int MARGIN = 90;
    private static final Color INK = new Color(0x23201c);
    private static final Color MUTED = new Color(0x6b5f50);
    private static final Color ACCENT = new Color(0xb4430f);
    private static final Color LINE = new Color(0xeadfce);
    private static final Color SOFT = new Color(0xf4ead9);

    private final Labels labels;
    private final Font regular = load("/fonts/ReadexPro-Regular.ttf");
    private final Font bold = load("/fonts/ReadexPro-Bold.ttf");

    /**
     * Creates the service; the bundled fonts are loaded for each instance.
     *
     * @param labels translated texts and formats
     * @throws IllegalStateException if a font is missing or invalid
     */
    public InvoiceService(Labels labels) {
        this.labels = labels;
    }

    /**
     * Loads a TrueType font from the class path.
     *
     * @param resource resource path
     * @return the font
     * @throws IllegalStateException if the font is missing or invalid
     * @throws UncheckedIOException if it cannot be read
     */
    private static Font load(String resource) {
        try (InputStream in = InvoiceService.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("Missing font " + resource);
            }
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (FontFormatException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Creates the invoice as a one-page A4 PDF.
     *
     * @param reservation the reservation
     * @param locale language of the invoice
     * @param verificationText text encoded in the QR code
     * @return the PDF bytes
     * @throws UncheckedIOException if the document cannot be produced
     */
    public byte[] pdf(Reservation reservation, Locale locale, String verificationText) {
        BufferedImage picture = render(reservation, locale, verificationText);
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            document.getDocumentInformation().setTitle("Invoice " + reservation.getReservationId());
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                // The whole invoice is one losslessly compressed picture stretched over the page, so it holds no
                // selectable text.
                content.drawImage(LosslessFactory.createFromImage(document, picture), 0, 0,
                        PDRectangle.A4.getWidth(), PDRectangle.A4.getHeight());
            }
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Draws the invoice picture: heading, booking details, price table, total and verification QR code, plus a
     * notice if the reservation is cancelled.
     *
     * @param r the reservation
     * @param locale language and reading direction
     * @param verificationText text encoded in the QR code
     * @return the picture, {@value #WIDTH} by {@value #HEIGHT} pixels
     */
    public BufferedImage render(Reservation r, Locale locale, String verificationText) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setColor(new Color(0xfffdf8));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            Page page = new Page(g, locale.getLanguage().equals("ar"));

            g.setColor(ACCENT);
            g.fillRect(0, 0, WIDTH, 22);
            page.start(labels.text(locale, "app.name"), 0, 130, 34, true, ACCENT);
            page.start(labels.text(locale, "invoice.title"), 0, 215, 56, true, INK);
            page.end(labels.text(locale, "invoice.number", Integer.toString(r.getReservationId())), 0, 130, 30,
                    true, INK);
            page.end(labels.date(locale, r.getCreatedAt().atZone(ZoneId.of("Asia/Riyadh")).toLocalDate(),
                    "d MMMM yyyy"), 0, 180, 26, false, MUTED);
            page.rule(260);

            int y = 330;
            // Label key and value of each detail row.
            String[][] details = {
                    {"invoice.customer", r.getReservationCustomer().getName()},
                    {"field.email", r.getReservationCustomer().getEmail()},
                    {"field.pitch", labels.pitch(locale, r.getReservedPitch())},
                    {"field.date", labels.longDate(locale, r.getDate())},
                    {"field.time", Labels.range(r.getStartHour(), r.getEndHour())},
                    {"field.status", labels.text(locale, "status." + r.getStatus())}};
            for (String[] row : details) {
                page.start(labels.text(locale, row[0]), 0, y, 28, false, MUTED);
                // Time ranges and e-mail addresses must read left to right even on the Arabic invoice.
                boolean leftToRight = row[0].equals("field.time") || row[0].equals("field.email");
                page.cell(row[1], 300, y, 28, true, INK, false, leftToRight, WIDTH - 2 * MARGIN - 300);
                y += 62;
            }

            y += 40;
            page.band(y - 45, 66, SOFT);
            // Column offsets from the reading start: item, rate, quantity, hours. The amount is aligned to the
            // end.
            int[] columns = {20, 520, 690, 840};
            page.start(labels.text(locale, "invoice.item"), columns[0], y, 25, true, INK);
            page.start(labels.text(locale, "invoice.rate"), columns[1], y, 25, true, INK);
            page.start(labels.text(locale, "invoice.quantity"), columns[2], y, 25, true, INK);
            page.start(labels.text(locale, "invoice.hours"), columns[3], y, 25, true, INK);
            page.end(labels.text(locale, "invoice.amount"), 20, y, 25, true, INK);
            List<String[]> lines = new ArrayList<>();
            lines.add(new String[] {labels.pitch(locale, r.getReservedPitch()),
                    labels.money(locale, r.getReservedPitch().getHourlyRate()), "1",
                    Integer.toString(r.getTime()), labels.money(locale, r.getPitchFee())});
            for (Equipment e : r.getEquipment()) {
                lines.add(new String[] {labels.equipment(locale, e.getType()),
                        labels.money(locale, e.getHourlyRate()), Integer.toString(e.getQuantity()),
                        Integer.toString(e.getRentHours()), labels.money(locale, e.calculateFee())});
            }
            y += 75;
            for (String[] line : lines) {
                for (int i = 0; i < 4; i++) {
                    page.start(line[i], columns[i], y, 26, false, INK);
                }
                page.end(line[4], 20, y, 26, false, INK);
                page.rule(y + 28);
                y += 76;
            }

            y += 20;
            page.band(y - 50, 82, ACCENT);
            page.start(labels.text(locale, "field.total"), 30, y + 5, 34, true, Color.WHITE);
            page.end(labels.money(locale, r.calculateFee()), 30, y + 5, 36, true, Color.WHITE);

            // The QR block is anchored to the bottom of the page, independent of the number of table rows.
            int qr = 330;
            int qrTop = HEIGHT - 470;
            g.drawImage(QrCodes.image(verificationText, qr), (WIDTH - qr) / 2, qrTop, null);
            page.center(labels.text(locale, "invoice.scan"), qrTop + qr + 45, 24, MUTED);
            if (!r.isConfirmed()) {
                page.center(labels.text(locale, "status.CANCELLED"), qrTop - 40, 48, new Color(0xa4161a));
            }
        } finally {
            g.dispose();
        }
        return image;
    }

    /** Positions text from the reading start or end of the line, whichever side that is. */
    private final class Page {
        private final Graphics2D g;
        private final boolean rtl;

        /**
         * Wraps a drawing surface.
         *
         * @param g the graphics to draw on
         * @param rtl whether the page reads right to left
         */
        Page(Graphics2D g, boolean rtl) {
            this.g = g;
            this.rtl = rtl;
        }

        /**
         * Draws a text measured from the reading start of the line.
         *
         * @param text the text
         * @param offset distance from the start margin
         * @param y baseline
         * @param size preferred font size
         * @param strong whether to use the bold font
         * @param color text colour
         */
        void start(String text, int offset, int y, int size, boolean strong, Color color) {
            cell(text, offset, y, size, strong, color, false, false, WIDTH - 2 * MARGIN - offset);
        }

        /**
         * Draws a text measured from the reading end of the line.
         *
         * @param text the text
         * @param offset distance from the end margin
         * @param y baseline
         * @param size preferred font size
         * @param strong whether to use the bold font
         * @param color text colour
         */
        void end(String text, int offset, int y, int size, boolean strong, Color color) {
            cell(text, offset, y, size, strong, color, true, false, WIDTH - 2 * MARGIN - offset);
        }

        /**
         * Draws a text, shrinking the font in steps of 2 (not below 12) while it is wider than allowed.
         *
         * @param text the text
         * @param offset distance from the chosen margin
         * @param y baseline
         * @param size preferred font size
         * @param strong whether to use the bold font
         * @param color text colour
         * @param fromEnd measure from the reading end instead of the start
         * @param forceLeftToRight lay the characters out left to right regardless of page direction
         * @param maxWidth available width
         */
        void cell(String text, int offset, int y, int size, boolean strong, Color color, boolean fromEnd,
                boolean forceLeftToRight, int maxWidth) {
            TextLayout layout = layout(text, size, strong, forceLeftToRight, g.getFontRenderContext());
            for (int smaller = size - 2; layout.getAdvance() > maxWidth && smaller >= 12; smaller -= 2) {
                layout = layout(text, smaller, strong, forceLeftToRight, g.getFontRenderContext());
            }
            // "Start" is the right side on a right-to-left page, "end" is the right side on a left-to-right page.
            boolean anchorRight = rtl != fromEnd;
            float x = anchorRight ? WIDTH - MARGIN - offset - layout.getAdvance() : MARGIN + offset;
            g.setColor(color);
            layout.draw(g, x, y);
        }

        /**
         * Draws a regular text centred on the page.
         *
         * @param text the text
         * @param y baseline
         * @param size font size
         * @param color text colour
         */
        void center(String text, int y, int size, Color color) {
            TextLayout layout = layout(text, size, false, false, g.getFontRenderContext());
            g.setColor(color);
            layout.draw(g, (WIDTH - layout.getAdvance()) / 2, y);
        }

        /**
         * Shapes a text with the bundled font, a fallback font for missing characters and the required run
         * direction.
         *
         * @param text the text; an empty text is replaced by a space
         * @param size font size
         * @param strong whether to use the bold font
         * @param forceLeftToRight whether to override a right-to-left page
         * @param context font rendering context
         * @return the layout
         */
        private TextLayout layout(String text, int size, boolean strong, boolean forceLeftToRight,
                FontRenderContext context) {
            String value = text.isEmpty() ? " " : text;
            Font font = (strong ? bold : regular).deriveFont((float) size);
            Font fallback = new Font(Font.SANS_SERIF, strong ? Font.BOLD : Font.PLAIN, size);
            AttributedString styled = new AttributedString(value);
            styled.addAttribute(TextAttribute.FONT, font);
            // Characters the bundled font lacks fall back to a system font.
            for (int i = 0; i < value.length();) {
                int codePoint = value.codePointAt(i);
                int next = i + Character.charCount(codePoint);
                if (!font.canDisplay(codePoint)) {
                    styled.addAttribute(TextAttribute.FONT, fallback, i, next);
                }
                i = next;
            }
            styled.addAttribute(TextAttribute.RUN_DIRECTION, rtl && !forceLeftToRight
                    ? TextAttribute.RUN_DIRECTION_RTL : TextAttribute.RUN_DIRECTION_LTR);
            return new TextLayout(styled.getIterator(), context);
        }

        /**
         * Draws a horizontal separator between the margins.
         *
         * @param y top of the line
         */
        void rule(int y) {
            g.setColor(LINE);
            g.fillRect(MARGIN, y, WIDTH - 2 * MARGIN, 3);
        }

        /**
         * Fills a rounded rectangle between the margins.
         *
         * @param y top edge
         * @param height height
         * @param color fill colour
         */
        void band(int y, int height, Color color) {
            g.setColor(color);
            g.fillRoundRect(MARGIN, y, WIDTH - 2 * MARGIN, height, 24, 24);
        }
    }
}
