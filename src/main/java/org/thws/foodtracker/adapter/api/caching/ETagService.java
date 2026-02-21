package org.thws.foodtracker.adapter.api.caching;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.EntityTag;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Small helper to generate stable ETags for API representations.
 *
 * We derive the ETag from the JSON representation (hash) so it changes when
 * the response body changes.
 */
@ApplicationScoped
public class ETagService {

    @Inject
    ObjectMapper mapper;

    public EntityTag tagFor(Object entity) {
        if (entity == null) {
            return new EntityTag("0");
        }
        byte[] json;
        try {
            json = mapper.writeValueAsBytes(entity);
        } catch (JsonProcessingException e) {
            // Fallback: best-effort string hashing
            json = String.valueOf(entity).getBytes(StandardCharsets.UTF_8);
        }
        String hash = sha256Hex(json);
        // Strong ETag
        return new EntityTag(hash);
    }

    /**
     * Returns true if the given If-None-Match header matches the computed tag.
     * Supports: "*", strong tags, and weak tags (W/).
     */
    public boolean matchesIfNoneMatch(String ifNoneMatch, EntityTag tag) {
        if (ifNoneMatch == null || ifNoneMatch.isBlank() || tag == null) return false;

        String inm = ifNoneMatch.trim();
        if (inm.equals("*")) return true;

        // If-None-Match can contain a list: "etag1", W/"etag2", ...
        String[] parts = inm.split(",");
        String value = tag.getValue(); // already without quotes
        for (String p : parts) {
            String s = p.trim();
            if (s.startsWith("W/")) {
                s = s.substring(2).trim();
            }
            // Strip quotes if present
            if (s.startsWith("\"") && s.endsWith("\"") && s.length() >= 2) {
                s = s.substring(1, s.length() - 1);
            }
            if (s.equals(value)) return true;
        }
        return false;
    }

    /**
     * Returns true if the given If-Match header matches the computed tag.
     *
     * If-Match uses strong comparison semantics. We therefore treat weak validators
     * (prefixed with W/) as non-matching.
     *
     * Supports: "*" and a list of tags: "etag1", "etag2", ...
     */
    public boolean matchesIfMatch(String ifMatch, EntityTag tag) {
        if (ifMatch == null || ifMatch.isBlank() || tag == null) return false;

        String im = ifMatch.trim();
        if (im.equals("*")) return true;

        String[] parts = im.split(",");
        String value = tag.getValue();

        for (String p : parts) {
            String s = p.trim();
            // Weak validators must NOT match for If-Match.
            if (s.startsWith("W/")) {
                continue;
            }
            if (s.startsWith("\"") && s.endsWith("\"") && s.length() >= 2) {
                s = s.substring(1, s.length() - 1);
            }
            if (s.equals(value)) return true;
        }
        return false;
    }

    private static String sha256Hex(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(data);
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            // Should never happen
            return Integer.toHexString(java.util.Arrays.hashCode(data));
        }
    }
}
