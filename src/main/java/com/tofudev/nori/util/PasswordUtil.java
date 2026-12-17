package com.tofudev.nori.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

public class PasswordUtil {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String FORMAT = "pbkdf2-sha256";

    private static final int ITERATIONS = 600_000;
    private static final int SALT_LENGTH = 16;
    private static final int KEY_LENGTH = 256;

    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil(){

    }

    //Generating a random salt
    private static byte[] generateSalt(){
        byte[] salt = new byte[SALT_LENGTH];
        RANDOM.nextBytes(salt);
        return salt;
    }

    //Generating a hash using a password and salt
    private static byte[] generateHash(
            String password,
            byte[] salt,
            int iterations
    ){
        char[] passwordChars = password.toCharArray();

        PBEKeySpec spec = new PBEKeySpec(
                passwordChars,
                salt,
                iterations,
                KEY_LENGTH
        );

        try{
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            return factory.generateSecret(spec).getEncoded();
        }
        catch (GeneralSecurityException e){
            throw new IllegalStateException("Password hashing failed.", e);
        }
        finally {
            spec.clearPassword();
            Arrays.fill(passwordChars,'\0');
        }
    }

    //Used during registration
    public static String hashPassword(String password){
        if(password == null || password.isBlank()){
            throw new IllegalArgumentException("Password must not be empty.");
        }

        byte[] salt = generateSalt();
        byte[] hash = generateHash(
                password,
                salt,
                ITERATIONS
        );

        String encodedSalt = Base64.getEncoder().encodeToString(salt);
        String encodedHash = Base64.getEncoder().encodeToString(hash);

        return FORMAT + "$"
                + ITERATIONS + "$"
                + encodedSalt + "$"
                + encodedHash;
    }

    //Used during login
    public static boolean verifyPassword(
            String password,
            String storedHash
    ){
        if(password == null || password.isBlank() || storedHash == null || storedHash.length() > 255){
            return false;
        }

        try{
            String[] parts = storedHash.split("\\$", -1);

            if(parts.length != 4 || !FORMAT.equals(parts[0])){
                return false;
            }

            int iterations = Integer.parseInt(parts[1]);

            if(iterations < 600_00 || iterations > 2_000_000){
                return false;
            }

            byte[] salt = Base64.getDecoder().decode(parts[2]);

            byte[] originalHash = Base64.getDecoder().decode(parts[3]);

            if(salt.length != SALT_LENGTH || originalHash.length != KEY_LENGTH / 8){
                return false;
            }

            byte[] calculatedHash = generateHash(
                    password,
                    salt,
                    iterations
            );

            return MessageDigest.isEqual(
                    originalHash,
                    calculatedHash
            );
        }
        catch (IllegalArgumentException e){
            return false;
        }
    }
}


