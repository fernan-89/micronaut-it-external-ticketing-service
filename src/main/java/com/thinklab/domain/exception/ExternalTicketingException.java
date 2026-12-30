package com.thinklab.domain.exception;

import com.thinklab.kit.domain.BusinessException;
import com.thinklab.kit.domain.DependencyUnavailableException;

/**
 * Domain Exception: ServiceNow or Jira refused, answered something unusable or did not answer. The message says which operation and which
 * status, and never carries the response body (it may echo what was sent); it is what a link and a connection check record.
 *
 * <p>RFC 7807 mapping: HTTP 502 Bad Gateway. A provider that did not answer reaches the caller through {@link #toCaller()} instead, as the
 * platform's 503.
 */
public class ExternalTicketingException extends BusinessException {

    private static final String ERROR_CODE = "ERR-ETK-00502";

    private final String silentProvider;

    /** The provider refused, or answered something this service cannot use: trying again does not help. */
    public ExternalTicketingException(String message) {
        this(message, null);
    }

    private ExternalTicketingException(String message, String silentProvider) {
        super(ERROR_CODE, message);
        this.silentProvider = silentProvider;
    }

    /** The provider is down: it could not be reached, took too long or failed on its side. */
    public static ExternalTicketingException notAnswering(String provider, String message) {
        return new ExternalTicketingException(message, provider);
    }

    /** What the caller is told: a 503 to try again when the provider is down, this 502 when it refused. */
    public BusinessException toCaller() {
        return silentProvider == null ? this : new DependencyUnavailableException(silentProvider, this);
    }
}
