package studentcardservice.service;

import org.bouncycastle.cert.jcajce.JcaCertStore;
import org.bouncycastle.cms.CMSProcessableByteArray;
import org.bouncycastle.cms.CMSSignedDataGenerator;
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import studentcardservice.entity.Card;
import studentcardservice.entity.CardProgram;
import studentcardservice.entity.CardStatus;
import studentcardservice.repository.CardRepository;
import tools.jackson.databind.json.JsonMapper;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

// Builds the .pkpass file: a zip with pass.json, icons, manifest.json and Apple's signature
@Service
public class WalletPassService {

    private final CardRepository cardRepository;
    private final JsonMapper jsonMapper;

    @Value("${wallet.p12-path}")
    private String p12Path;

    @Value("${wallet.p12-password}")
    private String p12Password;

    @Value("${wallet.wwdr-path}")
    private String wwdrPath;

    @Value("${wallet.pass-type-id}")
    private String passTypeId;

    @Value("${wallet.team-id}")
    private String teamId;

    @Value("${wallet.organization-name}")
    private String organizationName;

    public WalletPassService(CardRepository cardRepository, JsonMapper jsonMapper) {
        this.cardRepository = cardRepository;
        this.jsonMapper = jsonMapper;
    }

    public byte[] createPass(Long id) {
        Card card = cardRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found"));
        if (p12Path.isBlank() || p12Password.isBlank() || wwdrPath.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Wallet certificates are not configured");
        }
        try {
            Map<String, byte[]> files = new LinkedHashMap<>();
            files.put("pass.json", jsonMapper.writeValueAsBytes(passJson(card)));
            Color color = color(card.getProgram().getBackgroundColor(), "#1F2937");
            files.put("icon.png", icon(29, color));
            files.put("icon@2x.png", icon(58, color));
            files.put("icon@3x.png", icon(87, color));

            // manifest.json lists the fingerprint of every file
            Map<String, String> manifest = new LinkedHashMap<>();
            for (Map.Entry<String, byte[]> file : files.entrySet()) {
                byte[] hash = MessageDigest.getInstance("SHA-1").digest(file.getValue());
                manifest.put(file.getKey(), HexFormat.of().formatHex(hash));
            }
            byte[] manifestBytes = jsonMapper.writeValueAsBytes(manifest);
            files.put("manifest.json", manifestBytes);
            files.put("signature", sign(manifestBytes));
            return zip(files);
        } catch (Exception e) {
            throw new IllegalStateException("Could not create the Wallet pass", e);
        }
    }

    // What the iPhone displays
    private Map<String, Object> passJson(Card card) {
        CardProgram program = card.getProgram();
        Map<String, Object> pass = new LinkedHashMap<>();
        pass.put("formatVersion", 1);
        pass.put("passTypeIdentifier", passTypeId);
        pass.put("teamIdentifier", teamId);
        pass.put("serialNumber", card.getSerialNumber());
        pass.put("organizationName", organizationName);
        pass.put("description", "Student card");
        pass.put("logoText", program.getName());
        pass.put("backgroundColor", rgb(color(program.getBackgroundColor(), "#1F2937")));
        pass.put("foregroundColor", rgb(color(program.getForegroundColor(), "#FFFFFF")));
        pass.put("labelColor", rgb(color(program.getForegroundColor(), "#FFFFFF")));
        pass.put("voided", card.getStatus() != CardStatus.ACTIVE);
        if (card.getExpiresAt() != null) {
            pass.put("expirationDate", card.getExpiresAt().plusDays(1)
                    .atStartOfDay(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        }
        String group = program.getClassName() == null ? program.getName() : program.getClassName();
        pass.put("generic", Map.of(
                "primaryFields", List.of(field("name", "NAME", card.getFullName())),
                "secondaryFields", List.of(
                        field("number", "CARD NUMBER", card.getCardNumber()),
                        field("group", "CLASS", group)),
                "auxiliaryFields", List.of(
                        field("type", "TYPE", program.getType().name()),
                        field("status", "STATUS", card.getStatus().name()))));
        // Wallet draws the QR code itself from this text
        pass.put("barcodes", List.of(Map.of(
                "format", "PKBarcodeFormatQR",
                "message", card.getCardNumber(),
                "messageEncoding", "iso-8859-1",
                "altText", card.getCardNumber())));
        return pass;
    }

    private static Map<String, String> field(String key, String label, String value) {
        return Map.of("key", key, "label", label, "value", value);
    }

    // Signs manifest.json with your certificate, and attaches Apple's WWDR certificate
    private byte[] sign(byte[] manifest) throws Exception {
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(Path.of(p12Path))) {
            keyStore.load(in, p12Password.toCharArray());
        }
        String alias = keyStore.aliases().nextElement();
        PrivateKey key = (PrivateKey) keyStore.getKey(alias, p12Password.toCharArray());
        X509Certificate certificate = (X509Certificate) keyStore.getCertificate(alias);

        ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA").build(key);
        CMSSignedDataGenerator generator = new CMSSignedDataGenerator();
        generator.addSignerInfoGenerator(
                new JcaSignerInfoGeneratorBuilder(new JcaDigestCalculatorProviderBuilder().build())
                        .build(signer, certificate));
        generator.addCertificates(new JcaCertStore(List.of(certificate, readCertificate(wwdrPath))));
        // false = detached: the signature does not contain the manifest
        return generator.generate(new CMSProcessableByteArray(manifest), false).getEncoded();
    }

    private static X509Certificate readCertificate(String path) throws IOException, GeneralSecurityException {
        try (InputStream in = Files.newInputStream(Path.of(path))) {
            return (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(in);
        }
    }

    // A plain square in the program colour, until you have a real logo
    private static byte[] icon(int size, Color color) throws IOException {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(color);
        graphics.fillRect(0, 0, size, size);
        graphics.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private static byte[] zip(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (Map.Entry<String, byte[]> file : files.entrySet()) {
                zip.putNextEntry(new ZipEntry(file.getKey()));
                zip.write(file.getValue());
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    private static Color color(String value, String fallback) {
        return Color.decode(value == null || value.isBlank() ? fallback : value);
    }

    private static String rgb(Color color) {
        return "rgb(" + color.getRed() + ", " + color.getGreen() + ", " + color.getBlue() + ")";
    }
}