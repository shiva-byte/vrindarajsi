package in.vrindarajsi.store.modules.authentication;

public interface TransactionalEmailSender {
    boolean isReady();
    void send(String recipient, String subject, String body);
}