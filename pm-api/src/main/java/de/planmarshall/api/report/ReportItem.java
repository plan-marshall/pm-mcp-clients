/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.report;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.EpicTerminalReason;
import de.planmarshall.api.control.PlanOutcome;
import de.planmarshall.api.display.Display;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;

/**
 * Immutable report item notifying the operator of an event (UC-PLN-6).
 *
 * @param id            unique identifier (e.g. {@code "rep-0142"})
 * @param from          origin component
 * @param kind          report kind from closed enumeration
 * @param subject       subject line (uncatalogued or template rendered)
 * @param subjectParams parameter map for catalogue text substitution
 * @param body          optional body text
 * @param createdAt     when the underlying event happened
 * @param sentAt        when made available to the client
 * @param readAt        when marked read
 * @param readChannel   channel that marked read ({@code "web"} or {@code "cli"})
 * @param readDevice    device label or id that marked read
 * @param detail        the local-API path of the view the report opens, or {@code null} where there
 *                      is none
 */
public record ReportItem(
        String id,
        ReportFrom from,
        ReportKind kind,
        String subject,
        Map<String, Object> subjectParams,
        @Nullable String body,
        Instant createdAt,
        @Nullable Instant sentAt,
        @Nullable Instant readAt,
        @Nullable String readChannel,
        @Nullable String readDevice,
        @Nullable String detail,
        @Nullable String rawCreated,
        @Nullable String rawSent
) {
    public ReportItem(
            String id,
            ReportFrom from,
            ReportKind kind,
            String subject,
            Map<String, Object> subjectParams,
            @Nullable String body,
            Instant createdAt,
            @Nullable Instant sentAt,
            @Nullable Instant readAt,
            @Nullable String readChannel,
            @Nullable String readDevice,
            @Nullable String detail
    ) {
        this(id, from, kind, subject, subjectParams, body, createdAt, sentAt, readAt, readChannel, readDevice, detail, null, null);
    }
    private static final String FIELD_ID = "id";
    private static final String FIELD_FROM = "from";
    private static final String FIELD_KIND = "kind";
    private static final String FIELD_SUBJECT = "subject";
    private static final String FIELD_SUBJECT_PARAMS = "subject_params";
    private static final String FIELD_BODY = "body";
    private static final String FIELD_CREATED_AT = "created_at";
    private static final String FIELD_SENT_AT = "sent_at";
    private static final String FIELD_READ_AT = "read_at";
    private static final String FIELD_READ_CHANNEL = "read_channel";
    private static final String FIELD_READ_DEVICE = "read_device";
    private static final String FIELD_DETAIL = "detail";
    private static final String PARAM_LOCALE = "locale";
    private static final String PARAM_CLOCK = "clock";

    public ReportItem {
        Objects.requireNonNull(id, FIELD_ID);
        Objects.requireNonNull(from, FIELD_FROM);
        Objects.requireNonNull(kind, FIELD_KIND);
        Objects.requireNonNull(subject, FIELD_SUBJECT);
        subjectParams = subjectParams != null ? Collections.unmodifiableMap(new LinkedHashMap<>(subjectParams)) : Map.of();
        Objects.requireNonNull(createdAt, "createdAt");
    }

    /**
     * True if this report has been marked read.
     *
     * @return boolean
     */
    public boolean isRead() {
        return readAt != null;
    }

    /**
     * True if sentAt was significantly delayed (> 60 seconds) compared to createdAt.
     *
     * @return boolean
     */
    public boolean isSentLater() {
        if (rawSent != null && rawCreated != null && !rawSent.equals(rawCreated)) {
            return true;
        }
        return sentAt != null && sentAt.isAfter(createdAt.plusSeconds(60));
    }

    /**
     * Display-formatted creation time string (e.g. {@code "today 11:20"}).
     *
     * @return formatted string
     */
    public String created() {
        return rawCreated != null ? rawCreated : formatTime(createdAt);
    }

    /**
     * Display-formatted creation time in the interface language, through the catalogue's time
     * words and the given clock ({@code today 11:20}, {@code yesterday 18:40}, {@code 3 d ago}).
     *
     * @param locale the interface locale
     * @param clock  the clock "now" means
     * @return formatted creation time
     */
    public String localizedCreated(String locale, Clock clock) {
        Objects.requireNonNull(locale, PARAM_LOCALE);
        Objects.requireNonNull(clock, PARAM_CLOCK);
        return rawCreated != null ? rawCreated : localizedFormatTime(locale, createdAt, clock);
    }

    /**
     * Display-formatted sent time for the operator's clock, through the shared event time display;
     * falls back to the creation time when no sent time was recorded.
     *
     * @param locale the interface locale
     * @param clock  the clock "now" means
     * @return formatted sent time
     */
    public String localizedSent(String locale, Clock clock) {
        Objects.requireNonNull(locale, PARAM_LOCALE);
        Objects.requireNonNull(clock, PARAM_CLOCK);
        if (rawSent != null) {
            return rawSent;
        }
        return sentAt != null ? Display.eventTime(sentAt.toString(), clock) : localizedCreated(locale, clock);
    }

    /**
     * The report's subject in the interface language, rendered from its kind's catalogue template
     * ({@code report.subject.<kind>}) and its parameters; the runtime's own wire subject is only
     * the fallback when the parameters cannot fill the template.
     *
     * @param locale the interface locale
     * @return the localized subject
     */
    public String localizedSubject(String locale) {
        Objects.requireNonNull(locale, PARAM_LOCALE);
        var key = "report.subject." + kind.value().replace('.', '_');
        if (!MessageCatalogue.hasKey(locale, key)) {
            return subject;
        }
        var params = new LinkedHashMap<String, Object>(subjectParams);
        defaultDevice(params);
        localizeCleanupCounts(locale, params);
        localizeOutcome(locale, params);
        localizeChannel(locale, params);
        return MessageCatalogue.formatIfComplete(locale, key, params)
                .filter(rendered -> rendered.indexOf('{') < 0)
                .orElse(subject);
    }

    /**
     * A decision closed elsewhere without a device takes the choice of the text that writes none
     * ({@code {device, select, none {} ...}}), so no empty brackets stand in the subject.
     */
    private void defaultDevice(Map<String, Object> params) {
        if (kind != ReportKind.DECISION_CLOSED_ELSEWHERE) {
            return;
        }
        var device = params.get("device");
        if (device == null || (device instanceof String text && text.isBlank())) {
            params.put("device", "none");
        }
    }

    /** Writes what a cleanup can delete from the counts the report carries. */
    private void localizeCleanupCounts(String locale, Map<String, Object> params) {
        if (kind != ReportKind.SYSTEM_CLEANUP_DUE || params.containsKey("what")) {
            return;
        }
        var counts = new LinkedHashMap<String, Object>();
        for (var name : countNames(MessageCatalogue.get(locale, CLEANUP_WHAT))) {
            counts.put(name, params.get(name) instanceof Number count ? count : 0);
        }
        // A count of none is left out; the separator of the one that then leads goes with it.
        var what = LEADING_SEPARATOR.matcher(
                MessageCatalogue.format(locale, CLEANUP_WHAT, counts)).replaceFirst("");
        if (!what.isEmpty()) {
            params.put("what", what);
        }
    }

    /**
     * @param template a catalogue text as the pack holds it, its plurals unevaluated
     * @return the names of the counts the text writes, in its order
     */
    static List<String> countNames(String template) {
        return PLURAL.matcher(template).results().map(count -> count.group(1)).toList();
    }

    private void localizeOutcome(String locale, Map<String, Object> params) {
        if (kind == ReportKind.PLAN_ENDED) {
            localizeBranched(locale, params, "outcome", "overview.ended.outcome", OUTCOME_SPOKEN);
        } else if (kind == ReportKind.EPIC_ENDED) {
            localizeBranched(locale, params, "end", "overview.ended.epic_end", END_SPOKEN);
        }
    }

    private static void localizeBranched(String locale, Map<String, Object> params, String param,
                                         String key, Map<String, String> spokenTokens) {
        if (!(params.get(param) instanceof String raw)) {
            return;
        }
        for (var entry : spokenTokens.entrySet()) {
            var phrase = entry.getKey();
            if (raw.equals(phrase) || raw.startsWith(phrase + " ")) {
                var word = MessageCatalogue.format(locale, key, Map.of(param, entry.getValue()));
                params.put(param, word + raw.substring(phrase.length()));
                return;
            }
        }
    }

    private static void localizeChannel(String locale, Map<String, Object> params) {
        if (!(params.get("channel") instanceof String channel) || channel.isBlank()) {
            return;
        }
        var key = "decision.channel." + channel;
        if (MessageCatalogue.hasKey(locale, key)) {
            params.put("channel", MessageCatalogue.format(locale, key, Map.of()));
        }
    }

    private static String localizedFormatTime(String locale, Instant instant, Clock clock) {
        var zone = clock.getZone();
        var day = LocalDate.ofInstant(instant, zone);
        var today = LocalDate.now(clock);
        if (ChronoUnit.DAYS.between(day, today) <= 1) {
            return Display.time(locale, instant, Display.TimeStyle.SHORT, clock);
        }
        return Display.time(locale, instant, clock);
    }

    /** The text of what a cleanup can delete; the counts it takes are read from it. */
    private static final String CLEANUP_WHAT = "system.cleanup.summary.what";

    /** A count a text writes: <code>{name, plural,</code>. */
    private static final Pattern PLURAL = Pattern.compile("\\{\\s*(\\w+)\\s*,\\s*plural\\s*,");

    /** The separator and the space a left-out count leaves before the one that then leads. */
    private static final Pattern LEADING_SEPARATOR = Pattern.compile("^[\\s\u00b7]+");

    /** The spoken outcome phrases of the wire and the catalogue branch each selects. */
    private static final Map<String, String> OUTCOME_SPOKEN = outcomeSpoken();

    /** The spoken end phrases of the wire and the catalogue branch each selects. */
    private static final Map<String, String> END_SPOKEN = epicEndSpoken();

    private static Map<String, String> outcomeSpoken() {
        var tokenByPhrase = new LinkedHashMap<String, String>();
        // The runtime still reports this legacy phrase for an ended plan.
        tokenByPhrase.put("completed", "completed");
        for (var outcome : PlanOutcome.values()) {
            tokenByPhrase.put(outcome.value().replace('_', ' '), outcome.value());
        }
        return spokenTokens(tokenByPhrase);
    }

    private static Map<String, String> epicEndSpoken() {
        var tokenByPhrase = new LinkedHashMap<String, String>();
        for (var reason : EpicTerminalReason.values()) {
            tokenByPhrase.put(reason.value().replace('_', ' '), reason.value());
        }
        // The wire names an integrity-lock abort; no catalogue branch of its own.
        tokenByPhrase.put("aborted", "other");
        return spokenTokens(tokenByPhrase);
    }

    private static Map<String, String> spokenTokens(Map<String, String> tokenByPhrase) {
        // longest phrases first, so "no change" wins over a shorter prefix of another phrase
        var sorted = new LinkedHashMap<String, String>();
        tokenByPhrase.keySet().stream().sorted((left, right) -> Integer.compare(right.length(), left.length()))
                .forEach(phrase -> sorted.put(phrase, tokenByPhrase.get(phrase)));
        return Collections.unmodifiableMap(sorted);
    }

    /**
     * Display-formatted sent time string.
     *
     * @return formatted string
     */
    public String sent() {
        if (rawSent != null) return rawSent;
        return sentAt != null ? formatTime(sentAt) : created();
    }

    public static String formatTime(Instant instant) {
        var zone = ZoneId.systemDefault();
        var localDate = instant.atZone(zone).toLocalDate();
        var today = LocalDate.now(zone);
        var timeStr = DateTimeFormatter.ofPattern("HH:mm").withZone(zone).format(instant);
        if (localDate.equals(today)) {
            return "today " + timeStr;
        } else if (localDate.equals(today.minusDays(1))) {
            return "yesterday " + timeStr;
        } else {
            long days = ChronoUnit.DAYS.between(localDate, today);
            return days + " d ago";
        }
    }

    /**
     * Converts to JSON tree map.
     *
     * @return map
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_ID, id);
        map.put(FIELD_FROM, from.toMap());
        map.put(FIELD_KIND, kind.value());
        map.put(FIELD_SUBJECT, subject);
        if (!subjectParams.isEmpty()) {
            map.put(FIELD_SUBJECT_PARAMS, subjectParams);
        }
        if (body != null) map.put(FIELD_BODY, body);
        // a time the runtime wrote as display text stays that text: no instant is invented for it
        map.put(FIELD_CREATED_AT, rawCreated != null ? rawCreated : createdAt.toString());
        if (sentAt != null) {
            map.put(FIELD_SENT_AT, sentAt.toString());
        } else if (rawSent != null) {
            map.put(FIELD_SENT_AT, rawSent);
        }
        if (readAt != null) map.put(FIELD_READ_AT, readAt.toString());
        if (readChannel != null) map.put(FIELD_READ_CHANNEL, readChannel);
        if (readDevice != null) map.put(FIELD_READ_DEVICE, readDevice);
        if (detail != null) map.put(FIELD_DETAIL, detail);
        return map;
    }

    /**
     * Serializes to JSON string.
     *
     * @return JSON string
     */
    public String toJson() {
        return JsonTree.write(toMap());
    }

    /**
     * Parses a report item from map.
     *
     * @param map tree map
     * @return parsed ReportItem
     * @throws IOException on parse failure
     */
    public static ReportItem fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var id = JsonTree.string(map, FIELD_ID);
        if (id == null) throw new JsonFormatException("Missing id in ReportItem");

        var kindStr = JsonTree.string(map, FIELD_KIND);
        if (kindStr == null) {
            kindStr = "plan.ended";
        }
        var kind = ReportKind.fromValue(kindStr);
        var from = parseFrom(map.get(FIELD_FROM), kindStr);

        var subject = JsonTree.string(map, FIELD_SUBJECT);
        if (subject == null) subject = "";

        var subjectParams = parseSubjectParams(map);

        var body = JsonTree.string(map, FIELD_BODY);
        if (body == null) {
            body = JsonTree.string(map, "summary");
        }

        var created = parseCreatedAt(map);
        var sent = parseSentAt(map);
        var readAt = parseReadAt(map);

        // the canonical constructor refuses a null creation time; the parser always yields one
        var createdAt = Objects.requireNonNull(created.instant(), "createdAt");

        var readChannel = JsonTree.string(map, FIELD_READ_CHANNEL);
        var readDevice = JsonTree.string(map, FIELD_READ_DEVICE);
        var detail = JsonTree.string(map, FIELD_DETAIL);

        return new ReportItem(id, from, kind, subject, subjectParams, body, createdAt, sent.instant(), readAt, readChannel, readDevice, detail, created.raw(), sent.raw());
    }

    /**
     * Reads the sender of a report item.
     *
     * @param fromObj the {@code from} member, or {@code null} when it is absent
     * @param kindStr the kind of the item
     * @return the parsed sender
     */
    private static ReportFrom parseFrom(@Nullable Object fromObj, String kindStr) throws IOException {
        if (fromObj == null) {
            return new ReportFrom("", null, null);
        }
        if (fromObj instanceof String path) {
            var parts = path.split("[>›]");
            var proj = parts[0].trim();
            String epic = null;
            String plan = null;
            if (parts.length >= 3) {
                epic = parts[1].trim();
                plan = parts[2].trim();
            } else if (parts.length == 2) {
                var second = parts[1].trim();
                if (kindStr.startsWith("plan")) {
                    plan = second;
                } else {
                    epic = second;
                }
            }
            return new ReportFrom(proj, epic, plan);
        }
        var fromMap = JsonTree.asObject(fromObj);
        if (fromMap == null) {
            throw new JsonFormatException("Expected JSON object or string for from in ReportItem");
        }
        return ReportFrom.fromMap(fromMap);
    }

    private static Map<String, Object> parseSubjectParams(Map<String, Object> map) {
        var paramsObj = map.get(FIELD_SUBJECT_PARAMS);
        if (paramsObj instanceof Map<?, ?> pm) {
            var m = new LinkedHashMap<String, Object>();
            for (var entry : pm.entrySet()) {
                m.put(String.valueOf(entry.getKey()), entry.getValue());
            }
            return m;
        }
        return Map.of();
    }

    private record TimeParseResult(@Nullable Instant instant, @Nullable String raw) {
    }

    // a time that is no ISO instant is kept as its display text (raw); Instant.parse refuses every such text
    private static TimeParseResult parseCreatedAt(Map<String, Object> map) {
        var createdAtStr = JsonTree.string(map, FIELD_CREATED_AT);
        String rawCreated = null;
        if (createdAtStr == null) {
            createdAtStr = JsonTree.string(map, "created");
        }
        Instant createdAt;
        if (createdAtStr != null) {
            try {
                createdAt = Instant.parse(createdAtStr);
            } catch (DateTimeParseException _) {
                rawCreated = createdAtStr;
                createdAt = Instant.now();
            }
        } else {
            createdAt = Instant.now();
        }
        return new TimeParseResult(createdAt, rawCreated);
    }

    private static TimeParseResult parseSentAt(Map<String, Object> map) {
        var sentAtStr = JsonTree.string(map, FIELD_SENT_AT);
        if (sentAtStr == null) {
            sentAtStr = JsonTree.string(map, "sent");
        }
        if (sentAtStr == null) {
            return new TimeParseResult(null, null);
        }
        try {
            return new TimeParseResult(Instant.parse(sentAtStr), null);
        } catch (DateTimeParseException _) {
            // the display text is all that is known: no instant is invented, so isSentLater compares the texts
            return new TimeParseResult(null, sentAtStr);
        }
    }

    private static @Nullable Instant parseReadAt(Map<String, Object> map) {
        var readAtStr = JsonTree.string(map, FIELD_READ_AT);
        if (readAtStr != null) {
            try {
                return Instant.parse(readAtStr);
            } catch (DateTimeParseException _) {
                return null;
            }
        }
        return null;
    }


    /**
     * Parses from JSON string.
     *
     * @param json JSON string
     * @return parsed item
     * @throws IOException on error
     */
    public static ReportItem fromJson(String json) throws IOException {
        var obj = JsonTree.asObject(JsonTree.parse(json));
        if (obj == null) {
            throw new JsonFormatException("Expected JSON object for ReportItem");
        }
        return fromMap(obj);
    }

    /**
     * Parses a list of report items from JSON array.
     *
     * @param json JSON array
     * @return list of items
     * @throws IOException on parse failure
     */
    public static List<ReportItem> parseList(String json) throws IOException {
        var parsed = JsonTree.parse(json);
        if (!(parsed instanceof List<?> list)) {
            throw new JsonFormatException("Expected JSON array for ReportItem list");
        }
        var result = new ArrayList<ReportItem>(list.size());
        for (var item : list) {
            var map = JsonTree.asObject(item);
            if (map != null) {
                result.add(fromMap(map));
            }
        }
        return result;
    }

    /**
     * Serializes a list of items to JSON array string.
     *
     * @param items list of items
     * @return JSON string
     */
    public static String writeList(List<ReportItem> items) {
        var list = items.stream().map(ReportItem::toMap).toList();
        return JsonTree.write(list);
    }
}
