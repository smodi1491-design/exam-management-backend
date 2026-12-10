package com.exam.service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Sends real 6-digit OTPs to the candidate's Gmail inbox (via SMTP)
 * and Mobile Number (via Fast2SMS or Twilio). Never leaks OTPs to API callers.
 */
@Service
public class OtpDeliveryService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Value("${app.sms.fast2sms-key:}")
    private String fast2SmsKey;

    @Value("${app.sms.twilio-sid:}")
    private String twilioSid;

    @Value("${app.sms.twilio-token:}")
    private String twilioToken;

    @Value("${app.sms.twilio-from:}")
    private String twilioFrom;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public OtpDeliveryService(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSenderProvider = mailSenderProvider;
    }

    public void sendEmailOtp(String toEmail, String otp) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null || isBlank(mailUsername) || isBlank(mailPassword)) {
            throw new IllegalStateException(
                    "Gmail SMTP is not configured on the server. Set MAIL_USERNAME and Google App Password (MAIL_PASSWORD) to send OTP to candidate Gmail.");
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(mailUsername.trim());
            msg.setTo(toEmail);
            msg.setSubject("BSF Recruitment Portal - Gmail Verification OTP");
            msg.setText(
                    "Dear Candidate,\n\n"
                    + "Your 6-digit OTP for Email verification on the BSF Recruitment & Examination Portal is: " + otp + "\n\n"
                    + "This OTP is valid for 1 minute (60 seconds). Do not share it with anyone.\n\n"
                    + "Regards,\nBSF Examination Cell");
            sender.send(msg);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to send Gmail OTP: " + e.getMessage(), e);
        }
    }

    public void sendMobileOtp(String mobileNumber, String otp) {
        if (!isBlank(fast2SmsKey)) {
            sendViaFast2Sms(mobileNumber, otp);
            return;
        }
        if (!isBlank(twilioSid) && !isBlank(twilioToken) && !isBlank(twilioFrom)) {
            sendViaTwilio(mobileNumber, otp);
            return;
        }
        throw new IllegalStateException(
                "Mobile SMS gateway is not configured on the server. Set FAST2SMS_API_KEY or TWILIO_ACCOUNT_SID / TWILIO_AUTH_TOKEN / TWILIO_FROM_NUMBER to send real SMS OTP.");
    }

    private void sendViaFast2Sms(String mobileNumber, String otp) {
        try {
            String payload = "{\"route\":\"otp\",\"variables_values\":\"" + otp + "\",\"numbers\":\"" + mobileNumber + "\"}";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://www.fast2sms.com/dev/bulkV2"))
                    .timeout(Duration.ofSeconds(15))
                    .header("authorization", fast2SmsKey.trim())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Fast2SMS returned HTTP " + response.statusCode() + ": " + response.body());
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to send SMS via Fast2SMS: " + e.getMessage(), e);
        }
    }

    private void sendViaTwilio(String mobileNumber, String otp) {
        try {
            String formattedPhone = mobileNumber.startsWith("+") ? mobileNumber : "+91" + mobileNumber;
            String bodyText = "Your BSF Portal Mobile Verification OTP is " + otp + ". Valid for 1 minute.";
            String form = "To=" + encode(formattedPhone)
                    + "&From=" + encode(twilioFrom.trim())
                    + "&Body=" + encode(bodyText);
            String auth = Base64.getEncoder().encodeToString((twilioSid.trim() + ":" + twilioToken.trim()).getBytes(StandardCharsets.UTF_8));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.twilio.com/2010-04-01/Accounts/" + twilioSid.trim() + "/Messages.json"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Basic " + auth)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Twilio returned HTTP " + response.statusCode() + ": " + response.body());
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to send SMS via Twilio: " + e.getMessage(), e);
        }
    }

    private String encode(String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8);
    }

    private boolean isBlank(String val) {
        return val == null || val.trim().isEmpty();
    }
}
