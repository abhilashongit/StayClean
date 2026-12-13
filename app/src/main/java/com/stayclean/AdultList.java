package com.stayclean;

import java.io.DataInputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Locale;

/**
 * The bundled list of adult domains, as 40-bit SHA-256 fingerprints (no names are shipped).
 * Built by tools/adult18/build.py. A host matches if it, or any parent down to two labels, is listed.
 */
public final class AdultList {
    private AdultList() {}

    private static volatile long[] list;

    public static synchronized void load(InputStream in) {
        if (list != null && list.length > 0) return;
        long[] out = new long[0];
        try (DataInputStream d = new DataInputStream(in)) {
            byte[] magic = new byte[4];
            d.readFully(magic);
            if (magic[0] != 'S' || magic[1] != 'C' || magic[2] != 'A' || magic[3] != 'D') throw new IllegalStateException("magic");
            int k = d.readUnsignedByte();
            int n = d.readInt();
            if (k < 1 || k > 39 || n < 0 || n > 3_000_000) throw new IllegalStateException("header");
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream(1 << 22);
            byte[] buf = new byte[1 << 16];
            for (int r; (r = d.read(buf)) > 0; ) bytes.write(buf, 0, r);
            byte[] body = bytes.toByteArray();
            long[] v = new long[n];
            long prev = 0, max = (long) body.length * 8;
            long pos = 0;
            for (int i = 0; i < n; i++) {
                long q = 0;
                while (true) {
                    if (pos >= max) throw new IllegalStateException("truncated");
                    int bit = (body[(int) (pos >>> 3)] >> (7 - (int) (pos & 7))) & 1;
                    pos++;
                    if (bit == 0) break;
                    q++;
                }
                if (pos + k > max) throw new IllegalStateException("truncated");
                long rem = 0;
                int need = k;
                while (need > 0) {                                   // whole chunks of a byte at a time
                    int off = (int) (pos & 7), take = Math.min(8 - off, need);
                    int chunk = ((body[(int) (pos >>> 3)] & 0xFF) >> (8 - off - take)) & ((1 << take) - 1);
                    rem = (rem << take) | chunk;
                    pos += take;
                    need -= take;
                }
                prev += (q << k) | rem;
                v[i] = prev;
            }
            out = v;
        } catch (Throwable ignored) {
            // A damaged list must never break the guard: the name rules still apply.
        }
        list = out;
    }

    public static int size() { long[] l = list; return l == null ? -1 : l.length; }

    /** host: lower-case, no scheme or path. False until loaded. */
    public static boolean contains(String host) {
        long[] l = list;
        if (l == null || l.length == 0 || host == null) return false;
        String h = host.toLowerCase(Locale.ROOT);
        while (h.endsWith(".")) h = h.substring(0, h.length() - 1);
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            while (h.indexOf('.') > 0) {
                byte[] x = md.digest(h.getBytes("UTF-8"));
                long f = ((x[0] & 0xFFL) << 32) | ((x[1] & 0xFFL) << 24) | ((x[2] & 0xFFL) << 16) | ((x[3] & 0xFFL) << 8) | (x[4] & 0xFFL);
                if (Arrays.binarySearch(l, f) >= 0) return true;
                h = h.substring(h.indexOf('.') + 1);
            }
        } catch (Exception ignored) {}
        return false;
    }
}
