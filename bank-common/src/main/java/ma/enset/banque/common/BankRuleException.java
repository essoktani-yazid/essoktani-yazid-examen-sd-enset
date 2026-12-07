package ma.enset.banque.common;

import org.axonframework.commandhandling.CommandExecutionException;

public final class BankRuleException extends CommandExecutionException {
    public BankRuleException(String code, String message) {
        super(message, null, code);
    }
}
