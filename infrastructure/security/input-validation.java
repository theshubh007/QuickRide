package com.quickride.security.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import org.springframework.stereotype.Component;

import java.lang.annotation.*;
import java.util.regex.Pattern;

/**
 * Comprehensive input validation for QuickRide Platform
 * Prevents SQL injection, XSS, and other security vulnerabilities
 */

// Custom validation annotations
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = SafeStringValidator.class)
@Documented
public @interface SafeString {
    String message() default "Input contains potentially unsafe characters";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
    
    boolean allowHtml() default false;
    int maxLength() default 255;
}

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = CoordinateValidator.class)
@Documented
public @interface ValidCoordinate {
    String message() default "Invalid coordinate value";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
    
    CoordinateType type();
    
    enum CoordinateType {
        LATITUDE, LONGITUDE
    }
}

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PhoneNumberValidator.class)
@Documented
public @interface ValidPhoneNumber {
    String message() default "Invalid phone number format";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

// Validator implementations
@Component
public class SafeStringValidator implements ConstraintValidator<SafeString, String> {
    
    private static final Pattern SQL_INJECTION_PATTERN = Pattern.compile(
        "(?i)(union|select|insert|update|delete|drop|create|alter|exec|execute|script|javascript|vbscript|onload|onerror|onclick)",
        Pattern.CASE_INSENSITIVE
    );
    
    private static final Pattern XSS_PATTERN = Pattern.compile(
        "(?i)(<script|</script|<iframe|</iframe|<object|</object|<embed|</embed|<form|</form|javascript:|vbscript:|data:)",
        Pattern.CASE_INSENSITIVE
    );
    
    private static final Pattern HTML_TAG_PATTERN = Pattern.compile(
        "<[^>]+>",
        Pattern.CASE_INSENSITIVE
    );
    
    private boolean allowHtml;
    private int maxLength;
    
    @Override
    public void initialize(SafeString constraintAnnotation) {
        this.allowHtml = constraintAnnotation.allowHtml();
        this.maxLength = constraintAnnotation.maxLength();
    }
    
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true; // Let @NotNull handle null validation
        }
        
        // Check length
        if (value.length() > maxLength) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(
                "Input exceeds maximum length of " + maxLength + " characters"
            ).addConstraintViolation();
            return false;
        }
        
        // Check for SQL injection patterns
        if (SQL_INJECTION_PATTERN.matcher(value).find()) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(
                "Input contains potentially dangerous SQL keywords"
            ).addConstraintViolation();
            return false;
        }
        
        // Check for XSS patterns
        if (XSS_PATTERN.matcher(value).find()) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(
                "Input contains potentially dangerous script content"
            ).addConstraintViolation();
            return false;
        }
        
        // Check for HTML tags if not allowed
        if (!allowHtml && HTML_TAG_PATTERN.matcher(value).find()) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(
                "HTML tags are not allowed in this field"
            ).addConstraintViolation();
            return false;
        }
        
        return true;
    }
}

@Component
public class CoordinateValidator implements ConstraintValidator<ValidCoordinate, Double> {
    
    private ValidCoordinate.CoordinateType type;
    
    @Override
    public void initialize(ValidCoordinate constraintAnnotation) {
        this.type = constraintAnnotation.type();
    }
    
    @Override
    public boolean isValid(Double value, ConstraintValidatorContext context) {
        if (value == null) {
            return true; // Let @NotNull handle null validation
        }
        
        switch (type) {
            case LATITUDE:
                return value >= -90.0 && value <= 90.0;
            case LONGITUDE:
                return value >= -180.0 && value <= 180.0;
            default:
                return false;
        }
    }
}

@Component
public class PhoneNumberValidator implements ConstraintValidator<ValidPhoneNumber, String> {
    
    private static final Pattern PHONE_PATTERN = Pattern.compile(
        "^\\+?[1-9]\\d{1,14}$" // E.164 format
    );
    
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true; // Let @NotNull handle null validation
        }
        
        // Remove common formatting characters
        String cleanedValue = value.replaceAll("[\\s\\-\\(\\)\\.]", "");
        
        return PHONE_PATTERN.matcher(cleanedValue).matches();
    }
}

// Security utility class
@Component
public class SecurityUtils {
    
    /**
     * Sanitize input string to prevent XSS attacks
     */
    public static String sanitizeInput(String input) {
        if (input == null) {
            return null;
        }
        
        return input
            .replaceAll("<", "&lt;")
            .replaceAll(">", "&gt;")
            .replaceAll("\"", "&quot;")
            .replaceAll("'", "&#x27;")
            .replaceAll("/", "&#x2F;")
            .replaceAll("\\\\", "&#x5C;");
    }
    
    /**
     * Validate and sanitize SQL query parameters
     */
    public static String sanitizeSqlParameter(String parameter) {
        if (parameter == null) {
            return null;
        }
        
        // Remove potentially dangerous characters
        return parameter
            .replaceAll("[';\"\\\\]", "")
            .replaceAll("--", "")
            .replaceAll("/\\*", "")
            .replaceAll("\\*/", "")
            .trim();
    }
    
    /**
     * Generate secure random string for tokens
     */
    public static String generateSecureToken(int length) {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder token = new StringBuilder();
        java.security.SecureRandom random = new java.security.SecureRandom();
        
        for (int i = 0; i < length; i++) {
            token.append(chars.charAt(random.nextInt(chars.length())));
        }
        
        return token.toString();
    }
    
    /**
     * Validate IP address format
     */
    public static boolean isValidIpAddress(String ip) {
        if (ip == null || ip.isEmpty()) {
            return false;
        }
        
        String[] parts = ip.split("\\.");
        if (parts.length != 4) {
            return false;
        }
        
        try {
            for (String part : parts) {
                int num = Integer.parseInt(part);
                if (num < 0 || num > 255) {
                    return false;
                }
            }
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
    
    /**
     * Check if request is from allowed origin
     */
    public static boolean isAllowedOrigin(String origin) {
        if (origin == null) {
            return false;
        }
        
        String[] allowedOrigins = {
            "https://app.quickride.com",
            "https://admin.quickride.com",
            "https://driver.quickride.com",
            "http://localhost:3000", // Development
            "http://localhost:3001", // Development
            "http://localhost:3002"  // Development
        };
        
        for (String allowed : allowedOrigins) {
            if (origin.equals(allowed)) {
                return true;
            }
        }
        
        return false;
    }
}