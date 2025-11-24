package com.example.demo.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

public class SplunkHECLogbackAppender extends AppenderBase<ILoggingEvent> {

    private String url;
    private String token;
    private String index;
    private String source;
    private String sourcetype;

    private final ObjectMapper mapper = new ObjectMapper();

    public void setUrl(String url) { this.url = url; }
    public void setToken(String token) { this.token = token; }
    public void setIndex(String index) { this.index = index; }
    public void setSource(String source) { this.source = source; }
    public void setSourcetype(String sourcetype) { this.sourcetype = sourcetype; }

    @Override
    protected void append(ILoggingEvent event) {
        if (url == null || token == null) {
            return; // not configured
        }

        try {
            URL endpoint = new URL(url.endsWith("/services/collector/event") ? url : url + "/services/collector/event");
            HttpURLConnection conn = (HttpURLConnection) endpoint.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Authorization", "Splunk " + token);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");

            Map<String, Object> payload = new HashMap<>();
            payload.put("time", Instant.ofEpochMilli(event.getTimeStamp()).getEpochSecond());
            if (index != null && !index.isEmpty()) payload.put("index", index);
            if (source != null) payload.put("source", source);
            if (sourcetype != null) payload.put("sourcetype", sourcetype);

            Map<String, Object> ev = new HashMap<>();
            ev.put("logger", event.getLoggerName());
            ev.put("level", event.getLevel().toString());
            ev.put("thread", event.getThreadName());
            ev.put("message", event.getFormattedMessage());
            if (event.getThrowableProxy() != null) {
                ev.put("thrown", event.getThrowableProxy().getMessage());
            }
            // include MDC properties if any
            if (event.getMDCPropertyMap() != null && !event.getMDCPropertyMap().isEmpty()) {
                ev.put("mdc", event.getMDCPropertyMap());
            }

            payload.put("event", ev);

            byte[] body = mapper.writeValueAsBytes(payload);
            conn.setFixedLengthStreamingMode(body.length);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body);
            }
            int code = conn.getResponseCode();
            // optionally handle non-200 codes
            conn.disconnect();
        } catch (Exception e) {
            // don't let logging failures crash the app
            addError("Failed to send log to Splunk HEC", e);
        }
    }
}

