package demo.tsa;

import org.bouncycastle.asn1.ASN1ObjectIdentifier;
import org.bouncycastle.asn1.DERSequence;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.*;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.jcajce.*;
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.DigestCalculatorProvider;
import org.bouncycastle.operator.OperatorCreationException;
import org.bouncycastle.operator.jcajce.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigInteger;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.Date;

@Configuration
public class TsaCryptoConfig {

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    @Bean
    public KeyPair tsaKeyPair() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(3072);
        return kpg.generateKeyPair();
    }

    @Bean
    public X509Certificate tsaCertificate(KeyPair tsaKeyPair) throws Exception {
        long now = System.currentTimeMillis();
        Date notBefore = new Date(now - 60_000);
        Date notAfter = new Date(now + 3650L * 24 * 60 * 60 * 1000);

        X500Name subject = new X500Name("CN=Mock TSA,O=Test TSA,L=Sofia,C=BG");
        BigInteger serial = BigInteger.valueOf(now);

        JcaX509v3CertificateBuilder certBuilder =
                new JcaX509v3CertificateBuilder(
                        subject,
                        serial,
                        notBefore,
                        notAfter,
                        subject,
                        tsaKeyPair.getPublic()
                );

        certBuilder.addExtension(Extension.basicConstraints, true, new BasicConstraints(false));
        certBuilder.addExtension(Extension.keyUsage, true,
                new KeyUsage(KeyUsage.digitalSignature));

        // EKU: id-kp-timeStamping, critical
        KeyPurposeId timeStamping = KeyPurposeId.id_kp_timeStamping;
        certBuilder.addExtension(
                Extension.extendedKeyUsage,
                true,
                new ExtendedKeyUsage(timeStamping)
        );

        ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA")
                .setProvider("BC")
                .build(tsaKeyPair.getPrivate());

        X509CertificateHolder holder = certBuilder.build(signer);

        return new JcaX509CertificateConverter()
                .setProvider("BC")
                .getCertificate(holder);
    }

    @Bean
    public DigestCalculatorProvider digestCalculatorProvider() throws OperatorCreationException {
        return new JcaDigestCalculatorProviderBuilder()
                .setProvider("BC")
                .build();
    }

    @Bean
    public JcaSignerInfoGeneratorBuilder signerInfoGeneratorBuilder(
            DigestCalculatorProvider digestCalculatorProvider) {
        return new JcaSignerInfoGeneratorBuilder(digestCalculatorProvider);
    }
}