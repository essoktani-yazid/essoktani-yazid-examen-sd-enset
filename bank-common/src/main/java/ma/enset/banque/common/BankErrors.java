package ma.enset.banque.common;

import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.commandhandling.NoHandlerForCommandException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class BankErrors {
    @ExceptionHandler(CommandExecutionException.class)
    public ProblemDetail commandError(CommandExecutionException error) {
        String code = error.getDetails().filter(String.class::isInstance)
                .map(String.class::cast).orElse("COMMAND_FAILED");
        return switch (code) {
            case "INVALID_RIB" -> problem(HttpStatus.UNPROCESSABLE_ENTITY, code,
                    "Le RIB doit contenir 24 chiffres et une clé valide.");
            case "INVALID_AMOUNT" -> problem(HttpStatus.UNPROCESSABLE_ENTITY, code,
                    "Le montant doit être strictement supérieur à 100 DH et comporter au plus deux décimales.");
            case "INSUFFICIENT_BALANCE" -> problem(HttpStatus.UNPROCESSABLE_ENTITY, code,
                    "Le solde du compte débité est insuffisant.");
            case "INVALID_TRANSITION" -> problem(HttpStatus.CONFLICT, code,
                    "Ce changement d’état n’est pas autorisé.");
            default -> problem(HttpStatus.SERVICE_UNAVAILABLE, "COMMAND_FAILED",
                    "La commande ne peut pas être traitée actuellement.");
        };
    }

    @ExceptionHandler(NoHandlerForCommandException.class)
    public ProblemDetail commandUnavailable() {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "COMMAND_UNAVAILABLE",
                "Le gestionnaire de commandes est indisponible.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validationError(MethodArgumentNotValidException error) {
        var detail = problem(HttpStatus.BAD_REQUEST, "INVALID_REQUEST",
                "Vérifiez les champs du formulaire.");
        var fields = new java.util.LinkedHashMap<String, String>();
        error.getBindingResult().getFieldErrors().forEach(
                field -> fields.putIfAbsent(field.getField(), field.getDefaultMessage()));
        detail.setProperty("fields", fields);
        return detail;
    }

    private ProblemDetail problem(HttpStatus status, String code, String message) {
        var detail = ProblemDetail.forStatusAndDetail(status, message);
        detail.setProperty("code", code);
        return detail;
    }
}
