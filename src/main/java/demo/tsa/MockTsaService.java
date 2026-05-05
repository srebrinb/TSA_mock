package demo.tsa;

import org.bouncycastle.asn1.ASN1ObjectIdentifier;
import org.bouncycastle.asn1.cms.AttributeTable;
import org.bouncycastle.asn1.tsp.Accuracy;
import org.bouncycastle.asn1.x509.AlgorithmIdentifier;
import org.bouncycastle.cert.jcajce.JcaCertStore;
import org.bouncycastle.cms.*;
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.tsp.*;
import org.springframework.stereotype.Service;

import java.math.BigInteger;
import java.security.KeyPair;
import java.security.cert.X509Certificate;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.bouncycastle.asn1.cmp.PKIFailureInfo;
import org.bouncycastle.operator.DigestCalculator;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import org.springframework.stereotype.Service;

@Service
public class MockTsaService {
    private static int serial=1;
    private static final ASN1ObjectIdentifier TSA_POLICY_OID =
            new ASN1ObjectIdentifier("1.2.3.4.1");

    private final KeyPair tsaKeyPair;
    private final X509Certificate tsaCertificate;
    private final JcaSignerInfoGeneratorBuilder signerInfoGeneratorBuilder;
    private final AtomicLong serialCounter = new AtomicLong(1);
    private final Tracer tracer;

    public MockTsaService(
            KeyPair tsaKeyPair,
            X509Certificate tsaCertificate,
            JcaSignerInfoGeneratorBuilder signerInfoGeneratorBuilder,
            Tracer tracer
    ) {
        this.tsaKeyPair = tsaKeyPair;
        this.tsaCertificate = tsaCertificate;
        this.signerInfoGeneratorBuilder = signerInfoGeneratorBuilder;
        
          this.tracer = tracer;
    }

    public byte[] handleRequest(byte[] requestBytes) throws Exception {
        TimeStampRequest tsRequest = new TimeStampRequest(requestBytes);

        tsRequest.validate(
                new java.util.HashSet<>(List.of(
                        TSPAlgorithms.SHA1,
                        TSPAlgorithms.SHA224,
                        TSPAlgorithms.SHA256,
                        TSPAlgorithms.SHA384,
                        TSPAlgorithms.SHA512
                )),
                null,
                null
        );

        ContentSigner contentSigner = new JcaContentSignerBuilder("SHA256withRSA")
                .setProvider("BC")
                .build(tsaKeyPair.getPrivate());

        SignerInfoGenerator signerInfoGenerator =
                signerInfoGeneratorBuilder.build(contentSigner, tsaCertificate);

        DigestCalculator digestCalculator =
                new org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder()
                        .setProvider("BC")
                        .build()
                        .get(new AlgorithmIdentifier(TSPAlgorithms.SHA256));

        TimeStampTokenGenerator tokenGenerator =
                new TimeStampTokenGenerator(
                        signerInfoGenerator,
                        digestCalculator,
                        TSA_POLICY_OID
                );

        tokenGenerator.addCertificates(new JcaCertStore(List.of(tsaCertificate)));

        // По желание: точност
        tokenGenerator.setAccuracySeconds(1);
        tokenGenerator.setAccuracyMillis(100);
        tokenGenerator.setOrdering(false);

        BigInteger serial = BigInteger.valueOf(serialCounter.getAndIncrement());
        Date genTime = new Date();

        TimeStampResponseGenerator responseGenerator =
                new TimeStampResponseGenerator(
                        tokenGenerator,
                        new java.util.HashSet<>(List.of(
                                TSPAlgorithms.SHA1,
                                TSPAlgorithms.SHA224,
                                TSPAlgorithms.SHA256,
                                TSPAlgorithms.SHA384,
                                TSPAlgorithms.SHA512
                        ))
                );

        TimeStampResponse response = responseGenerator.generateGrantedResponse(
                tsRequest,
                serial,
                genTime
        );

        return response.getEncoded();
    }

    public byte[] generateRejectedResponse(int failInfo, String message) throws Exception {
        TimeStampResponseGenerator responseGenerator =
                new TimeStampResponseGenerator(
                        null,
                        new java.util.HashSet<>()
                );

        TimeStampResponse response = responseGenerator.generateFailResponse(
                1,serial++,(message)
        );
    System.out.println("Xserial: " + serial);
    Span currentSpan = tracer.currentSpan();
    
    currentSpan.tag("serial.id", serial);
    currentSpan.tag("pleyload.message", message);
                

    if (serial%3==0)  throw new RuntimeException("TSA request failed"); 
    //x-consumer-username
        return response.getEncoded();
    }

}