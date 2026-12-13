package com.boydti.fawe.util;

import com.boydti.fawe.Fawe;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

public enum Jars {
    /** The historical constant now resolves to the bundled WorldEdit backport. */
    WE_B_6_1_7_2("/META-INF/fawe/WorldEdit-1.0.0.jar",
            "7L+z1k/Zn6616ndPYOn6k7hVzkZtIl9q9U+wCMhiBrU=", 1747270),

    VS_B_5_171_0("https://media.forgecdn.net/files/2488/589/VoxelSniper-5.172.0-SNAPSHOT.jar",
            "4CTEDDEKCAN/M6R0DHS925++HBSJ/TUYAAKAR4CUWC4=", 3615020),

    MM_v1_4_0("https://github.com/InventivetalentDev/MapManager/releases/download/1.4.0-SNAPSHOT/MapManager_v1.4.0-SNAPSHOT.jar",
            "AEO5SKBUGN4YJRS8XGGNLBM2QRZPTI1KF0/1W1URTGA=", 163279),

    PL_v3_6_0("https://github.com/InventivetalentDev/PacketListenerAPI/releases/download/3.6.0-SNAPSHOT/PacketListenerAPI_v3.6.0-SNAPSHOT.jar",
            "OYBE75VIU+NNWHRVREBLDARWA+/TBDQZ1RC562QULBA=", 166508),

    ;

    public final String url;
    public final int filesize;
    public final String digest;

    /**
     * @param url
     *            Where to read the jar, as a URL or a bundled resource path
     * @param digest
     *            The Base64-encoded SHA-256 digest
     * @param filesize
     *            Size of this jar in bytes
     */
    Jars(String url, String digest, int filesize) {
        this.url = url;
        this.digest = url.startsWith("/") ? digest : digest.toUpperCase();
        this.filesize = filesize;
    }

    public static byte[] readBundledWorldEdit() throws IOException {
        return WE_B_6_1_7_2.download();
    }

    private InputStream openStream() throws IOException {
        if (url.startsWith("/")) {
            InputStream bundled = Jars.class.getResourceAsStream(url);
            if (bundled == null) {
                throw new IOException("Bundled WorldEdit resource is missing");
            }
            return bundled;
        }
        return new URL(url).openConnection().getInputStream();
    }

    /** Read the jar and verify its hash before returning its bytes. */
    public byte[] download() throws IOException {
        byte[] jarBytes = new byte[this.filesize];
        try (DataInputStream dis = new DataInputStream(openStream())) {
            dis.readFully(jarBytes);
            if (dis.read() != -1) { // assert that we've read everything
                throw new IllegalStateException("downloaded jar is longer than expected");
            }
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] jarDigestBytes = md.digest(jarBytes);

            String jarDigest = Base64.getEncoder().encodeToString(jarDigestBytes);
            if (this == WE_B_6_1_7_2) {
                if (!this.digest.equals(jarDigest)) {
                    throw new IOException("Bundled WorldEdit failed checksum verification");
                }
                return jarBytes;
            }
            jarDigest = jarDigest.toUpperCase();

            if (this.digest.equals(jarDigest)) {
                Fawe.debug("++++ HASH CHECK ++++");
                Fawe.debug(this.url);
                Fawe.debug(this.digest);
                return jarBytes;
            } else {

                Fawe.debug(jarDigest + " | " + url);
                throw new IllegalStateException("downloaded jar does not match the hash");
            }
        } catch (NoSuchAlgorithmException e) {
            // Shouldn't ever happen, Minecraft won't even run on such a JRE
            throw new IllegalStateException("Your JRE does not support SHA-256");
        }
    }
}
