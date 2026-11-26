package kz.madaminov.tlschat.security;

import javax.net.ssl.*;
import java.io.File;
import java.io.FileInputStream;
import java.security.KeyStore;

public class TLSConfigManager {
    private static final String KEYSTORE_PATH = "server.jks";
    private static final String KEYSTORE_PASSWORD = "changeit";

    // Серверге арналған SSLContext жасайды (өзінің жеке кілтін қолданады)
    public static SSLContext createServerSSLContext() throws Exception {
        ensureKeystoreExists();

        KeyStore keyStore = KeyStore.getInstance("JKS");
        try (FileInputStream fis = new FileInputStream(KEYSTORE_PATH)) {
            keyStore.load(fis, KEYSTORE_PASSWORD.toCharArray());
        }

        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(keyStore, KEYSTORE_PASSWORD.toCharArray());

        SSLContext sslContext = SSLContext.getInstance("TLSv1.3");
        sslContext.init(kmf.getKeyManagers(), null, null);
        return sslContext;
    }

    // Клиентке арналған SSLContext жасайды (сервердің сертификатына сену үшін)
    public static SSLContext createClientSSLContext() throws Exception {
        ensureKeystoreExists();

        KeyStore trustStore = KeyStore.getInstance("JKS");
        try (FileInputStream fis = new FileInputStream(KEYSTORE_PATH)) {
            trustStore.load(fis, KEYSTORE_PASSWORD.toCharArray());
        }

        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(trustStore);

        SSLContext sslContext = SSLContext.getInstance("TLSv1.3");
        sslContext.init(null, tmf.getTrustManagers(), null);
        return sslContext;
    }

    // Егер server.jks сертификаты жоқ болса, keytool арқылы автоматты түрде жасайды
    private static void ensureKeystoreExists() throws Exception {
        File ksFile = new File(KEYSTORE_PATH);
        if (ksFile.exists()) {
            return;
        }

        System.out.println("Сертификат табылмады. Жаңа server.jks кілттер қоймасы жасалуда...");
        ProcessBuilder pb = new ProcessBuilder(
                "keytool", "-genkeypair",
                "-alias", "tlschat",
                "-keyalg", "RSA",
                "-keysize", "2048",
                "-validity", "365",
                "-keystore", KEYSTORE_PATH,
                "-storepass", KEYSTORE_PASSWORD,
                "-keypass", KEYSTORE_PASSWORD,
                "-dname", "CN=localhost, OU=IT, O=MadaminovChat, L=Almaty, ST=Almaty, C=KZ"
        );
        pb.inheritIO();
        Process process = pb.start();
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new RuntimeException("KeyStore жасау сәтсіз аяқталды. Код: " + exitCode);
        }
        System.out.println("server.jks сәтті жасалды!");
    }
}

