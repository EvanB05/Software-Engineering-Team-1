/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proto.voting.system;
/**
 *
 * @author jakob
 */
public class AuthController {
    private final Database database;
    private final MFAService mfaService;
    private String pendingUserId;
    private String pendingTotpSecret;

    public AuthController(Database database, MFAService mfaService) {
        this.database = database;
        this.mfaService = mfaService;
    }

    public boolean login(String id, String password) {
        if (!database.authenticateCredentials(id, password)) {
            database.recordLogin(id, false);
            return false;
        }
        this.pendingUserId = id;
        String existingSecret = database.getTotpSecret(id);
        this.pendingTotpSecret = (existingSecret == null) ? mfaService.generateSecret() : null;
        return true;
    }

    public byte[] getPendingMfaQrCode() {
        if (pendingUserId == null || pendingTotpSecret == null) {
            return null;
        }
        return mfaService.generateQrCodePng(pendingUserId, pendingTotpSecret);
    }

    public boolean processMfaCode(String code) {
        if (pendingUserId == null) {
            return false;
        }
        String secretToCheck = (pendingTotpSecret != null)
                ? pendingTotpSecret
                : database.getTotpSecret(pendingUserId);

        boolean valid = mfaService.verifyCode(secretToCheck, code);
        database.recordLogin(pendingUserId, valid);

        if (valid) {
            if (pendingTotpSecret != null) {
                database.saveTotpSecret(pendingUserId, pendingTotpSecret);
            }
            this.pendingUserId = null;
            this.pendingTotpSecret = null;
        }
        return valid;
    }
}