package com.sportsfacility.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

/**
 * Inline SVG charts. Colours come from CSS classes (light and dark), never from style attributes. In Arabic the
 * horizontal axis is mirrored. Marks can carry a title element, shown as a tooltip.
 */
@Service
public class ChartService {
    private final Labels labels;

    /**
     * Creates the service.
     *
     * @param labels translated texts and formats
     */
    public ChartService(Labels labels) {
        this.labels = labels;
    }

    /** Small builder of one SVG chart. Coordinates are given left to right and mirrored when needed. */
    private static final class Svg {
        private final StringBuilder out = new StringBuilder();
        private final int width;
        private final boolean rtl;

        /**
         * Opens the SVG element.
         *
         * @param width width of the view box
         * @param height height of the view box
         * @param rtl whether to mirror horizontally
         * @param title accessible label of the chart
         */
        Svg(int width, int height, boolean rtl, String title) {
            this.width = width;
            this.rtl = rtl;
            out.append("<svg class=\"chart").append(width > 640 ? " chart-wide" : "").append("\" direction=\"ltr\" viewBox=\"0 0 ").append(width).append(' ').append(height)
                    .append("\" role=\"img\" aria-label=\"").append(escape(title))
                    .append("\" xmlns=\"http://www.w3.org/2000/svg\">");
        }

        /**
         * Converts a left-to-right position to the drawn position.
         *
         * @param x left edge in left-to-right layout
         * @param w width of the mark
         * @return the left edge to draw
         */
        private double x(double x, double w) {
            // Mirroring keeps the width, so the new left edge is the reflected right edge.
            return rtl ? width - x - w : x;
        }

        /**
         * Adds a rectangle with slightly rounded corners.
         *
         * @param x left edge
         * @param y top edge
         * @param w width
         * @param h height
         * @param css CSS class
         * @param tooltip tooltip text, or {@code null} for none
         */
        void rect(double x, double y, double w, double h, String css, String tooltip) {
            out.append(String.format(Locale.ROOT,
                    "<rect x=\"%.1f\" y=\"%.1f\" width=\"%.1f\" height=\"%.1f\" rx=\"%.1f\" class=\"%s\">",
                    x(x, w), y, w, h, Math.min(4, Math.min(w, h) / 2), css));
            if (tooltip != null) {
                out.append("<title>").append(escape(tooltip)).append("</title>");
            }
            out.append("</rect>");
        }

        /**
         * Adds a horizontal grid line.
         *
         * @param x1 start position
         * @param x2 end position
         * @param y vertical position
         */
        void line(double x1, double x2, double y) {
            out.append(String.format(Locale.ROOT, "<line x1=\"%.1f\" x2=\"%.1f\" y1=\"%.1f\" y2=\"%.1f\" class=\"grid\"/>",
                    x(x1, 0), x(x2, 0), y, y));
        }

        /**
         * Adds a text. The anchor is given for left-to-right layout and flipped when mirrored.
         *
         * @param x anchor position
         * @param y baseline
         * @param anchor {@code start}, {@code middle} or {@code end}
         * @param value the text, escaped before writing
         */
        void text(double x, double y, String anchor, String value) {
            String a = anchor;
            if (rtl && anchor.equals("start")) {
                a = "end";
            } else if (rtl && anchor.equals("end")) {
                a = "start";
            }
            out.append(String.format(Locale.ROOT, "<text x=\"%.1f\" y=\"%.1f\" text-anchor=\"%s\">", x(x, 0), y, a))
                    .append(escape(value)).append("</text>");
        }

        /**
         * Closes the SVG element. Call once.
         *
         * @return the finished markup
         */
        String end() {
            return out.append("</svg>").toString();
        }

        /**
         * Escapes text for use in the markup, which pages insert unescaped.
         *
         * @param value the text
         * @return the HTML-escaped text
         */
        private static String escape(String value) {
            return HtmlUtils.htmlEscape(value, "UTF-8");
        }
    }

    /**
     * Tells whether a locale is drawn right to left.
     *
     * @param locale the locale
     * @return {@code true} for Arabic
     */
    private static boolean rtl(Locale locale) {
        return locale.getLanguage().equals("ar");
    }

