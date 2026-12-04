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
 * Inline SVG charts. Colours come from CSS classes (light and dark), never from style attributes. In Arabic
 * the horizontal axis is mirrored. Each mark has a title element, shown as a tooltip.
 */
@Service
public class ChartService {
    private final Labels labels;

    public ChartService(Labels labels) {
        this.labels = labels;
    }

    private static final class Svg {
        private final StringBuilder out = new StringBuilder();
        private final int width;
        private final boolean rtl;

        Svg(int width, int height, boolean rtl, String title) {
            this.width = width;
            this.rtl = rtl;
            out.append("<svg class=\"chart").append(width > 640 ? " chart-wide" : "").append("\" direction=\"ltr\" viewBox=\"0 0 ").append(width).append(' ').append(height)
                    .append("\" role=\"img\" aria-label=\"").append(escape(title))
                    .append("\" xmlns=\"http://www.w3.org/2000/svg\">");
        }

        private double x(double x, double w) {
            return rtl ? width - x - w : x;
        }

        void rect(double x, double y, double w, double h, String css, String tooltip) {
            out.append(String.format(Locale.ROOT,
                    "<rect x=\"%.1f\" y=\"%.1f\" width=\"%.1f\" height=\"%.1f\" rx=\"%.1f\" class=\"%s\">",
                    x(x, w), y, w, h, Math.min(4, Math.min(w, h) / 2), css));
            if (tooltip != null) {
                out.append("<title>").append(escape(tooltip)).append("</title>");
            }
            out.append("</rect>");
        }

        void line(double x1, double x2, double y) {
            out.append(String.format(Locale.ROOT, "<line x1=\"%.1f\" x2=\"%.1f\" y1=\"%.1f\" y2=\"%.1f\" class=\"grid\"/>",
                    x(x1, 0), x(x2, 0), y, y));
        }

        /** anchor is given for left-to-right and flipped when mirrored. */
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

        String end() {
            return out.append("</svg>").toString();
        }

        private static String escape(String value) {
            return HtmlUtils.htmlEscape(value, "UTF-8");
        }
    }

    private static boolean rtl(Locale locale) {
        return locale.getLanguage().equals("ar");
    }

    public String revenue(Map<LocalDate, BigDecimal> data, Locale locale) {
        Svg svg = new Svg(960, 300, rtl(locale), labels.text(locale, "report.revenue"));
        double max = niceCeiling(data.values().stream().mapToDouble(BigDecimal::doubleValue).max().orElse(0));
        double left = 52;
        double bottom = 266;
        double height = 245;
        for (int i = 0; i <= 4; i++) {
            double y = bottom - height * i / 4;
            svg.line(left, 956, y);
            svg.text(left - 8, y + 4, "end",
                    BigDecimal.valueOf(max * i / 4).setScale(0, RoundingMode.HALF_UP).toPlainString());
        }
        List<LocalDate> days = new ArrayList<>(data.keySet());
        double step = (956 - left) / days.size();
        int every = Math.max(1, (int) Math.ceil(days.size() / 10.0));
        for (int i = 0; i < days.size(); i++) {
            LocalDate day = days.get(i);
            BigDecimal amount = data.get(day);
            double h = height * amount.doubleValue() / max;
            if (h > 0) {
                svg.rect(left + i * step + 1, bottom - h, Math.max(1, Math.min(24, step - 2)), h, "mark",
                        labels.date(locale, day, "d MMM") + ": " + labels.money(locale, amount));
            }
            if (i % every == 0) {
                svg.text(left + i * step + step / 2, 288, "middle", labels.date(locale, day, "d/M"));
            }
        }
        return svg.end();
    }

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
            if (o.bookedHours() > 0) {
                svg.rect(0, y + 22, Math.max(4, 500.0 * o.bookedHours() / o.availableHours()), 18, "mark",
                        name + ": " + labels.text(locale, "report.hoursOf", Integer.toString(o.bookedHours()),
                                Integer.toString(o.availableHours())));
            }
        }
        return svg.end();
    }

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
        LocalDate sunday = LocalDate.of(2026, 1, 4);
        for (int d = 0; d < 7; d++) {
            String day = labels.date(locale, sunday.plusDays(d), "EEEE");
            svg.text(left - 8, d * row + 19, "end", day);
            for (int h = 0; h < data[d].length; h++) {
                int value = data[d][h];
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
