package com.dailyriel.common.converter;

import ch.qos.logback.classic.pattern.ClassicConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import java.util.regex.Pattern;

public class LogMaskConverter extends ClassicConverter {
    private static final Pattern SECRET = Pattern.compile(
            "(?i)([\"']?(?:password|client_secret|secret|(?:access_|refresh_)?token)[\"']?\\s*[:=]\\s*)(?:\"(?:\\\\.|[^\"\\\\])*\"|'[^']*'|[^\\s&,}]+)");

    @Override
    public String convert(ILoggingEvent event) {
        return SECRET.matcher(event.getFormattedMessage()).replaceAll("$1[redacted]");
    }
}