    /**
     * Draws a bar chart of revenue per day with a labelled grid.
     *
     * @param data revenue per day, in display order; must not be empty
     * @param locale language and direction
     * @return the SVG markup
     */
    public String revenue(Map<LocalDate, BigDecimal> data, Locale locale) {
        Svg svg = new Svg(960, 300, rtl(locale), labels.text(locale, "report.revenue"));
        double max = niceCeiling(data.values().stream().mapToDouble(BigDecimal::doubleValue).max().orElse(0));
        double left = 52;
        double bottom = 266;
        double height = 245;
        // Five grid lines, from zero to the rounded-up maximum.
        for (int i = 0; i <= 4; i++) {
            double y = bottom - height * i / 4;
            svg.line(left, 956, y);
            svg.text(left - 8, y + 4, "end",
                    BigDecimal.valueOf(max * i / 4).setScale(0, RoundingMode.HALF_UP).toPlainString());
        }
        List<LocalDate> days = new ArrayList<>(data.keySet());
        double step = (956 - left) / days.size();
        // Label only every n-th day so that at most about ten dates appear on the axis.
        int every = Math.max(1, (int) Math.ceil(days.size() / 10.0));
        for (int i = 0; i < days.size(); i++) {
            LocalDate day = days.get(i);
            BigDecimal amount = data.get(day);
            double h = height * amount.doubleValue() / max;
            if (h > 0) {
                // Bars leave a small gap and are kept between 1 and 24 units wide. Days without revenue get no
                // bar.
                svg.rect(left + i * step + 1, bottom - h, Math.max(1, Math.min(24, step - 2)), h, "mark",
                        labels.date(locale, day, "d MMM") + ": " + labels.money(locale, amount));
            }
            if (i % every == 0) {
                svg.text(left + i * step + step / 2, 288, "middle", labels.date(locale, day, "d/M"));
            }
        }
        return svg.end();
    }

    /**
     * Draws one horizontal occupancy bar per pitch.
     *
     * @param data occupancy figures per pitch
     * @param locale language and direction
     * @return the SVG markup
     */
    public String occupancy(List<ReportService.Occupancy> data, Locale locale) {
        int row = 58;
        Svg svg = new Svg(500, data.size() * row + 8, rtl(locale), labels.text(locale, "report.occupancy"));
        for (int i = 0; i < data.size(); i++) {
            ReportService.Occupancy o = data.get(i);
            double y = i * row + 6;
            String name = labels.pitch(locale, o.pitch());
            svg.text(0, y + 14, "start", name);
            svg.text(500, y + 14, "end", o.percent() + "%");
            svg.rect(0, y + 22, 500, 18, "track", null);
            // A pitch with any booking gets a bar at least 4 units wide so that it stays visible.
            if (o.bookedHours() > 0) {
                svg.rect(0, y + 22, Math.max(4, 500.0 * o.bookedHours() / o.availableHours()), 18, "mark",
                        name + ": " + labels.text(locale, "report.hoursOf", Integer.toString(o.bookedHours()),
                                Integer.toString(o.availableHours())));
            }
        }
        return svg.end();
    }

    /**
     * Draws booked hours by day of week and hour of day.
     *
     * @param data counts indexed by day (Sunday first) and by hour after opening
     * @param locale language and direction
     * @return the SVG markup
     */
    public String heatmap(int[][] data, Locale locale) {
        int left = 70;
        double cell = (500.0 - left) / ReportService.OPEN_HOURS;
        int row = 30;
        Svg svg = new Svg(500, 7 * row + 26, rtl(locale), labels.text(locale, "report.heatmap"));
        int max = 0;
        for (int[] day : data) {
            for (int value : day) {
                max = Math.max(max, value);
            }
        }
        // Any known Sunday works; it is only used to obtain the translated day names.
        LocalDate sunday = LocalDate.of(2026, 1, 4);
        for (int d = 0; d < 7; d++) {
            String day = labels.date(locale, sunday.plusDays(d), "EEEE");
            svg.text(left - 8, d * row + 19, "end", day);
            for (int h = 0; h < data[d].length; h++) {
                int value = data[d][h];
                // Level 0 means empty; other values are scaled to levels 1 to 5 relative to the busiest cell.
                int level = value == 0 ? 0 : (int) Math.ceil(5.0 * value / max);
                svg.rect(left + h * cell + 1, d * row + 1, cell - 2, row - 2, "heat" + level,
                        day + " " + Labels.hour(h + BookingService.OPENING_HOUR) + ": "
                                + labels.text(locale, "report.bookedHours", Integer.toString(value)));
            }
        }
        for (int h = 0; h < ReportService.OPEN_HOURS; h += 2) {
            svg.text(left + h * cell + cell / 2, 7 * row + 18, "middle",
                    Integer.toString(h + BookingService.OPENING_HOUR));
        }
        return svg.end();
    }

    /**
     * Rounds a maximum up to a convenient axis limit: 1, 2, 4, 5, 8 or 10 times a power of ten.
     *
     * @param value the largest data value
     * @return the axis limit, 100 if the value is not positive
     */
    static double niceCeiling(double value) {
        if (value <= 0) {
            return 100;
        }
        double magnitude = Math.pow(10, Math.floor(Math.log10(value)));
        for (double factor : new double[] {1, 2, 4, 5, 8, 10}) {
            if (factor * magnitude >= value) {
                return factor * magnitude;
            }
        }
        return 10 * magnitude;
    }
}
