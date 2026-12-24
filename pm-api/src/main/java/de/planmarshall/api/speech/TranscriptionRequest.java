/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.speech;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.http.HttpRequest;

/**
 * The request of a transcription (PM-WF-24): a recording as a 16 kHz mono WAV body, the method that
 * turns it into text, the project of the field it was dictated into, and the language dictated in.
 * A recording is never kept: the text of a request names its size, never its audio.
 *
 * @param method   the method, {@code local} or {@code provider}; the browser's own recognition
 *                 never reaches the runtime
 * @param project  the project of the field, or {@code null} where the field belongs to none
 * @param language the language dictated in as two letters of ISO 639-1, or {@code null} where it is
 *                 detected
 * @param audio    the recording
 */
public record TranscriptionRequest(SpeechMethod method, @Nullable String project, @Nullable String language,
                                   byte[] audio) {

    /** The media type of the recording. */
    public static final String MEDIA_TYPE = "audio/wav";

    /** The largest recording a transcription takes, in bytes. */
    public static final int MAXIMUM_BYTES = 8 * 1024 * 1024;

    public TranscriptionRequest {
        Objects.requireNonNull(method, "method");
        Objects.requireNonNull(audio, "audio");
        if (!method.transcribedByRuntime()) {
            throw new IllegalArgumentException("The runtime transcribes no recording of the method "
                    + method.wireValue());
        }
        if (language != null && !isLanguage(language)) {
            throw new IllegalArgumentException("The language is not two letters of ISO 639-1");
        }
        if (!isWithinBound(audio.length)) {
            throw new IllegalArgumentException("The recording is larger than " + MAXIMUM_BYTES + " bytes");
        }
        audio = audio.clone();
    }

    /**
     * @param language a language as a request names it
     * @return whether it has the form of an ISO 639-1 code: two lower-case letters of the Latin
     *         alphabet
     */
    public static boolean isLanguage(String language) {
        return language.length() == 2 && isLowerLatin(language.charAt(0)) && isLowerLatin(language.charAt(1));
    }

    private static boolean isLowerLatin(char c) {
        return c >= 'a' && c <= 'z';
    }

    /**
     * @param bytes the size of a recording
     * @return whether a transcription takes a recording of that size
     */
    public static boolean isWithinBound(long bytes) {
        return bytes <= MAXIMUM_BYTES;
    }

    /**
     * @return the recording, as a copy
     */
    @Override
    public byte[] audio() {
        return audio.clone();
    }

    /**
     * @return the request target: the route with the method and, where named, the project and the
     *         language
     */
    public String target() {
        var target = new StringBuilder(MachineApiPaths.TRANSCRIPTIONS)
                .append('?').append(MachineApiPaths.TRANSCRIPTION_METHOD_PARAM).append('=')
                .append(method.wireValue());
        if (project != null) {
            target.append('&').append(MachineApiPaths.TRANSCRIPTION_PROJECT_PARAM).append('=')
                    .append(URLEncoder.encode(project, StandardCharsets.UTF_8));
        }
        if (language != null) {
            target.append('&').append(MachineApiPaths.TRANSCRIPTION_LANGUAGE_PARAM).append('=').append(language);
        }
        return target.toString();
    }

    /**
     * @return the {@code POST} that carries the recording as its body
     */
    public HttpRequest toHttpRequest() {
        return new HttpRequest("POST", target(), Map.of("Content-Type", MEDIA_TYPE), audio.clone());
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof TranscriptionRequest that
                && method == that.method
                && Objects.equals(project, that.project)
                && Objects.equals(language, that.language)
                && Arrays.equals(audio, that.audio);
    }

    @Override
    public int hashCode() {
        return 31 * Objects.hash(method, project, language) + Arrays.hashCode(audio);
    }

    @Override
    public String toString() {
        return "TranscriptionRequest[method=" + method + ", project=" + project + ", language=" + language
                + ", audioBytes=" + audio.length + "]";
    }
}
