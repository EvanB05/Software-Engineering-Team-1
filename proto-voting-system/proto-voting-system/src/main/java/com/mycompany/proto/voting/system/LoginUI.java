/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proto.voting.system;

/**
 *
 * @author jakob
 */
public class LoginUI {
    private final AuthController authController;

    public LoginUI(AuthController authController) {
        this.authController = authController;
    }

    public boolean login(String id, String password) {
        System.out.println("[LoginUI] Authenticating user: " + id);
        if (authController.login(id, password)) {
            promptMfa();
            return true;
        }
        System.out.println("[LoginUI] Invalid credentials.");
        return false;
    }

    public void promptMfa() {
        System.out.println("[LoginUI] Please enter your 6-digit MFA code.");
    }

    public boolean submitMfaCode(String code) {
        boolean verified = authController.processMfaCode(code);
        System.out.println(verified ? "[LoginUI] MFA verified. Access granted." : "[LoginUI] Invalid MFA code.");
        return verified;
    }
}