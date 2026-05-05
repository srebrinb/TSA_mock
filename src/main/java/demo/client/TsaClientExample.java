package demo.client;

import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.tsp.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.security.Security;
import java.math.BigInteger;

public class TsaClientExample {

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    public static void main(String[] args) throws Exception {
        byte[] data = "Hello TSA".getBytes("UTF-8");

        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest(data);

        TimeStampRequestGenerator reqGen = new TimeStampRequestGenerator();
        reqGen.setCertReq(true);

        BigInteger nonce = BigInteger.valueOf(System.currentTimeMillis());
        TimeStampRequest req = reqGen.generate(TSPAlgorithms.SHA256, digest, nonce);
        
        byte[] requestBytes = req.getEncoded();

        byte[] responseBytes = post("http://hwork:9080/tsa", requestBytes);

        TimeStampResponse tsResp = new TimeStampResponse(responseBytes);
        tsResp.validate(req);

        System.out.println("Status: " + tsResp.getStatus());

        if (tsResp.getFailInfo() != null) {
            System.out.println("FailInfo: " + tsResp.getFailInfo().intValue());
        }

        TimeStampToken token = tsResp.getTimeStampToken();
        if (token == null) {
            throw new IllegalStateException("No timestamp token returned");
        }

        TimeStampTokenInfo info = token.getTimeStampInfo();

        System.out.println("Policy: " + info.getPolicy());
        System.out.println("Serial: " + info.getSerialNumber());
        System.out.println("GenTime: " + info.getGenTime());
        System.out.println("Nonce: " + info.getNonce());
        System.out.println("HashAlgOID: " + info.getHashAlgorithm().getAlgorithm());
    }

    private static byte[] post(String endpoint, byte[] body) throws Exception {
        URL url = new URL(endpoint);
        // prefer system property (-Dapi.key=... or -DAPI_KEY=...), then env vars, then fallback
        String apiKey = System.getProperty("api.key");
        if (apiKey == null || apiKey.isEmpty()) {
            apiKey = System.getProperty("API_KEY");
        }
        if (apiKey == null || apiKey.isEmpty()) {
            apiKey = System.getenv("API_KEY");
        }
        if (apiKey == null || apiKey.isEmpty()) {
            apiKey = System.getenv("APIKEY");
        }
        if (apiKey == null) {
            apiKey = "top-secret-api-key"; // keep or remove to make env/prop mandatory
        }
        HttpURLConnection con = (HttpURLConnection) url.openConnection();
        con.setDoOutput(true);
        con.setRequestMethod("POST");
        con.setRequestProperty("Content-Type", "application/timestamp-query");
        con.setRequestProperty("Accept", "application/timestamp-reply");
        System.out.println("apiKey: " + apiKey);
        if (!apiKey.isEmpty()) {
            con.setRequestProperty("apikey", apiKey);
        }
        try (OutputStream os = con.getOutputStream()) {
            os.write(body);
        }

        int code = con.getResponseCode();
        InputStream is = (code >= 200 && code < 300)
                ? con.getInputStream()
                : con.getErrorStream();

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int r;
            while ((r = is.read(buf)) != -1) {
                baos.write(buf, 0, r);
            }
            return baos.toByteArray();
        }
    }
}