package in.vrindarajsi.store.modules.authentication;

import in.vrindarajsi.store.common.ApiException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class AwsSesSmtpEmailSender implements TransactionalEmailSender {
    private final ObjectProvider<JavaMailSender> mailSenders;
    private final boolean enabled;
    private final String host;
    private final String fromAddress;

    public AwsSesSmtpEmailSender(ObjectProvider<JavaMailSender> mailSenders,
            @Value("${integrations.email.enabled:false}") boolean enabled,
            @Value("${spring.mail.host:}") String host,
            @Value("${integrations.email.from:}") String fromAddress) {
        this.mailSenders = mailSenders;
        this.enabled = enabled;
        this.host = host;
        this.fromAddress = fromAddress;
    }

    @Override
    public boolean isReady() {
        return enabled && !host.isBlank() && !fromAddress.isBlank() && mailSenders.getIfAvailable() != null;
    }

    @Override
    public void send(String recipient, String subject, String body) {
        JavaMailSender sender = mailSenders.getIfAvailable();
        if (!isReady() || sender == null) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Transactional email is not configured.");
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(body, false);
            sender.send(message);
        } catch (MessagingException | MailException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Transactional email could not be sent.");
        }
    }
}