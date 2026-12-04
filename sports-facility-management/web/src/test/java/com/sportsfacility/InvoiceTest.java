package com.sportsfacility;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.sportsfacility.domain.Customer;
import com.sportsfacility.domain.Reservation;
import com.sportsfacility.service.BookingRequest;
import com.sportsfacility.service.InvoiceService;

class InvoiceTest extends WebTestBase {
    @Autowired
    InvoiceService invoices;

    @Test
    void producesAnA4PageInBothLanguages() throws Exception {
        Customer c = newCustomer();
        Reservation r = bookings.book(c.getId(), new BookingRequest(2, TOMORROW, 18, 2, Map.of("racket", 2, "padel-balls", 1)));
        for (String language : new String[] {"ar", "en"}) {
            byte[] pdf = invoices.pdf(r, Locale.forLanguageTag(language), "http://localhost/admin/verify?token=x");
            Files.write(Path.of("target", "invoice-" + language + ".pdf"), pdf);
            try (PDDocument document = Loader.loadPDF(pdf)) {
                assertThat(document.getNumberOfPages()).isEqualTo(1);
                assertThat(document.getPage(0).getMediaBox().getWidth()).isEqualTo(PDRectangle.A4.getWidth());
                assertThat(document.getPage(0).getResources().getXObjectNames()).hasSize(1);
                var picture = new PDFRenderer(document).renderImage(0);
                assertThat(java.util.stream.IntStream.range(0, picture.getWidth())
                        .map(x -> picture.getRGB(x, picture.getHeight() / 5)).distinct().count()).isPositive();
            }
        }
    }

    /** The bundled font and Java2D give a letter another glyph when it joins its neighbour. */
    @Test
    void arabicLettersAreShaped() throws Exception {
        Font font;
        try (InputStream in = getClass().getResourceAsStream("/fonts/ReadexPro-Regular.ttf")) {
            font = Font.createFont(Font.TRUETYPE_FONT, in).deriveFont(40f);
        }
        assertThat(font.canDisplayUpTo("حجز ملعب كرة قدم ١٢٣ abc")).isEqualTo(-1);
        var context = new FontRenderContext(null, true, true);
        GlyphVector alone = shape(font, context, "ب");
        GlyphVector joined = shape(font, context, "ببب");
        assertThat(joined.getGlyphCodes(0, joined.getNumGlyphs(), null)).doesNotContain(alone.getGlyphCode(0));
        // Right to left: the first character is placed furthest to the right.
        assertThat(joined.getGlyphCharIndex(0)).isGreaterThan(joined.getGlyphCharIndex(joined.getNumGlyphs() - 1));
    }

    private static GlyphVector shape(Font font, FontRenderContext context, String text) {
        char[] chars = text.toCharArray();
        return font.layoutGlyphVector(context, chars, 0, chars.length, Font.LAYOUT_RIGHT_TO_LEFT);
    }
}
