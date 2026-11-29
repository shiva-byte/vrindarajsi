package in.vrindarajsi.store.modules.orders;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.vrindarajsi.store.common.ApiException;
import in.vrindarajsi.store.modules.authentication.AppUser;
import in.vrindarajsi.store.modules.authentication.AppUserRepository;
import in.vrindarajsi.store.modules.payments.RefundGateway;
import in.vrindarajsi.store.modules.notifications.CommerceNotificationEvents.RefundProcessed;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class RefundService {
    private static final String PROVIDER = "RAZORPAY";
    private final RefundRecordRepository refunds;
    private final ReturnRequestRepository returns;
    private final PaymentRecordRepository payments;
    private final AppUserRepository users;
    private final RefundGateway gateway;
    private final AuditEventService audit;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactions;
    private final ApplicationEventPublisher events;

    public RefundService(RefundRecordRepository refunds, ReturnRequestRepository returns, PaymentRecordRepository payments,
            AppUserRepository users, RefundGateway gateway, AuditEventService audit, ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager, ApplicationEventPublisher events) {
        this.refunds = refunds;
        this.returns = returns;
        this.payments = payments;
        this.users = users;
        this.gateway = gateway;
        this.audit = audit;
        this.objectMapper = objectMapper;
        this.transactions = new TransactionTemplate(transactionManager);
        this.events = events;
    }

    public RefundDtos.RefundView request(UUID returnId, String actorEmail, String ipAddress, RefundDtos.CreateRequest request) {
        RefundRecord refund = transactions.execute(status -> prepare(returnId, actorEmail, ipAddress, request));
        if (refund == null) throw new IllegalStateException("Refund intent transaction returned no result.");
        if (refund.getStatus() == RefundStatus.PROCESSED || refund.getStatus() == RefundStatus.FAILED) return view(refund);

        try {
            RefundGateway.Refund providerRefund = gateway.createRefund(refund.getPayment().getProviderReference(), refund.getAmountMinor(),
                    refund.getCurrency(), refund.getIdempotencyKey(), refund.getOrder().getOrderNumber(), refund.getReturnRequest().getId().toString());
            RefundStatus next = providerStatus(providerRefund.status());
            return transactions.execute(status -> applyProviderUpdate(refund.getId(), providerRefund.providerRefundId(), next));
        } catch (RuntimeException exception) {
            transactions.executeWithoutResult(status -> {
                refunds.findForUpdate(refund.getId()).ifPresent(current -> current.updateFromProvider(null, RefundStatus.UNKNOWN));
            });
            throw exception;
        }
    }

    private RefundRecord prepare(UUID returnId, String actorEmail, String ipAddress, RefundDtos.CreateRequest request) {
        var existing = refunds.findByProviderAndIdempotencyKey(PROVIDER, request.idempotencyKey());
        if (existing.isPresent()) {
            RefundRecord record = existing.get();
            if (!record.getReturnRequest().getId().equals(returnId) || record.getAmountMinor() != request.amountMinor()
                    || record.isFinalForReturn() != request.finalForReturn()) {
                throw new ApiException(HttpStatus.CONFLICT, "This refund idempotency key was already used for a different request.");
            }
            return record;
        }

        ReturnRequest returnRequest = returns.findForRefundUpdate(returnId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Return request was not found."));
        if (!"RECEIVED".equals(returnRequest.getStatus())) throw new ApiException(HttpStatus.CONFLICT, "A refund can only be initiated for a received return.");
        PaymentRecord payment = payments.findLatestForOrderForUpdate(returnRequest.getOrder().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "No captured payment is available for this return."));
        if (!PROVIDER.equals(payment.getProvider()) || (payment.getStatus() != PaymentStatus.PAID && payment.getStatus() != PaymentStatus.PARTIALLY_REFUNDED)) {
            throw new ApiException(HttpStatus.CONFLICT, "Only captured Razorpay payments can be refunded.");
        }

        long eligibleForReturn = eligibleAmount(returnRequest);
        long alreadyForReturn = refunds.findAllByReturnRequestId(returnId).stream()
            .filter(refund -> refund.getStatus() != RefundStatus.FAILED)
            .mapToLong(RefundRecord::getAmountMinor).sum();
        long remainingForReturn = Math.max(0, eligibleForReturn - alreadyForReturn);
        long amount = request.amountMinor();
        if (amount > remainingForReturn || (request.finalForReturn() && amount != remainingForReturn)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Refund amount exceeds the remaining eligible value for this return.");
        }

        long pendingForPayment = refunds.findAllByPaymentId(payment.getId()).stream()
                .filter(refund -> refund.getStatus() == RefundStatus.REQUESTED || refund.getStatus() == RefundStatus.PENDING || refund.getStatus() == RefundStatus.UNKNOWN)
                .mapToLong(RefundRecord::getAmountMinor).sum();
        long remainingOnPayment = payment.getAmountMinor() - payment.getAmountRefundedMinor() - pendingForPayment;
        if (amount > remainingOnPayment) throw new ApiException(HttpStatus.CONFLICT, "Refund exceeds the remaining captured payment amount.");

        AppUser actor = users.findByEmailIgnoreCase(actorEmail).filter(AppUser::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account is inactive."));
        RefundRecord created = refunds.save(new RefundRecord(returnRequest.getOrder(), payment, returnRequest, PROVIDER,
                request.idempotencyKey(), amount, payment.getCurrency(), request.finalForReturn(), request.note(), actor));
        audit.record(actorEmail, "REFUND_REQUESTED", "Refund", created.getId().toString(), ipAddress, null,
                new RefundAuditState(returnRequest.getOrder().getOrderNumber(), amount, payment.getCurrency(), request.finalForReturn()));
        return created;
    }

    public void processWebhook(JsonNode root) {
        transactions.executeWithoutResult(transaction -> {
            JsonNode refundEntity = root.path("payload").path("refund").path("entity");
            JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
            String refundId = refundEntity.path("id").asText("");
            String paymentId = refundEntity.path("payment_id").asText("");
            String event = root.path("event").asText("");
            RefundStatus next = switch (event) {
                case "refund.processed" -> RefundStatus.PROCESSED;
                case "refund.failed" -> RefundStatus.FAILED;
                case "refund.created", "refund.speed_changed" -> providerStatus(refundEntity.path("status").asText("pending"));
                default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported refund webhook event.");
            };
            String idempotencyKey = refundEntity.path("notes").path("idempotency_key").asText("");
            RefundRecord refund = refunds.findByProviderAndProviderReference(PROVIDER, refundId)
                    .or(() -> idempotencyKey.isBlank() ? java.util.Optional.empty() : refunds.findByProviderAndIdempotencyKey(PROVIDER, idempotencyKey))
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Refund request was not found."));
            if (!refund.getPayment().getProviderReference().equals(paymentId)
                    || refundEntity.path("amount").asLong(-1) != refund.getAmountMinor()
                    || !refundEntity.path("currency").asText("").equals(refund.getCurrency())) {
                throw new ApiException(HttpStatus.CONFLICT, "Refund webhook does not match the saved refund request.");
            }
            applyProviderUpdate(refund.getId(), refundId, next);
        });
    }

    public List<RefundDtos.RefundView> listForReturn(UUID returnId) {
        return refunds.findAllByReturnRequestId(returnId).stream().map(this::view).toList();
    }

    private RefundDtos.RefundView applyProviderUpdate(UUID refundId, String providerId, RefundStatus next) {
        RefundRecord refund = refunds.findForUpdate(refundId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Refund request was not found."));
        boolean newlyProcessed = refund.updateFromProvider(providerId, next);
        if (newlyProcessed) {
            refund.getPayment().applyRefund(refund.getAmountMinor());
            refund.getOrder().updatePaymentStatus(refund.getPayment().getStatus());
            if (refund.isFinalForReturn()) refund.getReturnRequest().updateStatus("REFUNDED", refund.getNote());
                AppUser customer = refund.getReturnRequest().getCustomer();
                String recipient = customer == null ? null : customer.getEmail();
                events.publishEvent(new RefundProcessed(recipient, refund.getOrder().getOrderNumber(),
                    BigDecimal.valueOf(refund.getAmountMinor()).movePointLeft(2).setScale(2).toPlainString(), refund.getCurrency(), refund.getProviderReference()));
            audit.record(refund.getRequestedBy() == null ? null : refund.getRequestedBy().getEmail(), "REFUND_PROCESSED", "Refund", refund.getId().toString(), null,
                    new RefundAuditState(refund.getOrder().getOrderNumber(), refund.getAmountMinor(), refund.getCurrency(), refund.isFinalForReturn()), refund.getProviderReference());
        }
        return view(refund);
    }

    private long eligibleAmount(ReturnRequest returnRequest) {
        long total = 0;
        for (ReturnRequestItem returnItem : returnRequest.getItems()) {
            OrderItemSnapshot item = returnItem.getOrderItem();
            int quantity = returnItem.getQuantity();
            int purchased = item.getQuantity();
            total = Math.addExact(total, ReturnRefundCalculator.eligibleAmount(returnItem));
        }
        return total;
    }

    private RefundStatus providerStatus(String status) {
        return switch (status.toLowerCase(java.util.Locale.ROOT)) {
            case "processed" -> RefundStatus.PROCESSED;
            case "failed" -> RefundStatus.FAILED;
            case "pending" -> RefundStatus.PENDING;
            default -> throw new ApiException(HttpStatus.BAD_GATEWAY, "Payment provider returned an unsupported refund status.");
        };
    }

    private RefundDtos.RefundView view(RefundRecord refund) {
        return new RefundDtos.RefundView(refund.getId(), refund.getReturnRequest().getId(), refund.getOrder().getOrderNumber(), refund.getProviderReference(),
                refund.getAmountMinor(), refund.getCurrency(), refund.getStatus(), refund.isFinalForReturn(), refund.getNote(), refund.getCreatedAt());
    }

    public record RefundAuditState(String orderNumber, long amountMinor, String currency, boolean finalForReturn) { }
}