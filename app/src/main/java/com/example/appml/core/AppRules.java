package com.example.appml.core;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URISyntaxException;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Rules shared by screens and local tests. */
public final class AppRules {
    private AppRules() {}

    public static boolean isPending(String status) {
        return status != null && "pendente".equalsIgnoreCase(status.trim());
    }

    public static String money(BigDecimal value) {
        return value == null ? "—" : "R$ " + value.setScale(2, java.math.RoundingMode.HALF_UP)
                .toPlainString().replace('.', ',');
    }

    public static boolean safeWebUrl(String value, boolean youtube) {
        if (value == null) return false;
        try {
            URI uri = new URI(value.trim());
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null ||
                    uri.getUserInfo() != null || (uri.getPort() != -1 && uri.getPort() != 443)) return false;
            host = host.toLowerCase(Locale.ROOT);
            return !youtube || host.equals("youtube.com") || host.equals("www.youtube.com") ||
                    host.equals("m.youtube.com") || host.equals("youtu.be");
        } catch (URISyntaxException e) {
            return false;
        }
    }

    /** Returns the queue index for a displayed row, or -1 when that row has no audio. */
    public static int queueIndex(List<Integer> displayedRows, int row) {
        return displayedRows.indexOf(row);
    }

    public static String periodLabel(String input, long nowMillis) {
        if (input == null) return "";
        String value = input.trim().replaceFirst("^Escala\\s*-\\s*", "");
        TimeZone zone = TimeZone.getTimeZone("America/Sao_Paulo");
        Date date = null;
        for (String pattern : new String[]{"yyyy-MM-dd", "dd/MM/yyyy"}) {
            SimpleDateFormat parser = new SimpleDateFormat(pattern, Locale.ROOT);
            parser.setLenient(false);
            parser.setTimeZone(zone);
            ParsePosition pos = new ParsePosition(0);
            Date candidate = parser.parse(value, pos);
            if (candidate != null && pos.getIndex() == value.length()) { date = candidate; break; }
        }
        if (date == null) return "";
        Calendar today = Calendar.getInstance(zone, Locale.ROOT);
        today.setTimeInMillis(nowMillis);
        midnight(today);
        Calendar monday = (Calendar) today.clone();
        int daysSinceMonday = (monday.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        monday.add(Calendar.DAY_OF_MONTH, -daysSinceMonday);
        Calendar nextMonday = (Calendar) monday.clone();
        nextMonday.add(Calendar.DAY_OF_MONTH, 7);
        Calendar end = (Calendar) nextMonday.clone();
        end.add(Calendar.DAY_OF_MONTH, 14);
        if (!date.before(monday.getTime()) && date.before(nextMonday.getTime()))
            return date.before(today.getTime()) ? "Escala recente" : "Próxima escala";
        if (!date.before(nextMonday.getTime()) && date.before(end.getTime())) return "Escala seguinte";
        return "";
    }

    public static boolean validIsoDate(String value) {
        if (value == null || !value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) return false;
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        format.setLenient(false);
        ParsePosition pos = new ParsePosition(0);
        return format.parse(value, pos) != null && pos.getIndex() == value.length();
    }

    private static void midnight(Calendar c) {
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
    }
}
