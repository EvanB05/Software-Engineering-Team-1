/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proto.voting.system;

import dev.samstevens.totp.code.CodeGenerator;
import dev.samstevens.totp.code.CodeVerifier;
import dev.samstevens.totp.code.DefaultCodeGenerator;
import dev.samstevens.totp.code.DefaultCodeVerifier;
import dev.samstevens.totp.code.HashingAlgorithm;
import dev.samstevens.totp.exceptions.QrGenerationException;
import dev.samstevens.totp.qr.QrData;
import dev.samstevens.totp.qr.QrGenerator;
import dev.samstevens.totp.qr.ZxingPngQrGenerator;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import dev.samstevens.totp.secret.SecretGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;

/**
 *
 * @author jakob
 */
public class MFAService {
    private final SecretGenerator secretGenerator = new DefaultSecretGenerator();
    private final QrGenerator qrGenerator = new ZxingPngQrGenerator();
    private final CodeVerifier verifier;
    private String activeSecret;

    public MFAService() {
        CodeGenerator codeGenerator = new DefaultCodeGenerator(HashingAlgorithm.SHA1);
        DefaultCodeVerifier defaultVerifier = new DefaultCodeVerifier(codeGenerator, new SystemTimeProvider());
        defaultVerifier.setAllowedTimePeriodDiscrepancy(1); // Allows +/- 30s clock drift
        this.verifier = defaultVerifier;
    }

    public void initMfaChallenge(String channel) {
        System.out.println("[MFAService] Time-sensitive MFA challenge dispatched via " + channel);
    }

    public boolean verifyCode(String code) {
        return verifyCode(this.activeSecret, code);
    }

    // Overload used when passing a specific user's secret directly
    public boolean verifyCode(String secret, String code) {
        System.out.println("[MFA DEBUG] Secret: " + secret + " | Input: '" + code + "'");
        if (secret == null || code == null) {
            return false;
        }
        return verifier.isValidCode(secret, code.replaceAll("\\s+", ""));
    }

    public void setActiveSecret(String secret) {
        this.activeSecret = secret;
    }

    public String generateSecret() {
        return secretGenerator.generate();
    }

    public byte[] generateQrCodePng(String userId, String secret) {
        QrData data = new QrData.Builder()
                .label(userId)
                .secret(secret)
                .issuer("ProtoVotingSystem")
                .algorithm(HashingAlgorithm.SHA1)
                .digits(6)
                .period(30)
                .build();
        try {
            return qrGenerator.generate(data);
        } catch (QrGenerationException e) {
            throw new RuntimeException("Failed to generate QR code", e);
        }
    }
}